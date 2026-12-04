package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StarBankTest {

    @Test fun onlyFiveRoundsADayPay() {
        var w = StarWallet()
        repeat(7) { w = StarBank.settle(w, 40, today = 100, underGoalYesterday = false).first }
        assertEquals(200, w.stars)
        val (_, r) = StarBank.settle(w, 90, today = 100, underGoalYesterday = true)
        assertEquals(0, r.earned)
        assertFalse(r.doubled)
        assertTrue(r.newBest)
        assertEquals(0, r.paidLeft)
    }

    @Test fun aNewDayPaysAgainAndKeepsTheBank() {
        val full = StarWallet(stars = 200, best = 80, day = 100, paidToday = 5)
        val (w, r) = StarBank.settle(full, 30, today = 101, underGoalYesterday = false)
        assertEquals(230, w.stars)
        assertEquals(StarBank.PAID_ROUNDS - 1, r.paidLeft)
        assertFalse(r.newBest)
        assertEquals(80, r.best)
    }

    @Test fun underGoalYesterdayDoubles() {
        val (w, r) = StarBank.settle(StarWallet(), 50, today = 5, underGoalYesterday = true)
        assertEquals(100, w.stars)
        assertTrue(r.doubled)
        assertEquals(50, w.best)
    }

    @Test fun anEmptyRoundDoesNotUseUpAPaidOne() {
        val (w, r) = StarBank.settle(StarWallet(), 0, today = 5, underGoalYesterday = false)
        assertEquals(0, w.paidToday)
        assertEquals(StarBank.PAID_ROUNDS, r.paidLeft)
    }
}
