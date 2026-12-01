package dev.zuno.brain

/** One tracked app's count today against the user's own limit. limit 0 = off for that app. */
data class ScrollItem(val pkg: String, val swipes: Int, val reels: Int, val limit: Int)

object ScrollLimits {
    private const val INSTAGRAM = "com.instagram.android"

    /** Instagram is counted in reels (page changes in Reels). Every other app counts swipes. */
    fun usesReels(pkg: String): Boolean = pkg == INSTAGRAM

    fun defaultLimit(pkg: String): Int = if (usesReels(pkg)) 30 else 100

    fun step(pkg: String): Int = if (usesReels(pkg)) 5 else 10

    fun count(pkg: String, swipes: Int, reels: Int): Int = if (usesReels(pkg)) reels else swipes

    /** Worst app: count / limit, ignoring apps whose limit is off. */
    fun ratio(items: List<ScrollItem>): Float =
        items.filter { it.limit > 0 }.maxOfOrNull { count(it.pkg, it.swipes, it.reels).toFloat() / it.limit } ?: 0f
}
