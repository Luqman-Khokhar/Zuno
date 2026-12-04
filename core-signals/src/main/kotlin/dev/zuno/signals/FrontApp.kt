package dev.zuno.signals

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import dev.zuno.brain.SessionBuilder

/** Which app is in front, and whether it is a game. Needs usage access; reads package names only. */
class FrontApp(private val ctx: Context) {
    private val usm = ctx.getSystemService(UsageStatsManager::class.java)
    private var since = 0L
    private var front: String? = null
    private val games = HashMap<String, Boolean>()

    /** Reads only what happened since the last call. False without usage access. */
    @Synchronized
    fun isGame(now: Long = System.currentTimeMillis()): Boolean {
        if (!UsagePermission.has(ctx)) return false
        val from = if (since == 0L || since > now) now - FIRST_LOOK_MS else since - OVERLAP_MS
        val events = usm.queryEvents(from, now)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == SessionBuilder.RESUMED) front = e.packageName
        }
        since = now
        return front?.let { games.getOrPut(it) { lookUp(it) } } ?: false
    }

    @Suppress("DEPRECATION")
    private fun lookUp(pkg: String): Boolean = runCatching {
        val info = ctx.packageManager.getApplicationInfo(pkg, 0)
        info.category == ApplicationInfo.CATEGORY_GAME || info.flags and ApplicationInfo.FLAG_IS_GAME != 0
    }.getOrDefault(false)

    private companion object {
        const val FIRST_LOOK_MS = 3_600_000L
        /** Events can be filed a moment late. */
        const val OVERLAP_MS = 5_000L
    }
}
