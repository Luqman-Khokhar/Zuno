package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals

class SessionBuilderTest {
    private fun build(vararg events: AppEvent, from: Long = 1000, to: Long = 2000, ignored: Set<String> = emptySet()): List<Session> {
        val out = ArrayList<Session>()
        val b = SessionBuilder(from, to, ignored) { _, s -> out.add(s) }
        events.forEach(b::add)
        b.finish()
        return out
    }

    private fun on(t: Long, pkg: String = "a") = AppEvent(pkg, SessionBuilder.RESUMED, t)
    private fun off(t: Long, pkg: String = "a") = AppEvent(pkg, SessionBuilder.PAUSED, t)

    @Test fun sessionAcrossWindowStartIsClipped() {
        assertEquals(listOf(Session(1000, 1500)), build(on(500), off(1500)))
    }

    @Test fun openSinceBeforeTheWindowCountsToItsEnd() {
        assertEquals(listOf(Session(1000, 2000)), build(on(500)))
    }

    @Test fun sessionEndedBeforeTheWindowIsDropped() {
        assertEquals(emptyList(), build(on(100), off(900)))
    }

    @Test fun screenOffAndShutdownCloseOpenApps() {
        assertEquals(listOf(Session(1100, 1200)), build(on(1100), AppEvent("", SessionBuilder.SCREEN_OFF, 1200)))
        assertEquals(listOf(Session(1100, 1300)), build(on(1100), AppEvent("", SessionBuilder.SHUTDOWN, 1300)))
    }

    @Test fun startupForgetsAppsThatNeverPaused() {
        assertEquals(emptyList(), build(on(500), AppEvent("", SessionBuilder.STARTUP, 1500)))
    }

    @Test fun ignoredAppsAndStrayPausesDoNothing() {
        assertEquals(emptyList(), build(on(1100, "home"), off(1200, "home"), off(1300, "b"), ignored = setOf("home")))
    }
}
