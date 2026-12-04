package dev.zuno.brain

import kotlin.math.hypot

data class Velocity(val x: Float, val y: Float)

/** Pull back and let go: turns a finger pull into a launch velocity. All in screen px. */
object Slingshot {
    /** Pull for full power, and the smallest pull that launches at all, in dp. */
    const val FULL_PULL = 110f
    const val MIN_PULL = 16f
    /** Launch speed per unit of pull, 1/s. */
    const val POWER = 20f
    private const val MAX_GAIN = 3f

    /** Opposite to the pull from ([downX], [downY]) to the finger. Zero for a pull too small to count. */
    fun velocity(downX: Float, downY: Float, x: Float, y: Float, screenW: Float, screenH: Float, dp: Float): Velocity {
        val full = FULL_PULL * dp
        val px = stretch(x - downX, downX, screenW, full)
        val py = stretch(y - downY, downY, screenH, full)
        val len = hypot(px, py)
        if (len < MIN_PULL * dp) return Velocity(0f, 0f)
        val k = minOf(len, full) / len * POWER
        return Velocity(-px * k, -py * k)
    }

    /** How hard [v] throws, 0 to 1 (a full pull). */
    fun power(v: Velocity, dp: Float) = (hypot(v.x, v.y) / (FULL_PULL * dp * POWER)).coerceIn(0f, 1f)

    /** Where the pull runs into a screen edge there is little room, so each px there counts for more. */
    private fun stretch(travel: Float, from: Float, size: Float, full: Float): Float {
        val room = if (travel > 0f) size - from else from
        return travel * (full / maxOf(room, 1f)).coerceIn(1f, MAX_GAIN)
    }
}
