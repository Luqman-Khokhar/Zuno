package dev.zuno.signals

import android.content.Context
import dev.zuno.brain.UsageMath
import java.time.LocalDate
import java.time.ZoneId

data class DayUsage(val totalMs: Long, /** Any use between 00:00 and 06:00. */ val nightUsed: Boolean)

object UsageDays {
    private const val NIGHT_MS = 6 * 3_600_000L

    /** Phone time for one finished local day. Throws if usage access is missing. */
    fun forDay(ctx: Context, epochDay: Long, gapMs: Long = 5 * 60_000L): DayUsage {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.ofEpochDay(epochDay).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = LocalDate.ofEpochDay(epochDay + 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val sessions = UsageReader(ctx).sessionsBetween(start, end)
        val total = UsageMath.compute(sessions, end, gapMs).todayMs
        return DayUsage(total, sessions.any { it.start < start + NIGHT_MS && it.end > start })
    }
}
