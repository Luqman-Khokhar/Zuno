package dev.zuno.brain

/** One closed day. [epochDay] is local-date days since 1970-01-01. */
data class DayRecord(
    val epochDay: Long,
    val totalMs: Long,
    val goalMin: Int,
    /** Phone untouched during night hours. */
    val earlyNight: Boolean = false,
) {
    val underGoal: Boolean get() = totalMs <= goalMin * 60_000L
}

data class WeekSummary(
    val days: Int,
    val avgMs: Long,
    val daysOnGoal: Int,
    val streak: Int,
    val good: Boolean,
)

object Habits {
    const val SHADES = "shades"
    const val SCARF = "scarf"
    const val HOODIE = "hoodie"
    const val CROWN = "crown"
    const val CAPE = "cape"

    /** Consecutive under-goal days ending at the most recent closed day. A missing day breaks it. */
    fun streak(days: List<DayRecord>, today: Long): Int {
        val byDay = days.filter { it.epochDay < today }.associateBy { it.epochDay }
        var d = byDay.keys.maxOrNull() ?: return 0
        // A streak only counts while it reaches yesterday; older runs are over.
        if (d != today - 1) return 0
        var n = 0
        while (byDay[d]?.underGoal == true) { n++; d-- }
        return n
    }

    /** Longest run of consecutive under-goal days ever closed before [today]. */
    fun bestStreak(days: List<DayRecord>, today: Long): Int {
        var best = 0
        var run = 0
        var last = Long.MIN_VALUE
        for (d in days.filter { it.epochDay < today }.sortedBy { it.epochDay }) {
            run = if (!d.underGoal) 0 else if (d.epochDay == last + 1) run + 1 else 1
            last = d.epochDay
            best = maxOf(best, run)
        }
        return best
    }

    /** Earned once, kept for good: judged on the whole history, not the current run. */
    fun unlocked(days: List<DayRecord>, today: Long): Set<String> {
        val s = bestStreak(days, today)
        val out = HashSet<String>()
        if (s >= 7) { out += SHADES; out += CAPE }
        if (days.count { it.underGoal } >= 10) out += SCARF
        if (days.count { it.earlyNight } >= 5) out += HOODIE
        if (s >= 30) out += CROWN
        return out
    }

    /** Last 7 closed days before [today]. Good = under goal on a clear majority of recorded days. */
    fun week(days: List<DayRecord>, today: Long): WeekSummary {
        val w = days.filter { it.epochDay in (today - 7) until today }
        val on = w.count { it.underGoal }
        return WeekSummary(
            days = w.size,
            avgMs = if (w.isEmpty()) 0L else w.sumOf { it.totalMs } / w.size,
            daysOnGoal = on,
            streak = streak(days, today),
            good = w.isNotEmpty() && on * 2 > w.size,
        )
    }
}
