package dev.zuno.signals

import android.content.Context
import dev.zuno.brain.ScrollItem
import dev.zuno.brain.ScrollLimits
import java.time.LocalDate

data class AppScroll(val pkg: String, val swipes: Int, val reels: Int)

data class ScrollToday(val swipes: Int, val reels: Int, val apps: List<AppScroll>)

/** Per-day, per-app swipe and reel counters. Counts only: no screen content is ever stored. */
class ScrollStore(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("zuno_scroll", Context.MODE_PRIVATE)

    @Synchronized
    fun add(pkg: String, swipes: Int, reels: Int, day: LocalDate = LocalDate.now()) {
        if (swipes == 0 && reels == 0) return
        val k = "$day|$pkg"
        sp.edit()
            .putInt("$k|s", sp.getInt("$k|s", 0) + swipes)
            .putInt("$k|r", sp.getInt("$k|r", 0) + reels)
            .apply()
    }

    fun today(day: LocalDate = LocalDate.now()): ScrollToday {
        val prefix = "$day|"
        val apps = sp.all.keys.filter { it.startsWith(prefix) && it.endsWith("|s") }.map { key ->
            val pkg = key.removePrefix(prefix).removeSuffix("|s")
            AppScroll(pkg, sp.getInt(key, 0), sp.getInt("$prefix$pkg|r", 0))
        }.sortedByDescending { it.swipes }
        return ScrollToday(apps.sumOf { it.swipes }, apps.sumOf { it.reels }, apps)
    }

    /** User's own limit for one app. 0 = off. Unit is reels for Instagram, swipes for the rest. */
    fun limit(pkg: String): Int = sp.getInt("limit|$pkg", ScrollLimits.defaultLimit(pkg))

    fun setLimit(pkg: String, n: Int) {
        sp.edit().putInt("limit|$pkg", n.coerceIn(0, 9999)).apply()
    }

    /** Worst app today as count / limit, for the mood. */
    fun ratioToday(): Float =
        ScrollLimits.ratio(today().apps.map { ScrollItem(it.pkg, it.swipes, it.reels, limit(it.pkg)) })

    /** Drops days older than keepDays so the file stays tiny. */
    @Synchronized
    fun prune(keepDays: Long = 35, today: LocalDate = LocalDate.now()) {
        val cutoff = today.minusDays(keepDays)
        val e = sp.edit()
        for (key in sp.all.keys) {
            val day = runCatching { LocalDate.parse(key.substringBefore('|')) }.getOrNull() ?: continue
            if (day.isBefore(cutoff)) e.remove(key)
        }
        e.apply()
    }
}
