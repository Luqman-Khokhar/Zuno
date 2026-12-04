package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HabitsTest {
    private val min = 60_000L
    private fun day(d: Long, mins: Long, goal: Int = 180, early: Boolean = false) = DayRecord(d, mins * min, goal, early)
    private fun run(from: Long, count: Int, mins: Long) = (0 until count).map { day(from + it, mins) }

    @Test fun streakCountsConsecutiveUnderGoalDaysToYesterday() {
        assertEquals(4, Habits.streak(run(96, 4, 100), today = 100))
    }

    @Test fun overGoalDayBreaksStreak() {
        val d = run(95, 5, 100) + day(100, 300)
        assertEquals(0, Habits.streak(d, today = 101))
        assertEquals(2, Habits.streak(listOf(day(97, 400)) + run(98, 2, 100), today = 100))
    }

    @Test fun missingDayBreaksStreak() {
        assertEquals(0, Habits.streak(run(90, 5, 100), today = 100))
        assertEquals(2, Habits.streak(listOf(day(90, 100), day(98, 100), day(99, 100)), today = 100))
    }

    @Test fun todayIsNotCounted() {
        assertEquals(0, Habits.streak(listOf(day(100, 10)), today = 100))
    }

    @Test fun emptyHistory() {
        assertEquals(0, Habits.streak(emptyList(), 100))
        assertTrue(Habits.unlocked(emptyList(), 100).isEmpty())
    }

    @Test fun sevenDayStreakUnlocksShadesAndCape() {
        val u = Habits.unlocked(run(93, 7, 100), today = 100)
        assertTrue(Habits.SHADES in u && Habits.CAPE in u)
        assertFalse(Habits.CROWN in u)
    }

    @Test fun thirtyDayStreakUnlocksCrown() {
        assertTrue(Habits.CROWN in Habits.unlocked(run(70, 30, 100), today = 100))
    }

    @Test fun earnedItemsStayAfterStreakBreaks() {
        val d = run(10, 30, 100) + day(40, 600) + day(99, 600)
        assertEquals(0, Habits.streak(d, today = 100))
        val u = Habits.unlocked(d, today = 100)
        assertTrue(Habits.SHADES in u && Habits.CAPE in u && Habits.CROWN in u)
    }

    @Test fun gapOrOverGoalDaySplitsBestStreak() {
        assertEquals(4, Habits.bestStreak(run(10, 3, 100) + run(14, 4, 100) + day(18, 600), today = 100))
        assertEquals(0, Habits.bestStreak(listOf(day(100, 10)), today = 100))
    }

    @Test fun scarfNeedsTenOnGoalDaysAnywhere() {
        val d = run(10, 5, 100) + run(50, 5, 100)
        assertTrue(Habits.SCARF in Habits.unlocked(d, today = 100))
    }

    @Test fun hoodieNeedsFiveEarlyNights() {
        val d = (0 until 5).map { day(90L + it * 2, 400, early = true) }
        assertTrue(Habits.HOODIE in Habits.unlocked(d, today = 100))
        assertFalse(Habits.HOODIE in Habits.unlocked(d.take(4), today = 100))
    }

    @Test fun weekSummary() {
        val d = run(93, 5, 100) + listOf(day(98, 300), day(99, 300))
        val w = Habits.week(d, today = 100)
        assertEquals(7, w.days)
        assertEquals(5, w.daysOnGoal)
        assertTrue(w.good)
        assertEquals((5 * 100L + 2 * 300L) * min / 7, w.avgMs)
    }

    @Test fun roughWeekAndEmptyWeekNotGood() {
        assertFalse(Habits.week(run(93, 7, 400), 100).good)
        assertFalse(Habits.week(emptyList(), 100).good)
    }
}
