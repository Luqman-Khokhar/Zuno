package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals

class MoodResolverTest {

    private fun mood(s: Signals, c: BrainConfig = BrainConfig()) = MoodResolver.resolve(s, c)

    @Test
    fun defaultIsNormal() = assertEquals(Mood.Normal, mood(Signals()))

    @Test
    fun lowBatteryDefaultThresholdEdges() {
        assertEquals(Mood.Normal, mood(Signals(batteryPct = 6)))
        assertEquals(Mood.LowBattery, mood(Signals(batteryPct = 5)))
        assertEquals(Mood.LowBattery, mood(Signals(batteryPct = 1)))
    }

    @Test
    fun lowBatteryCustomThreshold() {
        val c = BrainConfig(lowBatteryPct = 20)
        assertEquals(Mood.LowBattery, mood(Signals(batteryPct = 20), c))
        assertEquals(Mood.Normal, mood(Signals(batteryPct = 21), c))
    }

    @Test
    fun chargingCancelsLowBattery() = assertEquals(Mood.Normal, mood(Signals(batteryPct = 3, charging = true)))

    @Test
    fun nightBoundaries() {
        assertEquals(Mood.Normal, mood(Signals(hour = 23)))
        assertEquals(Mood.Sleepy, mood(Signals(hour = 0)))
        assertEquals(Mood.Sleepy, mood(Signals(hour = 5)))
        assertEquals(Mood.Normal, mood(Signals(hour = 6)))
    }

    @Test
    fun nightWrapsMidnightWhenConfigured() {
        val c = BrainConfig(nightStartHour = 22, nightEndHour = 6)
        assertEquals(Mood.Sleepy, mood(Signals(hour = 23), c))
        assertEquals(Mood.Sleepy, mood(Signals(hour = 2), c))
        assertEquals(Mood.Normal, mood(Signals(hour = 12), c))
    }

    private fun use(contMin: Long, todayMin: Long = contMin) =
        Signals(usage = Usage.Available(todayMin * 60_000L, contMin * 60_000L))

    @Test
    fun usageUnavailableIgnoresUsageRules() = assertEquals(Mood.Normal, mood(Signals(usage = Usage.Unavailable)))

    @Test
    fun escalationExhaustedThenZombie() {
        assertEquals(Mood.Normal, mood(use(59, 59)))
        assertEquals(Mood.Exhausted, mood(use(60)))
        assertEquals(Mood.Exhausted, mood(use(179)))
        assertEquals(Mood.Zombie, mood(use(180)))
    }

    @Test
    fun sadWhenOverGoalButNotContinuous() {
        assertEquals(Mood.Normal, mood(use(10, 180)))
        assertEquals(Mood.Sad, mood(use(10, 181)))
        assertEquals(Mood.Normal, mood(use(10, 200), BrainConfig(goalMin = 240)))
    }

    @Test
    fun exhaustedBeatsSadAndNightBeatsZombie() {
        assertEquals(Mood.Exhausted, mood(use(90, 300)))
        assertEquals(Mood.Sleepy, mood(use(200).copy(hour = 2)))
        assertEquals(Mood.LowBattery, mood(use(200).copy(batteryPct = 3)))
    }

    @Test
    fun lowBatteryBeatsSleepy() = assertEquals(Mood.LowBattery, mood(Signals(batteryPct = 4, hour = 2)))

    @Test fun scrollOverLimitIsExhausted() {
        assertEquals(Mood.Exhausted, MoodResolver.resolve(Signals(scrollRatio = 1.0f)))
        assertEquals(Mood.Exhausted, MoodResolver.resolve(Signals(scrollRatio = 1.5f, usage = Usage.Available(0, 0))))
    }

    @Test fun scrollDoubleLimitIsZombie() {
        assertEquals(Mood.Zombie, MoodResolver.resolve(Signals(scrollRatio = 2.0f)))
    }

    @Test fun underLimitChangesNothing() {
        assertEquals(Mood.Normal, MoodResolver.resolve(Signals(scrollRatio = 0.9f)))
    }

    @Test fun lowBatteryStillWinsOverScroll() {
        assertEquals(Mood.LowBattery, MoodResolver.resolve(Signals(batteryPct = 3, scrollRatio = 3f)))
    }
}
