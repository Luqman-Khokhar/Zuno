package dev.zuno.brain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EffectsTest {

    private fun effects() = Effects(1f, Random(3))

    /** Runs a real throw through [fx], returning the most sparks seen at once. */
    private fun throwPet(fx: Effects, pad: Pad? = null, trail: Fx? = null, burst: Fx? = null): Int {
        val m = PetMotion(1f, Random(1))
        m.setSize(60, 100)
        m.setBounds(400, 800)
        m.placeOnFloor(100f)
        if (pad != null) m.setBlocks(listOf(Block(150f, 500f, 250f, 560f, pad)))
        m.grab()
        m.dragTo(170f, 50f)
        m.release(0f, 0f)
        var most = 0
        repeat(300) {
            m.step(0.016f)
            fx.step(0.016f, m.x + 30f, m.y + 50f, m.y + 100f, m.behavior, trail, burst)
            most = maxOf(most, fx.sparks.size)
        }
        return most
    }

    @Test fun nothingEquippedDrawsNothing() {
        assertEquals(0, throwPet(effects()))
    }

    @Test fun aTrailFollowsTheFlightAndFadesAway() {
        for (t in listOf(Fx.Sparkle, Fx.Comet, Fx.Rainbow)) {
            val fx = effects()
            assertTrue(throwPet(fx, trail = t) > 5, "$t")
            assertTrue(!fx.alive, "$t")
        }
    }

    @Test fun aHardLandingBurstsAlsoOnStickyAndLava() {
        for (pad in listOf(null, Pad.Sticky, Pad.Lava)) assertTrue(throwPet(effects(), pad, burst = Fx.Dust) >= 10, "$pad")
    }

    @Test fun catchingHimMidAirIsNoLanding() {
        val fx = effects()
        var y = 100f
        repeat(20) { y += 12f; fx.step(0.016f, 100f, y, y + 50f, Behavior.Falling, null, Fx.Dust) }
        fx.step(0.016f, 100f, y, y + 50f, Behavior.Dragged, null, Fx.Dust)
        assertTrue(!fx.alive)
    }

    @Test fun sparksAreCapped() {
        val fx = effects()
        var x = 0f
        repeat(200) { x += 200f; fx.step(0.016f, x, 100f, 150f, Behavior.Falling, Fx.Rainbow, null) }
        assertTrue(fx.sparks.size <= Effects.MAX)
    }
}
