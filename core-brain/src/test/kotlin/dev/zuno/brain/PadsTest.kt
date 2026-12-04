package dev.zuno.brain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PadsTest {

    private val icon = Block(150f, 500f, 250f, 560f)

    private fun motion(pad: Pad?): PetMotion = PetMotion(1f, Random(42)).apply {
        setSize(60, 100)
        setBounds(400, 800)
        placeOnFloor(200f)
        setBlocks(listOf(icon.copy(pad = pad)))
    }

    /** Dropped from above the icon; returns the highest point reached after first touching it. */
    private fun reboundTop(m: PetMotion, vx: Float = 0f): Float {
        var touched = false
        var top = Float.MAX_VALUE
        m.onBlockHit = { touched = true }
        m.grab()
        m.dragTo(170f, 150f)
        m.release(vx, 0f)
        repeat(90) {
            m.step(0.01f)
            if (touched) top = minOf(top, m.y)
        }
        return top
    }

    @Test fun aTrampolineBouncesHigher() {
        assertTrue(reboundTop(motion(Pad.Trampoline)) < reboundTop(motion(null)) - 50f)
    }

    @Test fun stickyStopsHimDead() {
        val m = motion(Pad.Sticky)
        reboundTop(m, vx = 60f)
        assertEquals(400f, m.y)
        assertEquals(Behavior.Idle, m.behavior)
    }

    @Test fun iceKeepsHimSliding() {
        val plain = motion(null).also { reboundTop(it, vx = 60f) }
        val ice = motion(Pad.Ice).also { reboundTop(it, vx = 60f) }
        assertTrue(ice.x > plain.x, "ice=${ice.x} plain=${plain.x}")
    }

    @Test fun lavaThrowsHimOffAndSideways() {
        val m = motion(Pad.Lava)
        assertTrue(reboundTop(m) < 200f)
        repeat(500) { m.step(0.01f) }
        assertEquals(700f, m.y)
    }

    @Test fun lavaBesideAWallCannotTrapHim() {
        for (left in listOf(15f, 325f)) for (top in listOf(80f, 100f, 140f, 200f, 300f, 500f)) for (vx in listOf(-200f, 0f, 200f)) {
            val m = motion(null)
            m.setBlocks(listOf(Block(left, top, left + 60f, top + 60f, Pad.Lava)))
            m.grab()
            m.dragTo(left, 0f)
            m.release(vx, 0f)
            repeat(1500) { m.step(0.01f) }
            assertEquals(700f, m.y, "left=$left top=$top vx=$vx")
        }
    }

    @Test fun lavaBreaksTheCombo() {
        val g = StarGame(1f, 400f, 800f, listOf(icon), 200f, 760f, Random(1))
        g.hitBlock(icon)
        assertEquals(2, g.combo)
        g.hitBlock(icon.copy(pad = Pad.Lava))
        assertEquals(1, g.combo)
    }

    @Test fun tappingCyclesThroughEveryPowerAndOff() {
        var spots = emptyList<PadSpot>()
        for (pad in Pad.values()) {
            spots = Pads.cycle(spots, icon, 10f)
            assertEquals(pad, Pads.apply(spots, listOf(icon), 10f).first().pad)
        }
        spots = Pads.cycle(spots, icon, 10f)
        assertTrue(spots.isEmpty())
    }

    @Test fun aPowerStaysWithItsSpotAndSurvivesSaving() {
        val spots = Pads.decode(Pads.encode(Pads.cycle(emptyList(), icon, 10f)) + ";junk;1,2,Nope")
        assertEquals(1, spots.size)
        val (near, far) = Pads.apply(spots, listOf(Block(153f, 502f, 253f, 562f), Block(10f, 10f, 60f, 60f)), 10f)
        assertEquals(Pad.Trampoline, near.pad)
        assertNull(far.pad)
    }
}
