package dev.zuno.signals

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import dev.zuno.brain.AppEvent
import dev.zuno.brain.Session
import dev.zuno.brain.SessionBuilder
import java.util.Calendar

/** Reads foreground durations only. Never content. */
internal class UsageReader(private val ctx: Context) {

    private val usm = ctx.getSystemService(UsageStatsManager::class.java)

    // Home screens and ourselves are not "phone use".
    private val ignored: Set<String> by lazy {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        ctx.packageManager.queryIntentActivities(home, 0).map { it.activityInfo.packageName }.toSet() + ctx.packageName
    }

    /** [perApp], when given, also receives foreground ms per package. */
    fun sessionsToday(now: Long, perApp: MutableMap<String, Long>? = null): List<Session> {
        val dayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return sessionsBetween(dayStart, now, perApp)
    }

    /** Sessions inside [start, now]; sessions still open at [now] end there. */
    fun sessionsBetween(start: Long, now: Long, perApp: MutableMap<String, Long>? = null): List<Session> {
        val events = usm.queryEvents(start - LOOKBACK_MS, now)
        val e = UsageEvents.Event()
        val out = ArrayList<Session>()
        val builder = SessionBuilder(start, now, ignored) { pkg, s ->
            out.add(s)
            perApp?.merge(pkg, s.end - s.start, Long::plus)
        }
        // Below API 29 a reboot leaves no event, so mark the latest one ourselves.
        var boot = if (Build.VERSION.SDK_INT < 29) System.currentTimeMillis() - SystemClock.elapsedRealtime() else null
        fun markBoot(until: Long) {
            val at = boot?.takeIf { it <= until } ?: return
            builder.add(AppEvent("", SessionBuilder.STARTUP, at))
            boot = null
        }
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            markBoot(e.timeStamp)
            builder.add(AppEvent(e.packageName.orEmpty(), e.eventType, e.timeStamp))
        }
        markBoot(now)
        builder.finish()
        return out
    }

    private companion object {
        /** How far before the window to look for an app that was already in front when it began. */
        const val LOOKBACK_MS = 12 * 3_600_000L
    }
}
