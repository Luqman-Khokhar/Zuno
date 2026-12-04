package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollDeltaTest {
    @Test fun followsScrollPosition() {
        val d = ScrollDelta()
        assertEquals(0, d.of("a", 100, 0))
        assertEquals(250, d.of("a", 350, 0))
        assertEquals(-50, d.of("a", 300, 0))
    }

    @Test fun fallsBackToListIndex() {
        val d = ScrollDelta()
        d.of("a", 0, 3)
        assertEquals(1, d.of("a", 0, 4))
        assertEquals(-2, d.of("a", -1, 2))
        assertEquals(0, d.of("a", -1, -1))
    }

    @Test fun appsAreKeptApart() {
        val d = ScrollDelta()
        d.of("a", 100, 0)
        assertEquals(0, d.of("b", 500, 0))
        assertEquals(20, d.of("a", 120, 0))
    }
}
