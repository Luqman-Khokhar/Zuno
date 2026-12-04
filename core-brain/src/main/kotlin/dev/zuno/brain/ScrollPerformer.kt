package dev.zuno.brain

import kotlin.random.Random

/** What the pet is acting out while the user scrolls. [onceMs] is set for acts that play a single time. */
enum class ScrollAct(val onceMs: Int? = null) {
    None,
    Watch,
    Up(600),
    Down(480),
    Peek(900),
    Spin,
    Fall(660),
    KnockedOut,
    GetUp(1080),
}

/**
 * Pure-Kotlin script for the scroll animations: sit and watch, follow each swipe, peek at the user,
 * and get dizzy, fall over and get up again when they scroll too fast.
 */
class ScrollPerformer(private val rng: Random = Random.Default) {

    var act = ScrollAct.None
        private set

    /** Seconds spent in the current [act]. */
    var elapsed = 0f
        private set

    private var clock = 0f
    private var lastSwipeAt = 0f
    private var nextPeek = 0f
    private val swipes = ArrayDeque<Float>()

    /** [newSwipe] is false for the trailing events of a swipe already seen. */
    fun onScroll(dir: ScrollDir, newSwipe: Boolean) {
        lastSwipeAt = clock
        if (dizzy || !newSwipe) return
        swipes.addLast(clock)
        while (swipes.first() < clock - FAST_WINDOW) swipes.removeFirst()
        if (swipes.size >= FAST_SWIPES) {
            swipes.clear()
            enter(ScrollAct.Spin)
        } else {
            enter(if (dir == ScrollDir.Up) ScrollAct.Up else ScrollAct.Down)
        }
    }

    fun step(dt: Float) {
        clock += dt
        if (act == ScrollAct.None) return
        elapsed += dt
        val done = act.onceMs?.let { elapsed * 1000f >= it } ?: false
        val quiet = clock - lastSwipeAt
        when (act) {
            ScrollAct.Up, ScrollAct.Down, ScrollAct.Peek -> if (done) enter(ScrollAct.Watch)
            ScrollAct.Watch -> if (quiet >= WATCH_TIMEOUT) end() else if (elapsed >= nextPeek) enter(ScrollAct.Peek)
            ScrollAct.Spin -> if (elapsed >= SPIN_TIME) enter(ScrollAct.Fall)
            ScrollAct.Fall -> if (done) enter(ScrollAct.KnockedOut)
            ScrollAct.KnockedOut -> if (elapsed >= KO_MIN && quiet >= KO_CALM) enter(ScrollAct.GetUp)
            ScrollAct.GetUp -> if (done) reset()
            ScrollAct.None -> {}
        }
    }

    /** Pet grabbed or screen off: drop the act and forget recent swipes. */
    fun reset() {
        swipes.clear()
        end()
    }

    private fun end() {
        act = ScrollAct.None
        elapsed = 0f
    }

    private val dizzy get() = act == ScrollAct.Spin || act == ScrollAct.Fall || act == ScrollAct.KnockedOut || act == ScrollAct.GetUp

    private fun enter(next: ScrollAct) {
        act = next
        elapsed = 0f
        if (next == ScrollAct.Watch) nextPeek = PEEK_MIN + rng.nextFloat() * PEEK_SPREAD
    }

    companion object {
        const val FAST_SWIPES = 6
        const val FAST_WINDOW = 5f
        const val SPIN_TIME = 1.8f
        const val KO_MIN = 2f
        const val KO_CALM = 3f
        const val WATCH_TIMEOUT = 20f
        const val PEEK_MIN = 6f
        const val PEEK_SPREAD = 6f
    }
}
