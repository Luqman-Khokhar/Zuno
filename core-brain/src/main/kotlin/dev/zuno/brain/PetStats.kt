package dev.zuno.brain

/** Mood / Energy / Health, 0-100. Derived from current signals; no history yet (streaks arrive with :data). */
data class PetStats(val mood: Int, val energy: Int, val health: Int) {
    companion object {
        fun derive(s: Signals, mood: Mood, c: BrainConfig = BrainConfig()): PetStats {
            val moodPct = when (mood) {
                Mood.Normal -> 82
                Mood.LowBattery -> 60
                Mood.Sleepy -> 55
                Mood.Exhausted -> 45
                Mood.Sad -> 25
                Mood.Zombie -> 18
            }
            val health = when (val u = s.usage) {
                is Usage.Available -> {
                    val over = (u.todayMs / 60_000L - c.goalMin).coerceAtLeast(0)
                    (100 - over * 100 / c.goalMin.coerceAtLeast(1)).toInt()
                }
                Usage.Unavailable -> 80
            }
            return PetStats(moodPct, s.batteryPct.coerceIn(0, 100), health.coerceIn(0, 100))
        }
    }
}
