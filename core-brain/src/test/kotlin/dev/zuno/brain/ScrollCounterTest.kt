package dev.zuno.brain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScrollCounterTest {
    private val ig = "com.instagram.android"

    /** Replays one swipe: events spaced 115 ms, easing out like the real log. */
    private fun ScrollCounter.swipe(pkg: String, surface: ScrollSurface, start: Long, sign: Int = 1, firstDy: Int = 480): List<ScrollOutcome> {
        val dys = listOf(1.0, 0.95, 0.85, 0.6, 0.38, 0.23, 0.13, 0.06, 0.01)
        return dys.mapIndexed { i, f -> onScroll(pkg, surface, sign * (firstDy * f).toInt().coerceAtLeast(1), 0, start + i * 115L) }
    }

    @Test fun oneSwipeTailCountsOnce() {
        val c = ScrollCounter()
        assertEquals(1, c.swipe(ig, ScrollSurface.Feed, 0).count { it.newSwipe })
    }

    @Test fun twoSwipesCountTwice() {
        val c = ScrollCounter()
        val a = c.swipe(ig, ScrollSurface.Feed, 0).count { it.newSwipe }
        val b = c.swipe(ig, ScrollSurface.Feed, 1500).count { it.newSwipe }
        assertEquals(2, a + b)
    }

    @Test fun reswipeDuringTailCounts() {
        val c = ScrollCounter()
        assertEquals(true, c.onScroll(ig, ScrollSurface.Feed, 480, 0, 0).newSwipe)
        assertEquals(false, c.onScroll(ig, ScrollSurface.Feed, 100, 0, 115).newSwipe)
        assertEquals(true, c.onScroll(ig, ScrollSurface.Feed, 700, 0, 230).newSwipe)
    }

    @Test fun directionFollowsSign() {
        val c = ScrollCounter()
        assertEquals(ScrollDir.Up, c.onScroll(ig, ScrollSurface.Feed, 300, 0, 0).dir)
        assertEquals(ScrollDir.Down, c.onScroll(ig, ScrollSurface.Feed, -300, 0, 1000).dir)
    }

    @Test fun directionFlipIsNewSwipe() {
        val c = ScrollCounter()
        c.onScroll(ig, ScrollSurface.Feed, 300, 0, 0)
        assertEquals(true, c.onScroll(ig, ScrollSurface.Feed, -300, 0, 100).newSwipe)
    }

    @Test fun zeroDyIsIgnored() {
        val c = ScrollCounter()
        val o = c.onScroll(ig, ScrollSurface.Feed, 0, 0, 0)
        assertNull(o.dir)
        assertEquals(false, o.newSwipe)
    }

    @Test fun reelAdvancesOnlyForward() {
        val c = ScrollCounter()
        assertEquals(false, c.onScroll(ig, ScrollSurface.Reels, 0, 0, 0).reelAdvance)
        assertEquals(true, c.onScroll(ig, ScrollSurface.Reels, 760, 1, 100).reelAdvance)
        assertEquals(false, c.onScroll(ig, ScrollSurface.Reels, 500, 1, 220).reelAdvance)
        assertEquals(true, c.onScroll(ig, ScrollSurface.Reels, 740, 2, 2000).reelAdvance)
        assertEquals(false, c.onScroll(ig, ScrollSurface.Reels, -900, 1, 4000).reelAdvance)
        assertEquals(true, c.onScroll(ig, ScrollSurface.Reels, 740, 2, 6000).reelAdvance)
    }

    @Test fun leavingReelsResetsIndex() {
        val c = ScrollCounter()
        c.onScroll(ig, ScrollSurface.Reels, 0, 5, 0)
        c.onScroll(ig, ScrollSurface.Feed, 300, 0, 1000)
        assertEquals(false, c.onScroll(ig, ScrollSurface.Reels, 0, 0, 2000).reelAdvance)
    }

    @Test fun appsAreIndependent() {
        val c = ScrollCounter()
        c.onScroll(ig, ScrollSurface.Feed, 300, 0, 0)
        assertEquals(true, c.onScroll("com.reddit.frontpage", ScrollSurface.Feed, 300, 0, 50).newSwipe)
    }

    @Test fun classify() {
        assertEquals(ScrollSurface.Reels, ScrollSurfaces.classify(ig, "com.instagram.android:id/clips_viewer_view_pager"))
        assertEquals(ScrollSurface.Feed, ScrollSurfaces.classify(ig, "android:id/list"))
        assertEquals(ScrollSurface.Feed, ScrollSurfaces.classify("com.google.android.youtube", null))
        assertNull(ScrollSurfaces.classify("com.whatsapp", "android:id/list"))
    }
}
