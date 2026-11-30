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
    private val totalMs = ends.last()

    fun frameAt(ms: Int): Int {
        val t = ms % totalMs
        for (i in ends.indices) if (t < ends[i]) return i
        return ends.lastIndex
    }

    companion object {
        // Union of all 16 frames is x79-180, y37-223 in the 256 cell. Crop keeps margin for hop squash/stretch.
        // Symmetric about the cell centre (x=128) so the left flip lines up.
        private const val CROP_X = 64
        private const val CROP_Y = 25
        private const val CROP_W = 128
        private const val CROP_H = 202

        fun load(ctx: Context, pxPerCellPx: Float): SpriteSheet {
            val json = JSONObject(ctx.assets.open("zuno/walk_sheet.json").bufferedReader().use { it.readText() })
            val frames = json.getJSONArray("frames")
            val n = frames.length()
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val src = ctx.assets.open("zuno/walk_sheet.png").use { BitmapFactory.decodeStream(it, null, opts) }
                ?: error("walk_sheet.png missing")
            val dw = (CROP_W * pxPerCellPx).roundToInt()
            val dh = (CROP_H * pxPerCellPx).roundToInt()
            val strip = Bitmap.createBitmap(dw * n, dh, Bitmap.Config.ARGB_8888)
            val c = Canvas(strip)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            val s = Rect()
            val d = Rect()
            val ends = IntArray(n)
            var acc = 0
            for (i in 0 until n) {
                val f = frames.getJSONObject(i)
                s.set(f.getInt("x") + CROP_X, f.getInt("y") + CROP_Y, f.getInt("x") + CROP_X + CROP_W, f.getInt("y") + CROP_Y + CROP_H)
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
