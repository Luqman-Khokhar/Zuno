package dev.zuno.brain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PetBlocksTest {

    private val icon = Block(150f, 500f, 250f, 560f)

    private fun motion(): PetMotion = PetMotion(1f, Random(42)).apply {
        setSize(60, 100)
        setBounds(400, 800)
        placeOnFloor(200f)
        setBlocks(listOf(icon))
    }

    private fun PetMotion.run(seconds: Float) = repeat((seconds * 100).toInt()) { step(0.01f) }

    private fun PetMotion.throwFrom(px: Float, py: Float, vx: Float = 0f, vy: Float = 0f) {
        grab()
        dragTo(px, py)
        release(vx, vy)
    }

    @Test fun landsOnABlock() {
        val m = motion()
        m.throwFrom(170f, 100f)
        m.run(1.5f)
        assertEquals(400f, m.y)
    }

    @Test fun dropsToTheFloorWhenTheBlockDisappears() {
        val m = motion()
        m.throwFrom(170f, 100f)
        m.run(1.5f)
        m.setBlocks(emptyList())
        m.run(2f)
        assertEquals(700f, m.y)
    }

    @Test fun missesABlockBesideIt() {
        val m = motion()
        m.throwFrom(10f, 100f)
        m.run(2f)
        assertEquals(700f, m.y)
    }

    @Test fun bouncesOffTheSide() {
        val m = motion()
        m.throwFrom(60f, 470f, vx = 1000f, vy = -300f)
        m.run(0.1f)
        assertTrue(m.x <= 90f, "x=${m.x}")
    }

    @Test fun leavingTheIconHeStandsOnIsNoHit() {
        val m = motion()
        var hits = 0
        m.onBlockHit = { hits++ }
        m.throwFrom(170f, 100f)
        m.run(1.5f)
        assertTrue(hits > 0)
        hits = 0
        m.grab()
        m.release(300f, 100f)
        m.run(0.05f)
        assertEquals(0, hits)
    }

    @Test fun walksOffTheEdgeAndFalls() {
        val m = motion()
        m.throwFrom(170f, 100f)
        m.run(1.5f)
        assertEquals(400f, m.y)
        var steps = 0
        while (m.y != 700f && steps < 12_000) { m.step(0.01f); steps++ }
        assertEquals(700f, m.y)
    }
}
