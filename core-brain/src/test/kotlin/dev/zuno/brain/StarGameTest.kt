package dev.zuno.brain

import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class StarGameTest {

    private val icons = listOf(Block(40f, 200f, 100f, 260f), Block(160f, 400f, 220f, 460f), Block(280f, 600f, 340f, 660f))

    private fun game(seed: Int = 1) = StarGame(1f, 400f, 800f, icons, 200f, 760f, Random(seed))

    private fun StarGame.flyThrough(s: Star) = step(0.016f, s.x - 150f, s.y, s.x + 150f, s.y, Behavior.Falling)

    @Test fun threeStarsClearOfThePetAndEachOther() {
        for (seed in 1..50) {
            val s = game(seed).stars
            assertEquals(StarGame.STARS, s.size)
            for (a in s) {
                assertTrue(a.y >= StarGame.TOP && a.y <= 800f - StarGame.BOTTOM, "$a")
                assertTrue(hypot(a.x - 200f, a.y - 760f) > 80f, "$a")
                assertTrue(s.none { it !== a && hypot(a.x - it.x, a.y - it.y) < 60f }, "$s")
            }
        }
    }

    @Test fun aFastFlightPastAStarStillTakesItAndRaisesTheCombo() {
        val g = game()
        val first = g.stars.first()
        val pops = g.flyThrough(first)
        assertTrue(pops.any { it.x == first.x && it.y == first.y })
        assertEquals(pops.sumOf { it.points }, g.score)
        assertTrue(g.combo > 1)
        assertEquals(StarGame.STARS, g.stars.size)
    }

    @Test fun walkingOrHeldTakesNothing() {
        val g = game()
        val s = g.stars.first()
        g.step(0.016f, s.x, s.y, s.x, s.y, Behavior.Dragged)
        g.step(0.016f, s.x, s.y, s.x, s.y, Behavior.Idle)
        assertEquals(0, g.score)
    }

    @Test fun eachNewIconCountsOnceAndTheFloorResets() {
        val g = game()
        g.hitBlock(icons[0])
        g.hitBlock(icons[0])
        assertEquals(2, g.combo)
        icons.forEach(g::hitBlock)
        repeat(9) { g.hitBlock(Block(it.toFloat(), 0f, 0f, 0f)) }
        assertEquals(StarGame.MAX_COMBO, g.combo)
        g.hitFloor()
        assertEquals(1, g.combo)
    }

    @Test fun onlyOneMidAirGrabPerFlight() {
        val g = game()
        assertTrue(g.tryGrab(flying = true))
        assertFalse(g.tryGrab(flying = true))
        g.step(0.016f, 0f, 0f, 0f, 0f, Behavior.Idle)
        assertTrue(g.tryGrab(flying = true))
    }

    @Test fun theRoundEndsOnTime() {
        val g = game()
        repeat(301) { g.step(0.1f, 200f, 760f, 200f, 760f, Behavior.Idle) }
        assertEquals(RoundState.TimeUp, g.state)
        assertTrue(g.stars.isEmpty())
    }

    @Test fun leavingTheHomeScreenEndsItButABlinkDoesNot() {
        val g = game()
        val before = g.stars
        g.setBlocks(emptyList(), 200f, 760f)
        g.step(0.6f, 0f, 0f, 0f, 0f, Behavior.Idle)
        g.setBlocks(icons, 200f, 760f)
        assertEquals(before, g.stars)
        g.step(1f, 0f, 0f, 0f, 0f, Behavior.Idle)
        assertEquals(RoundState.Running, g.state)
        g.setBlocks(emptyList(), 200f, 760f)
        repeat(3) { g.step(0.5f, 0f, 0f, 0f, 0f, Behavior.Idle) }
        assertEquals(RoundState.Left, g.state)
    }

    @Test fun noStarSitsInsideAnIconOrWidget() {
        val widget = Block(20f, 120f, 380f, 380f)
        val all = icons + widget
        for (seed in 1..200) {
            for (s in StarGame(1f, 400f, 800f, all, 200f, 760f, Random(seed)).stars) {
                assertTrue(all.none { s.x > it.left - 10f && s.x < it.right + 10f && s.y > it.top - 10f && s.y < it.bottom + 10f }, "$s")
            }
        }
    }

    @Test fun anotherPageBringsNewStars() {
        val g = game()
        val before = g.stars
        g.setBlocks(icons.map { Block(it.left + 20f, it.top + 40f, it.right + 20f, it.bottom + 40f) }, 200f, 760f)
        assertNotEquals(before, g.stars)
        assertEquals(StarGame.STARS, g.stars.size)
    }
}
