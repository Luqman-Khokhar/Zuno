package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals

class UsageMathTest {
    private val min = 60_000L
    private val gap = 5 * min

    private fun calc(now: Long, vararg s: Session) = UsageMath.compute(s.toList(), now, gap)

    @Test
    fun emptyIsZero() = assertEquals(Usage.Available(0, 0), calc(100 * min))

    @Test
    fun overlappingSessionsAreNotDoubleCounted() {
        val u = calc(31 * min, Session(0, 10 * min), Session(5 * min, 20 * min), Session(20 * min, 30 * min))
        assertEquals(30 * min, u.todayMs)
        assertEquals(30 * min, u.continuousMs)
    }

    @Test
    fun smallGapKeepsBlockAndSumsOnlyUseTime() {
        val u = calc(31 * min, Session(0, 10 * min), Session(13 * min, 30 * min))
        assertEquals(27 * min, u.todayMs)
        assertEquals(27 * min, u.continuousMs)
    }

    @Test
    fun bigGapResetsContinuous() {
        val u = calc(31 * min, Session(0, 10 * min), Session(20 * min, 30 * min))
        assertEquals(20 * min, u.todayMs)
        assertEquals(10 * min, u.continuousMs)
    }

    @Test
    fun idleLongerThanGapIsZeroContinuous() {
        val u = calc(60 * min, Session(0, 30 * min))
        assertEquals(30 * min, u.todayMs)
        assertEquals(0L, u.continuousMs)
    }

    @Test
    fun gapEdgeIsInclusive() {
        val u = calc(30 * min, Session(0, 10 * min), Session(15 * min, 30 * min))
        assertEquals(25 * min, u.continuousMs)
    }
}
