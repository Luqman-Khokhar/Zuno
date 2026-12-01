package dev.zuno.brain

enum class ScrollSurface { Feed, Reels }

/** Up = finger swipes up (content moves up, next item). Down = finger swipes down. */
enum class ScrollDir { Up, Down }

data class ScrollOutcome(val dir: ScrollDir?, val newSwipe: Boolean, val reelAdvance: Boolean) {
    companion object { val None = ScrollOutcome(null, false, false) }
}

/** Which apps are tracked and which of their screens is the short-video pager. Ids can change with app updates. */
object ScrollSurfaces {
    val trackedPackages: Set<String> = setOf(
        "com.instagram.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.snapchat.android",
        "com.twitter.android",
        "com.reddit.frontpage",
    )

    private const val INSTAGRAM = "com.instagram.android"
    private const val IG_REELS_PAGER = ":id/clips_viewer_view_pager"

    fun classify(pkg: String, viewId: String?): ScrollSurface? {
        if (pkg !in trackedPackages) return null
        if (pkg == INSTAGRAM && viewId != null && viewId.endsWith(IG_REELS_PAGER)) return ScrollSurface.Reels
        return ScrollSurface.Feed
    }
}

/**
 * Turns the raw scroll events an accessibility service receives (about 10 per swipe, easing out)
 * into one swipe and, on a pager, one reel per forward page change. Pure Kotlin, no Android types.
 */
class ScrollCounter(
    private val gapMs: Long = 350,
    /** A same-direction event this much bigger than the previous one is a new swipe, not the tail of the last. */
    private val restartDy: Int = 300,
) {
    private class State {
        var t = Long.MIN_VALUE
        var dy = 0
        var dir: ScrollDir? = null
        var index = -1
    }

    private val state = HashMap<String, State>()

    fun onScroll(pkg: String, surface: ScrollSurface, dy: Int, index: Int, nowMs: Long): ScrollOutcome {
        val s = state.getOrPut(pkg) { State() }
        var advance = false
        if (surface == ScrollSurface.Reels && index >= 0) {
            if (s.index >= 0 && index > s.index) advance = true
            s.index = index
        } else if (surface != ScrollSurface.Reels) {
            s.index = -1
        }
        if (dy == 0) return ScrollOutcome(null, false, advance)
        val dir = if (dy > 0) ScrollDir.Up else ScrollDir.Down
        val newSwipe = s.dir != dir ||
            nowMs - s.t > gapMs ||
            kotlin.math.abs(dy) > kotlin.math.abs(s.dy) + restartDy
        s.t = nowMs
        s.dy = dy
        s.dir = dir
        return ScrollOutcome(dir, newSwipe, advance)
    }

    fun reset() = state.clear()
}
