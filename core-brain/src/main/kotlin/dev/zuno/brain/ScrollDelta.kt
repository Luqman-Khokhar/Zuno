package dev.zuno.brain

/**
 * Stand-in for the event's own scroll delta, which Android only reports from API 28:
 * the change in scroll position, or in first visible item for lists that report no position.
 * Zero for the first event of a list. [list] names one scrollable, so two in one app are not mixed up.
 */
class ScrollDelta {
    private val last = HashMap<String, Pair<Int, Int>>()

    fun of(list: String, scrollY: Int, index: Int): Int {
        val before = last.put(list, scrollY to index) ?: return 0
        val moved = if (scrollY >= 0 && before.first >= 0) scrollY - before.first else 0
        if (moved != 0) return moved
        return if (index >= 0 && before.second >= 0) index - before.second else 0
    }
}
