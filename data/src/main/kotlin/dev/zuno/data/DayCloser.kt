package dev.zuno.data

import android.content.Context
import dev.zuno.brain.DayRecord
import dev.zuno.overlay.ZunoPrefs
import dev.zuno.signals.UsageDays
import dev.zuno.signals.UsagePermission
import java.time.LocalDate

/**
 * Closes every finished day not yet stored. Safe to call any time and repeatedly: WorkManager timing is
 * inexact, the device can be off at midnight, and the timezone can change.
 */
object DayCloser {
    /** Android keeps usage events for roughly a week; do not look further back. */
    private const val MAX_BACKFILL_DAYS = 7L

    suspend fun closeFinishedDays(ctx: Context) {
        if (!UsagePermission.has(ctx)) return
        val first = ZunoPrefs.firstRunMs(ctx)
        if (first == 0L) return
        val dao = ZunoDb.get(ctx).days()
        val today = LocalDate.now().toEpochDay()
        val firstDay = java.time.Instant.ofEpochMilli(first).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        val from = maxOf((dao.lastClosed() ?: (firstDay - 1)) + 1, firstDay, today - MAX_BACKFILL_DAYS)
        val goal = ZunoPrefs.goalMin(ctx)
        for (d in from until today) {
            val u = runCatching { UsageDays.forDay(ctx, d) }.getOrNull() ?: continue
            // Nothing recorded at all means no data, not a day under goal.
            if (u.totalMs == 0L) continue
            dao.upsert(DayEntity(d, u.totalMs, goal, earlyNight = !u.nightUsed))
        }
    }

    suspend fun history(ctx: Context): List<DayRecord> =
        ZunoDb.get(ctx).days().all().map { DayRecord(it.epochDay, it.totalMs, it.goalMin, it.earlyNight) }
}
