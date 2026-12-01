package dev.zuno.brain

import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollLimitsTest {
    private val ig = "com.instagram.android"
    private val rd = "com.reddit.frontpage"

    @Test fun instagramCountsReelsNotSwipes() {
        assertEquals(0.5f, ScrollLimits.ratio(listOf(ScrollItem(ig, 400, 15, 30))), 0.001f)
    }

    @Test fun otherAppsCountSwipes() {
        assertEquals(0.5f, ScrollLimits.ratio(listOf(ScrollItem(rd, 50, 0, 100))), 0.001f)
    }

    @Test fun worstAppWins() {
        val r = ScrollLimits.ratio(listOf(ScrollItem(ig, 0, 30, 30), ScrollItem(rd, 250, 0, 100)))
        assertEquals(2.5f, r, 0.001f)
    }

    @Test fun limitZeroIsOff() {
        assertEquals(0f, ScrollLimits.ratio(listOf(ScrollItem(ig, 0, 999, 0))), 0.001f)
    }

    @Test fun emptyIsZero() {
        assertEquals(0f, ScrollLimits.ratio(emptyList()), 0.001f)
    }
}
