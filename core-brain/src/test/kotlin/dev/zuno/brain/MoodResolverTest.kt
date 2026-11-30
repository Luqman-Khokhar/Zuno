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

    @Test
    fun lowBatteryBeatsSleepy() = assertEquals(Mood.LowBattery, mood(Signals(batteryPct = 4, hour = 2)))
}
