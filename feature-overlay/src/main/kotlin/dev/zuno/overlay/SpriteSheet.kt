package dev.zuno.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import org.json.JSONObject
import kotlin.math.roundToInt

/** Walk sheet cropped to the character and scaled once at load: one strip, no per-frame scaling. */
class SpriteSheet private constructor(
    val bitmap: Bitmap,
    val frameW: Int,
    val frameH: Int,
    private val ends: IntArray,
) {
    val totalMs = ends.last()

    fun frameAt(ms: Int): Int {
        val t = ms % totalMs
        for (i in ends.indices) if (t < ends[i]) return i
        return ends.lastIndex
    }

    companion object {
        private const val CELL = 256

        /** Where the walk crop sits inside the full cell, in cell px. */
        const val WALK_CROP_X = 52
        const val WALK_CROP_Y = 25

        // Union of all 16 frames is x79-180, y37-223 in the 256 cell. Crop keeps margin for hop squash/stretch.
        // Symmetric about the cell centre (x=128) so the left flip lines up.
        private const val CROP_X = WALK_CROP_X
        private const val CROP_Y = WALK_CROP_Y
        private const val CROP_W = 152
        private const val CROP_H = 202

        // Front-view mood stills: body bbox in the 256 cell. Scaled to the walk body height and
        // standing on the walk feet baseline (y223) so swapping sheet <-> still doesn't jump.
        private const val STILL_L = 41
        private const val STILL_T = 8
        private const val STILL_R = 215
        private const val STILL_B = 248
        private const val WALK_FEET_Y = 223
        private const val WALK_BODY_H = 186

        fun loadStill(ctx: Context, asset: String, pxPerCellPx: Float): Bitmap {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val src = ctx.assets.open(asset).use { BitmapFactory.decodeStream(it, null, opts) }
                ?: error("$asset missing")
            val dw = (CROP_W * pxPerCellPx).roundToInt()
            val dh = (CROP_H * pxPerCellPx).roundToInt()
            val out = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888)
            val k = WALK_BODY_H.toFloat() / (STILL_B - STILL_T)
            val bw = (STILL_R - STILL_L) * k
            val cx = 128f - CROP_X
            val d = android.graphics.RectF(
                (cx - bw / 2) * pxPerCellPx,
                (WALK_FEET_Y - WALK_BODY_H - CROP_Y) * pxPerCellPx,
                (cx + bw / 2) * pxPerCellPx,
                (WALK_FEET_Y - CROP_Y) * pxPerCellPx,
            )
            Canvas(out).drawBitmap(src, Rect(STILL_L, STILL_T, STILL_R, STILL_B), d, Paint(Paint.FILTER_BITMAP_FLAG))
            src.recycle()
            return out
        }

        /** [fullCell] keeps the whole 256 cell, for poses wider or taller than the walk crop (lying down, stars). */
        fun load(ctx: Context, pxPerCellPx: Float, name: String = "walk_sheet", fullCell: Boolean = false): SpriteSheet {
            val cropX = if (fullCell) 0 else CROP_X
            val cropY = if (fullCell) 0 else CROP_Y
            val cropW = if (fullCell) CELL else CROP_W
            val cropH = if (fullCell) CELL else CROP_H
            val json = JSONObject(ctx.assets.open("zuno/$name.json").bufferedReader().use { it.readText() })
            val frames = json.getJSONArray("frames")
            val n = frames.length()
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val src = ctx.assets.open("zuno/$name.png").use { BitmapFactory.decodeStream(it, null, opts) }
                ?: error("$name.png missing")
            val dw = (cropW * pxPerCellPx).roundToInt()
            val dh = (cropH * pxPerCellPx).roundToInt()
            val strip = Bitmap.createBitmap(dw * n, dh, Bitmap.Config.ARGB_8888)
            val c = Canvas(strip)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            val s = Rect()
            val d = Rect()
            val ends = IntArray(n)
            var acc = 0
            for (i in 0 until n) {
                val f = frames.getJSONObject(i)
                s.set(f.getInt("x") + cropX, f.getInt("y") + cropY, f.getInt("x") + cropX + cropW, f.getInt("y") + cropY + cropH)
                d.set(i * dw, 0, (i + 1) * dw, dh)
                c.drawBitmap(src, s, d, paint)
                acc += f.getInt("durationMs")
                ends[i] = acc
            }
            src.recycle()
            return SpriteSheet(strip, dw, dh, ends)
        }
    }
}
