package dev.zuno.brain

enum class Mood { Normal, LowBattery, Sleepy }

/** Phone state the brain reacts to. Built by :core-signals, no Android types here. */
data class Signals(
    val batteryPct: Int = 100,
    val charging: Boolean = false,
    val tempC: Float = 25f,
    val hour: Int = 12,
)

/** Tunable rules. Fed from user settings later; defaults per zuno-spec. */
data class BrainConfig(
    val lowBatteryPct: Int = 5,
    val nightStartHour: Int = 0,
    val nightEndHour: Int = 6,
)

object MoodResolver {
    /** Priority (proposed, unconfirmed): low battery > sleepy > normal. Charging cancels low battery. */
    fun resolve(s: Signals, c: BrainConfig = BrainConfig()): Mood = when {
        !s.charging && s.batteryPct <= c.lowBatteryPct -> Mood.LowBattery
        isNight(s.hour, c) -> Mood.Sleepy
        else -> Mood.Normal
    }

    private fun isNight(hour: Int, c: BrainConfig): Boolean =
        if (c.nightStartHour <= c.nightEndHour) hour >= c.nightStartHour && hour < c.nightEndHour
        else hour >= c.nightStartHour || hour < c.nightEndHour
}
