package dev.zuno.brain

import kotlin.math.abs

/** When the pet should get out of the way. */
object HideRules {
    /** A phone this wide or wider is a tablet, where landscape is just normal use. */
    private const val TABLET_DP = 600
    /** A drag let go this close to a side, dp, and this slowly, dp/s, means "off you go". */
    private const val EDGE_DP = 16f
    private const val SLOW_DP = 300f

    const val NAP_MS = 3_600_000L

    /** Full-screen video turns a phone sideways; a game is hidden from whatever way it is held. */
    fun autoHide(landscape: Boolean, smallestWidthDp: Int, gameInFront: Boolean): Boolean =
        gameInFront || (landscape && smallestWidthDp < TABLET_DP)

    /** A slow drop at a side edge. A fast fling at the wall is play, not hiding. */
    fun droppedOffEdge(fingerX: Float, screenW: Float, velX: Float, dp: Float): Boolean =
        (fingerX <= EDGE_DP * dp || fingerX >= screenW - EDGE_DP * dp) && abs(velX) < SLOW_DP * dp

    /** Time left of a nap ending at [until]; a clock set back never stretches it past one nap. */
    fun napLeft(until: Long, now: Long): Long = (until - now).let { if (it <= 0 || it > NAP_MS) 0L else it }
}
