package dev.zuno.brain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ArenaLevelsTest {

    private fun level(seed: Int, w: Float = 1080f, h: Float = 2392f, dp: Float = 2.75f) = ArenaLevels.make(w, h, dp, Random(seed))

    @Test fun iconsNeverOverlapAndStayInTheirArea() {
        repeat(200) { seed ->
            val b = level(seed)
            for (a in b) {
                assertTrue(a.left >= 0f && a.right <= 1080f, "$a")
                assertTrue(a.top >= ArenaLevels.TOP * 2.75f - 0.5f && a.bottom <= 2392f - ArenaLevels.BOTTOM * 2.75f + 0.5f, "$a")
                for (o in b) if (o !== a) assertTrue(a.right <= o.left || o.right <= a.left || a.bottom <= o.top || o.bottom <= a.top, "$a $o")
            }
        }
    }

    @Test fun aboutAThirdHavePowersAndLavaIsNeverLowest() {
        repeat(200) { seed ->
            val b = level(seed)
            assertEquals(b.size / 3, b.count { it.pad != null }, "seed $seed")
            assertTrue(b.count { it.pad == Pad.Lava } in 1..2)
            val lowest = b.maxOf { it.top }
            // Icons in one row sit at slightly different heights; rows are far further apart than this.
            assertTrue(b.none { it.pad == Pad.Lava && it.top > lowest - 60f * 2.75f }, "seed $seed")
            assertTrue(b.any { it.pad == Pad.Trampoline })
        }
    }

    @Test fun everyPowerTurnsUp() {
        val seen = (0 until 50).flatMap { level(it) }.mapNotNull { it.pad }.toSet()
        assertEquals(Pad.values().toSet(), seen)
    }

    @Test fun targetsRiseThenLevelOff() {
        assertEquals(30, ArenaLevels.target(1))
        assertEquals(80, ArenaLevels.target(6))
        assertEquals(200, ArenaLevels.target(18))
        assertEquals(200, ArenaLevels.target(Int.MAX_VALUE))
    }

    @Test fun reachingTheTargetWinsAtOnceAndMissingItLoses() {
        fun round() = StarGame(2.75f, 1080f, 2392f, level(2), 540f, 2300f, Random(2), target = 10)
        val won = round()
        val s = won.stars.first()
        won.step(0.016f, s.x, s.y, s.x, s.y, Behavior.Falling)
        assertEquals(RoundState.Won, won.state)
        val lost = round()
        lost.step(StarGame.ROUND_S + 1f, 540f, 2300f, 540f, 2300f, Behavior.Idle)
        assertEquals(RoundState.TimeUp, lost.state)
    }

    @Test fun everyLevelIsDifferent() {
        val r = Random(5)
        assertNotEquals(ArenaLevels.make(1080f, 2392f, 2.75f, r), ArenaLevels.make(1080f, 2392f, 2.75f, r))
    }

    @Test fun aSmallScreenStillGetsAPlayableLevel() {
        val b = level(1, 320f, 480f, 1f)
        assertTrue(b.isNotEmpty())
        assertTrue(b.all { it.right <= 320f })
    }

    @Test fun starsFindRoomOnALevel() {
        repeat(50) { seed ->
            val game = StarGame(2.75f, 1080f, 2392f, level(seed), 540f, 2300f, Random(seed))
            assertEquals(StarGame.STARS, game.stars.size, "seed $seed")
        }
    }
}
