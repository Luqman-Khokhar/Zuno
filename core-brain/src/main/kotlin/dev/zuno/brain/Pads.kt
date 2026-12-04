package dev.zuno.brain

import kotlin.math.abs

/** Powers an icon can be given. */
enum class Pad { Trampoline, Ice, Sticky, Lava }

/** A power pinned to a place on the home screen grid, screen px. Icons are known only by where they are. */
data class PadSpot(val x: Float, val y: Float, val pad: Pad)

object Pads {
    private fun here(s: PadSpot, b: Block, tol: Float) =
        abs(s.x - (b.left + b.right) / 2f) <= tol && abs(s.y - (b.top + b.bottom) / 2f) <= tol

    /** The blocks with their powers filled in. */
    fun apply(spots: List<PadSpot>, blocks: List<Block>, tol: Float): List<Block> =
        blocks.map { b -> b.copy(pad = spots.firstOrNull { here(it, b, tol) }?.pad) }

    /** Tapping [b] steps through none, trampoline, ice, sticky, lava and back to none. */
    fun cycle(spots: List<PadSpot>, b: Block, tol: Float): List<PadSpot> {
        val old = spots.firstOrNull { here(it, b, tol) }?.pad
        val next = if (old == null) Pad.values().first() else Pad.values().getOrNull(old.ordinal + 1)
        val rest = spots.filterNot { here(it, b, tol) }
        return if (next == null) rest else rest + PadSpot((b.left + b.right) / 2f, (b.top + b.bottom) / 2f, next)
    }

    fun encode(spots: List<PadSpot>): String = spots.joinToString(";") { "${it.x},${it.y},${it.pad.name}" }

    /** Skips anything unreadable. */
    fun decode(text: String): List<PadSpot> = text.split(';').mapNotNull { part ->
        val f = part.split(',')
        if (f.size != 3) return@mapNotNull null
        val x = f[0].toFloatOrNull() ?: return@mapNotNull null
        val y = f[1].toFloatOrNull() ?: return@mapNotNull null
        val pad = Pad.values().firstOrNull { it.name == f[2] } ?: return@mapNotNull null
        PadSpot(x, y, pad)
    }
}
