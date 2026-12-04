package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StarShopTest {

    @Test fun buyingSpendsStarsAndKeepsTheRest() {
        val (w, owned) = StarShop.buy(StarWallet(stars = 260, best = 90), emptySet(), Fx.Comet)!!
        assertEquals(10, w.stars)
        assertEquals(90, w.best)
        assertEquals(setOf(Fx.Comet), owned)
    }

    @Test fun cannotOverspendOrBuyTwice() {
        assertNull(StarShop.buy(StarWallet(stars = 99), emptySet(), Fx.Sparkle))
        assertNull(StarShop.buy(StarWallet(stars = 999), setOf(Fx.Sparkle), Fx.Sparkle))
    }
}
