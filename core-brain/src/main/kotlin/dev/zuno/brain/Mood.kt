package dev.zuno.brain

enum class Mood { Normal, LowBattery, Sleepy, Exhausted, Zombie, Sad }

sealed interface Usage {
    /** No Usage Access permission (user chose "Later") or no data. Brain ignores usage rules. */
    data object Unavailable : Usage

    data class Available(val todayMs: Long, val continuousMs: Long) : Usage
}

/** Phone state the brain reacts to. Built by :core-signals, no Android types here. */
data class Signals(
    val batteryPct: Int = 100,
    val charging: Boolean = false,
    val tempC: Float = 25f,
    val hour: Int = 12,
    val usage: Usage = Usage.Unavailable,
    /** Worst app today as count / user limit (0 = nothing over). Built by :core-signals from the scroll store. */
    val scrollRatio: Float = 0f,
)

/** Tunable rules. Fed from user settings; defaults per zuno-spec. */
data class BrainConfig(
    val lowBatteryPct: Int = 5,
    val nightStartHour: Int = 0,
    val nightEndHour: Int = 6,
    val exhaustedAfterMin: Int = 60,
    val zombieAfterMin: Int = 180,
    val goalMin: Int = 180,
    /** Idle gap that ends a "continuous use" block. */
    val usageGapMin: Int = 5,
    /** Scroll count as a multiple of the user's own per-app limit. */
    val scrollExhaustedAt: Float = 1f,
    val scrollZombieAt: Float = 2f,
)

object MoodResolver {
    /**
     * Priority (proposed, unconfirmed): low battery > sleepy > zombie > exhausted > sad > normal.
     * Charging cancels low battery. Angry and crying are not built yet.
     */
    fun resolve(s: Signals, c: BrainConfig = BrainConfig()): Mood {
        if (!s.charging && s.batteryPct <= c.lowBatteryPct) return Mood.LowBattery
        if (isNight(s.hour, c)) return Mood.Sleepy
        if (s.scrollRatio >= c.scrollZombieAt) return Mood.Zombie
        val u = s.usage
        if (u is Usage.Available) {
            val contMin = u.continuousMs / 60_000L
            val todayMin = u.todayMs / 60_000L
            if (contMin >= c.zombieAfterMin) return Mood.Zombie
            if (contMin >= c.exhaustedAfterMin || s.scrollRatio >= c.scrollExhaustedAt) return Mood.Exhausted
            if (todayMin > c.goalMin) return Mood.Sad
        } else if (s.scrollRatio >= c.scrollExhaustedAt) return Mood.Exhausted
        return Mood.Normal
    }

    private fun isNight(hour: Int, c: BrainConfig): Boolean =
        if (c.nightStartHour <= c.nightEndHour) hour >= c.nightStartHour && hour < c.nightEndHour
        else hour >= c.nightStartHour || hour < c.nightEndHour
}
