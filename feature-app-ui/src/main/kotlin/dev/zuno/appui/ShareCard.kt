package dev.zuno.appui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File

data class CardData(
    val head: String,
    val title: String,
    val line: String,
    /** value to label, three of them. */
    val stats: List<Pair<String, String>>,
    val footer: String,
    val good: Boolean,
    val petRes: Int,
)

/** Draws the weekly story card (1080x1920) with plain Canvas so export never depends on a composition. */
object ShareCard {
    private const val W = 1080
    private const val H = 1920

    fun render(ctx: Context, d: CardData): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val ink = if (d.good) Color.parseColor("#2A1B47") else Color.WHITE
        c.drawColor(if (d.good) Color.parseColor("#FFE58A") else Color.parseColor("#3B1F6E"))

        val baloo = ctx.resources.getFont(R.font.baloo2)
        val nunito = ctx.resources.getFont(R.font.nunito)
        fun paint(tf: Typeface, size: Float, wght: Int, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = size; this.color = color; fontVariationSettings = "'wght' $wght"
        }

        fun text(s: String, p: TextPaint, y: Float, width: Int = W - 160): Float {
            val l = StaticLayout.Builder.obtain(s, 0, s.length, p, width).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
            c.save(); c.translate((W - width) / 2f, y); l.draw(c); c.restore()
            return y + l.height
        }

        var y = text(d.head, paint(nunito, 40f, 700, ink), 120f)
        val pet = BitmapFactory.decodeResource(ctx.resources, d.petRes)
        val ps = 600
        c.drawBitmap(pet, null, RectF((W - ps) / 2f, y + 40f, (W + ps) / 2f, y + 40f + ps), Paint(Paint.FILTER_BITMAP_FLAG))
        y += 40f + ps + 50f
        y = text(d.title, paint(baloo, 110f, 800, ink), y)
        y = text(d.line, paint(nunito, 46f, 400, ink), y + 24f)

        val boxW = 280f; val gap = 30f
        val left = (W - (boxW * 3 + gap * 2)) / 2f
        val top = y + 80f
        val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(179, 255, 255, 255) }
        val dark = Color.parseColor("#2A1B47")
        d.stats.forEachIndexed { i, (v, label) ->
            val x = left + i * (boxW + gap)
            c.drawRoundRect(RectF(x, top, x + boxW, top + 220f), 40f, 40f, box)
            val vp = paint(baloo, 62f, 800, dark)
            val lp = paint(nunito, 32f, 700, dark)
            c.save(); c.translate(x, top + 36f)
            StaticLayout.Builder.obtain(v, 0, v.length, vp, boxW.toInt()).setAlignment(Layout.Alignment.ALIGN_CENTER).build().draw(c)
            c.translate(0f, 80f)
            StaticLayout.Builder.obtain(label, 0, label.length, lp, boxW.toInt()).setAlignment(Layout.Alignment.ALIGN_CENTER).build().draw(c)
            c.restore()
        }
        text(d.footer, paint(nunito, 38f, 800, ink), H - 140f)
        return bmp
    }

    /** Pictures/ZUNO via MediaStore (no permission on API 29+). Returns false when it cannot save. */
    fun save(ctx: Context, bmp: Bitmap): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "zuno_week_${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZUNO")
        }
        val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        val ok = runCatching {
            ctx.contentResolver.openOutputStream(uri)!!.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }.getOrDefault(false)
        // A failed write must not leave an empty picture in the gallery.
        if (!ok) ctx.contentResolver.delete(uri, null, null)
        return ok
    }

    /** Writes the card where the share sheet can read it. */
    fun file(ctx: Context, bmp: Bitmap): Uri {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "zuno_week.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    }

    fun share(ctx: Context, uri: Uri, chooserTitle: String) {
        val send = Intent(Intent.ACTION_SEND).setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
