package dev.zuno.brain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PetMotionTest {

    private fun motion(): PetMotion = PetMotion(1f, Random(42)).apply {
        setSize(60, 100)
        setBounds(400, 800)
        placeOnFloor(200f)
    }

    private fun PetMotion.run(seconds: Float, dt: Float = 1f / 60f) {
        var t = 0f
        while (t < seconds) { step(dt); t += dt }
    }

    @Test
    fun startsOnFloor() {
        val m = motion()
        assertEquals(700f, m.y)
    }

    @Test
    fun walkTurnsAtEdgesAndStaysInBounds() {
        val m = motion()
        var minX = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var turnedLeft = false
        var turnedRight = false
        repeat(60 * 120) {
            m.step(1f / 60f)
            minX = minOf(minX, m.x)
            maxX = maxOf(maxX, m.x)
            if (m.behavior == Behavior.Walk) { if (m.facingRight) turnedRight = true else turnedLeft = true }
        }
        assertTrue(minX >= 0f && maxX <= 340f)
        assertTrue(turnedLeft && turnedRight)
        assertEquals(700f, m.y)
    }

    @Test
    fun dragIsClampedToScreen() {
        val m = motion()
        m.grab()
        m.dragTo(-50f, 9999f)
        assertEquals(0f, m.x)
        assertEquals(700f, m.y)
        m.dragTo(9999f, -10f)
        assertEquals(340f, m.x)
        assertEquals(0f, m.y)
    }

    @Test
    fun releaseFallsToFloorThenSettles() {
        val m = motion()
        m.grab()
        m.dragTo(100f, 100f)
        m.release(0f, 0f)
        assertEquals(Behavior.Falling, m.behavior)
        m.run(0.2f)
        assertTrue(m.y > 100f && m.y < 700f)
        m.run(5f)
        assertEquals(700f, m.y)
        assertTrue(m.behavior == Behavior.Idle || m.behavior == Behavior.Walk)
    }

    @Test
    fun thrownPetBouncesOffWallAndStaysInBounds() {
        val m = motion()
        m.grab()
        m.dragTo(300f, 600f)
        m.release(3000f, 0f)
        repeat(60 * 5) {
            m.step(1f / 60f)
            assertTrue(m.x in 0f..340f)
            assertTrue(m.y in 0f..700f)
        }
    }

    @Test
    fun tapHopsThenReturnsToRest() {
        val m = motion()
        m.tap()
        var peak = 0f
        repeat(60) { m.step(1f / 60f); peak = minOf(peak, m.hopOffset) }
        assertTrue(peak < -20f)
        assertEquals(0f, m.hopOffset)
        assertEquals(1f, m.squashX)
        assertEquals(1f, m.squashY)
    }

    @Test
    fun canWalkFalseStaysIdle() {
        val m = motion()
        m.canWalk = false
        repeat(60 * 30) {
            m.step(1f / 60f)
            assertEquals(Behavior.Idle, m.behavior)
        }
    }

    @Test
    fun speedScaleSlowsWalk() {
        fun travelled(scale: Float): Float {
            val m = PetMotion(1f, Random(7)).apply { setSize(60, 100); setBounds(100000, 800); placeOnFloor(50000f); speedScale = scale }
            while (m.behavior != Behavior.Walk) m.step(1f / 60f)
            val x0 = m.x
            repeat(60) { m.step(1f / 60f) }
            return kotlin.math.abs(m.x - x0)
        }
        assertTrue(travelled(0.5f) < travelled(1f) * 0.6f)
    }

    @Test
    fun tapIgnoredWhileDragged() {
        val m = motion()
        m.grab()
        m.tap()
        m.step(0.2f)
        assertEquals(0f, m.hopOffset)
        assertFalse(m.behavior == Behavior.Idle)
    }
}
