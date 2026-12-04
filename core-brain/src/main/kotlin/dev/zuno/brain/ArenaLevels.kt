package dev.zuno.brain

import kotlin.random.Random

/**
 * Game mode levels: icon blocks scattered over the screen with powers already on them. A new level can be
 * made for ever. Positions are screen px.
 */
object ArenaLevels {
    const val ICON = 56f
    private const val FIRST_TARGET = 30
    private const val TARGET_STEP = 10
    private const val TOP_TARGET = 200

    /** Score needed to pass [level] within one round: a little more each time, up to a ceiling. */
    fun target(level: Int) = (FIRST_TARGET + TARGET_STEP * (maxOf(level, 1) - 1).coerceAtMost(TOP_TARGET)).coerceAtMost(TOP_TARGET)

    /** Every this many levels he suggests a break. */
    const val BREAK_AT = 10
    private const val CELL = 96f
    private const val GAP = 20f
    /** Room above the highest icon to land on it, under the score bar, dp. */
    const val TOP = 180f
    /** Room above the floor for the pet to stand and aim, dp. */
    const val BOTTOM = 130f
    private const val FILL = 0.45f
    private const val FEWEST = 6
    private const val MOST = 18

    fun make(screenW: Float, floorY: Float, dp: Float, rng: Random = Random.Default): List<Block> {
        val cols = maxOf(1, (screenW / (CELL * dp)).toInt())
        val cellW = screenW / cols
        val rows = maxOf(1, ((floorY - (TOP + BOTTOM) * dp) / (CELL * dp)).toInt())
        val count = (cols * rows * FILL).toInt().coerceIn(minOf(FEWEST, cols * rows), minOf(MOST, cols * rows))
        // Rows share the whole height, so no empty band is left above the floor.
        val rowH = maxOf(CELL * dp, (floorY - (TOP + BOTTOM) * dp) / rows)
        val cells = (0 until cols * rows).shuffled(rng).take(count)
        val size = ICON * dp
        // Each icon wanders inside its own cell, so two can never overlap.
        val blocks = cells.map { c ->
            val left = (c % cols) * cellW + GAP / 2 * dp + rng.nextFloat() * maxOf(0f, cellW - size - GAP * dp)
            val top = TOP * dp + (c / cols) * rowH + rng.nextFloat() * (rowH - size - GAP * dp)
            Block(left, top, left + size, top + size)
        }
        return power(blocks, rowH, rng)
    }

    /** About a third get a power: mostly bounce and ice, one sticky, and lava never in the lowest row. */
    private fun power(blocks: List<Block>, rowH: Float, rng: Random): List<Block> {
        val special = maxOf(1, blocks.size / 3)
        val lowest = blocks.maxOfOrNull { it.top } ?: return blocks
        val order = blocks.indices.shuffled(rng).toMutableList()
        val pads = HashMap<Int, Pad>()
        val lava = if (blocks.size >= 12) 2 else 1
        for (i in order.filter { blocks[it].top < lowest - rowH / 2 }.take(minOf(lava, special - 1))) {
            pads[i] = Pad.Lava
            order.remove(i)
        }
        // Always a bounce first, then ice and goo in either order, so no power is missing for ever.
        val kinds = listOf(Pad.Trampoline) + listOf(Pad.Ice, Pad.Sticky).shuffled(rng)
        order.take(special - pads.size).forEachIndexed { n, i ->
            pads[i] = kinds.getOrElse(n) { if (n % 2 == 0) Pad.Trampoline else Pad.Ice }
        }
        return blocks.mapIndexed { i, b -> b.copy(pad = pads[i]) }
    }
}
