package dev.zuno.brain

enum class FxSlot { Trail, Burst }

/** Looks bought with stars. Drawn in code, so they need no art. */
enum class Fx(val slot: FxSlot, val price: Int) {
    Sparkle(FxSlot.Trail, 100),
    Comet(FxSlot.Trail, 250),
    Rainbow(FxSlot.Trail, 500),
    Dust(FxSlot.Burst, 100),
    Hearts(FxSlot.Burst, 250),
    Fireworks(FxSlot.Burst, 500),
}

object StarShop {
    /** The wallet and collection after buying [item], or null if it is owned already or costs too much. */
    fun buy(wallet: StarWallet, owned: Set<Fx>, item: Fx): Pair<StarWallet, Set<Fx>>? {
        if (item in owned || wallet.stars < item.price) return null
        return wallet.copy(stars = wallet.stars - item.price) to owned + item
    }
}
