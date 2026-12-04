package dev.zuno.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import kotlin.concurrent.thread

/** Pictures of the apps on this phone, for the copies in game mode; religious apps are left out. Held in memory while playing, never saved. */
object AppIcons {
    private const val MOST = 40

    /** Reads a random handful off the main thread and hands them back on it. */
    fun load(ctx: Context, sizePx: Int, done: (List<Bitmap>) -> Unit) {
        val app = ctx.applicationContext
        thread {
            val pm = app.packageManager
            val launchable = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            // Without the word lists we cannot tell which apps to leave out, so then no pictures at all.
            val religious = runCatching { ReligiousFilter.load(app) }.getOrNull()
            val found = if (religious == null) emptyList() else runCatching {
                pm.queryIntentActivities(launchable, 0).filterNot { religious.matches(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            }.getOrDefault(emptyList())
            val icons = found
                .shuffled()
                .take(MOST)
                .mapNotNull { info ->
                    runCatching {
                        val picture = info.loadIcon(pm)
                        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).also {
                            picture.setBounds(0, 0, sizePx, sizePx)
                            picture.draw(Canvas(it))
                        }
                    }.getOrNull()
                }
            Handler(Looper.getMainLooper()).post { done(icons) }
        }
    }
}
