package dev.zuno.brain

/** One usage event. [type] uses Android's UsageEvents.Event numbers. */
data class AppEvent(val pkg: String, val type: Int, val time: Long)

/**
 * Turns usage events into foreground sessions inside a window. Feed events from before the window too,
 * so an app opened earlier and still in front is counted from the window's start.
 */
class SessionBuilder(
    private val from: Long,
    private val to: Long,
    private val ignored: Set<String> = emptySet(),
    private val onSession: (String, Session) -> Unit,
) {
    private val open = HashMap<String, Long>()

    fun add(e: AppEvent) {
        when (e.type) {
            RESUMED -> if (e.pkg !in ignored) open[e.pkg] = e.time
            PAUSED -> open.remove(e.pkg)?.let { emit(e.pkg, it, e.time) }
            SCREEN_OFF, SHUTDOWN -> closeAll(e.time)
            // A phone that died never reported the pause: what was open then cannot be trusted.
            STARTUP -> open.clear()
        }
    }

    /** Sessions still open end at the window's end. */
    fun finish() = closeAll(to)

    private fun closeAll(at: Long) {
        open.forEach { (pkg, start) -> emit(pkg, start, at) }
        open.clear()
    }

    private fun emit(pkg: String, start: Long, end: Long) {
        val s = maxOf(start, from)
        val e = minOf(end, to)
        if (e > s) onSession(pkg, Session(s, e))
    }

    companion object {
        // ACTIVITY_RESUMED/PAUSED are API 29 (same ints as MOVE_TO_FOREGROUND/BACKGROUND), the rest API 28/29.
        const val RESUMED = 1
        const val PAUSED = 2
        const val SCREEN_OFF = 16
        const val SHUTDOWN = 26
        const val STARTUP = 27
    }
}
