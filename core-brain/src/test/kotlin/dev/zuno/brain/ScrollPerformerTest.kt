package dev.zuno.brain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollPerformerTest {
    private val p = ScrollPerformer(Random(1))

    private fun run(seconds: Float) = repeat((seconds * 20).toInt()) { p.step(0.05f) }

    private fun swipe(dir: ScrollDir = ScrollDir.Up) = p.onScroll(dir, true)

    private fun fast() = repeat(ScrollPerformer.FAST_SWIPES) { swipe(); run(0.3f) }

    @Test fun swipeFollowsDirectionThenSitsAndWatches() {
        swipe(ScrollDir.Down)
        assertEquals(ScrollAct.Down, p.act)
        run(0.6f)
        assertEquals(ScrollAct.Watch, p.act)
    }

    @Test fun peeksWhileWatchingThenReturns() {
        swipe()
        run(0.7f)
        run(ScrollPerformer.PEEK_MIN + ScrollPerformer.PEEK_SPREAD + 0.1f)
        val seen = p.act
        run(1f)
        assertEquals(ScrollAct.Watch, p.act, "after $seen")
    }

    @Test fun stopsWatchingWhenScrollingStops() {
        swipe()
        run(ScrollPerformer.WATCH_TIMEOUT + 2f)
        assertEquals(ScrollAct.None, p.act)
    }

    @Test fun slowSwipesNeverMakeItDizzy() {
        repeat(12) { swipe(); run(1.5f) }
        assertEquals(ScrollAct.Watch, p.act)
    }

    @Test fun trailingEventsDoNotCountAsSwipes() {
        swipe()
        repeat(30) { p.onScroll(ScrollDir.Up, false) }
        assertEquals(ScrollAct.Up, p.act)
    }

    @Test fun fastScrollingSpinsFallsAndGetsUpOnceCalm() {
        fast()
        assertEquals(ScrollAct.Spin, p.act)
        run(ScrollPerformer.SPIN_TIME)
        assertEquals(ScrollAct.Fall, p.act)
        run(0.8f)
        assertEquals(ScrollAct.KnockedOut, p.act)
        repeat(5) { swipe(); run(1f) }
        assertEquals(ScrollAct.KnockedOut, p.act)
        run(ScrollPerformer.KO_CALM)
        assertEquals(ScrollAct.GetUp, p.act)
        run(1.2f)
        assertEquals(ScrollAct.None, p.act)
    }

    @Test fun resetForgetsEarlierSwipes() {
        repeat(ScrollPerformer.FAST_SWIPES - 1) { swipe() }
        p.reset()
        swipe()
        assertEquals(ScrollAct.Up, p.act)
    }
}
