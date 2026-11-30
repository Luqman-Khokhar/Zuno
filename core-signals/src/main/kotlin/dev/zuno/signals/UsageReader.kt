package dev.zuno.signals

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import dev.zuno.brain.Session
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
        val events = usm.queryEvents(start, now)
        val e = UsageEvents.Event()
        val open = HashMap<String, Long>()
        val out = ArrayList<Session>()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                RESUMED -> if (e.packageName !in ignored) open[e.packageName] = e.timeStamp
                PAUSED -> open.remove(e.packageName)?.let {
                    out.add(Session(it, e.timeStamp))
                    perApp?.merge(e.packageName, e.timeStamp - it, Long::plus)
                }
                SCREEN_OFF -> {
                    open.forEach { (pkg, start) ->
                        out.add(Session(start, e.timeStamp))
                        perApp?.merge(pkg, e.timeStamp - start, Long::plus)
                    }
                    open.clear()
                }
            }
        }
        open.forEach { (pkg, start) ->
            out.add(Session(start, now))
            perApp?.merge(pkg, now - start, Long::plus)
        }
        return out
    }

    companion object {
        // ACTIVITY_RESUMED/PAUSED are API 29 (same ints as MOVE_TO_FOREGROUND/BACKGROUND), SCREEN_NON_INTERACTIVE API 28.
        private const val RESUMED = 1
        private const val PAUSED = 2
        private const val SCREEN_OFF = 16
    }
}
