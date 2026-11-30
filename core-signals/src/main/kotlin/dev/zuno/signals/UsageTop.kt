package dev.zuno.signals

import android.content.Context

data class AppUsage(val label: String, val ms: Long)

/** Foreground time per app today. Labels only, never content. Throws if usage access is missing. */
object UsageTop {
    fun today(ctx: Context, n: Int = 3, now: Long = System.currentTimeMillis()): List<AppUsage> {
        val perApp = HashMap<String, Long>()
        UsageReader(ctx).sessionsToday(now, perApp)
        val pm = ctx.packageManager
        return perApp.entries
            .filter { it.value >= 60_000L }
            .sortedByDescending { it.value }
            .take(n)
            .map { (pkg, ms) ->
                val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }
                    .getOrDefault(pkg.substringAfterLast('.'))
                AppUsage(label, ms)
            }
    }
}
