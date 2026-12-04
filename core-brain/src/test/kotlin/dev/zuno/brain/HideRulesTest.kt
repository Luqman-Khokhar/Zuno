package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HideRulesTest {
    @Test fun hidesForSidewaysPhoneAndGames() {
        assertTrue(HideRules.autoHide(landscape = true, smallestWidthDp = 392, gameInFront = false))
        assertTrue(HideRules.autoHide(landscape = false, smallestWidthDp = 392, gameInFront = true))
        assertFalse(HideRules.autoHide(landscape = false, smallestWidthDp = 392, gameInFront = false))
        assertFalse(HideRules.autoHide(landscape = true, smallestWidthDp = 800, gameInFront = false))
    }

    @Test fun onlySlowDropsAtAnEdgeHide() {
        assertTrue(HideRules.droppedOffEdge(10f, 1000f, 0f, 1f))
        assertTrue(HideRules.droppedOffEdge(995f, 1000f, -50f, 1f))
        assertFalse(HideRules.droppedOffEdge(500f, 1000f, 0f, 1f))
        assertFalse(HideRules.droppedOffEdge(5f, 1000f, -2000f, 1f))
    }

    @Test fun napRunsOutAndSurvivesClockChanges() {
        assertEquals(1000L, HideRules.napLeft(5000L, 4000L))
        assertEquals(0L, HideRules.napLeft(5000L, 6000L))
        assertEquals(0L, HideRules.napLeft(HideRules.NAP_MS * 10, 0L))
    }
}
