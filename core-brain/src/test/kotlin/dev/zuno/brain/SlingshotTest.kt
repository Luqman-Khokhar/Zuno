package dev.zuno.brain

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlingshotTest {

    private fun pull(dx: Float, dy: Float, fromX: Float = 200f, fromY: Float = 400f) =
        Slingshot.velocity(fromX, fromY, fromX + dx, fromY + dy, 400f, 800f, 1f)

    @Test fun launchesOppositeToThePull() {
        val v = pull(-30f, 40f)
        assertTrue(v.x > 0f && v.y < 0f)
        assertEquals(50f * Slingshot.POWER, hypot(v.x, v.y), 0.5f)
    }

    @Test fun powerStopsGrowingPastAFullPull() {
        val v = pull(0f, 300f)
        assertEquals(-Slingshot.FULL_PULL * Slingshot.POWER, v.y, 0.5f)
    }

    @Test fun aTinyPullDoesNothing() {
        assertEquals(Velocity(0f, 0f), pull(5f, 5f))
    }

    @Test fun aShortPullAtTheBottomEdgeIsStillStrong() {
        val roomy = pull(0f, 40f)
        val cramped = pull(0f, 40f, fromY = 760f)
        assertTrue(cramped.y < roomy.y * 2f, "roomy=${roomy.y} cramped=${cramped.y}")
    }

    private fun aiming(vararg blocks: Block): PetMotion {
        val m = PetMotion(1f)
        m.setSize(60, 100)
        m.setBounds(400, 800)
        m.placeOnFloor(100f)
        m.setBlocks(blocks.toList())
        m.grab()
        return m
    }

    @Test fun previewStaysBetweenCeilingAndFloor() {
        for (vy in listOf(-2200f, 2200f)) {
            val ys = aiming().preview(300f, vy, 20).points.map { it.second }
            assertTrue(ys.all { it in 0f..700f }, "$ys")
        }
    }

    @Test fun previewArcRisesThenFalls() {
        val ys = aiming().preview(0f, -1200f, 20).points.map { it.second }
        assertTrue(ys.first() < 700f)
        assertTrue(ys.last() > ys.min())
    }

    @Test fun previewBouncesOffAnIcon() {
        val open = aiming().preview(0f, -1500f, 12).points.minOf { it.second }
        val blocked = aiming(Block(60f, 400f, 200f, 460f)).preview(0f, -1500f, 12).points.minOf { it.second }
        assertTrue(open < 400f && blocked >= 460f, "open=$open blocked=$blocked")
    }

    @Test fun previewIsTheRealThrowAndLeavesHimAlone() {
        val m = aiming(Block(150f, 500f, 260f, 560f, Pad.Trampoline))
        var hits = 0
        m.onBlockHit = { hits++ }
        val path = m.preview(250f, -1600f, 10).points
        assertEquals(100f to 700f, m.x to m.y)
        assertEquals(Behavior.Dragged, m.behavior)
        assertEquals(0, hits)
        m.release(250f, -1600f)
        for (p in path) {
            repeat(3) { m.step(1f / 60f) }
            assertEquals(p, m.x to m.y)
        }
    }

    @Test fun previewHoldsAtOtherFrameRates() {
        for (fps in listOf(30, 90, 120)) {
            val m = aiming(Block(150f, 500f, 260f, 560f, Pad.Trampoline))
            val path = m.preview(250f, -1600f, 10).points
            m.release(250f, -1600f)
            // Every second dot is 0.1 s of flight.
            for (i in 1 until path.size step 2) {
                repeat(fps / 10) { m.step(1f / fps) }
                assertEquals(path[i].first, m.x, 0.01f, "$fps fps, dot $i")
                assertEquals(path[i].second, m.y, 0.01f, "$fps fps, dot $i")
            }
        }
    }

    @Test fun previewEndsWhereStickyStopsHim() {
        val path = aiming(Block(0f, 500f, 400f, 560f, Pad.Sticky)).apply { dragTo(100f, 100f) }.preview(0f, 0f, 30).points
        assertTrue(path.size < 30, "$path")
        assertEquals(400f, path.last().second)
    }

    @Test fun previewMarksTheFirstBounce() {
        val clear = aiming().preview(0f, -600f, 6)
        assertEquals(clear.points.size, clear.bounceAt)
        val blocked = aiming(Block(60f, 400f, 200f, 460f)).preview(0f, -1500f, 12)
        assertTrue(blocked.bounceAt in 1 until blocked.points.size, "$blocked")
        assertTrue(blocked.points[blocked.bounceAt].second >= 460f, "$blocked")
    }

    @Test fun powerRunsFromNothingToFull() {
        assertEquals(0f, Slingshot.power(Velocity(0f, 0f), 1f))
        assertEquals(0.5f, Slingshot.power(pull(0f, Slingshot.FULL_PULL / 2), 1f), 0.01f)
        assertEquals(1f, Slingshot.power(pull(0f, 300f), 1f), 0.001f)
    }
}
