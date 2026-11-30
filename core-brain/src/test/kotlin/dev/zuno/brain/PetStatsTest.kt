package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals

class PetStatsTest {
    private val c = BrainConfig(goalMin = 180)

    @Test
    fun energyFollowsBattery() {
        assertEquals(8, PetStats.derive(Signals(batteryPct = 8), Mood.LowBattery, c).energy)
    }

    @Test
    fun healthFullUnderGoal() {
        val s = Signals(usage = Usage.Available(todayMs = 60 * 60_000L, continuousMs = 0))
        assertEquals(100, PetStats.derive(s, Mood.Normal, c).health)
    }

    @Test
    fun healthDropsOverGoalAndFloorsAtZero() {
        val half = Signals(usage = Usage.Available(todayMs = 270 * 60_000L, continuousMs = 0))
        assertEquals(50, PetStats.derive(half, Mood.Sad, c).health)
        val huge = Signals(usage = Usage.Available(todayMs = 1000 * 60_000L, continuousMs = 0))
        assertEquals(0, PetStats.derive(huge, Mood.Sad, c).health)
    }

    @Test
    fun healthNeutralWithoutUsageAccess() {
        assertEquals(80, PetStats.derive(Signals(), Mood.Normal, c).health)
    }
}
