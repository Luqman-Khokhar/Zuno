package dev.zuno.brain

/** One app-in-foreground interval, epoch ms. */
data class Session(val start: Long, val end: Long)

object UsageMath {
    /**
     * today = union of all sessions. continuous = length of the latest run of sessions
     * whose gaps are <= gapMs; 0 if the phone has been idle longer than gapMs.
     */
    fun compute(sessions: List<Session>, now: Long, gapMs: Long): Usage.Available {
        val merged = union(sessions)
        val today = merged.sumOf { it.end - it.start }
        if (merged.isEmpty() || now - merged.last().end > gapMs) return Usage.Available(today, 0L)
        var cont = merged.last().let { it.end - it.start }
        var blockStart = merged.last().start
        for (i in merged.size - 2 downTo 0) {
            if (blockStart - merged[i].end > gapMs) break
            cont += merged[i].end - merged[i].start
            blockStart = merged[i].start
        }
        return Usage.Available(today, cont)
    }

    private fun union(sessions: List<Session>): List<Session> {
        val out = ArrayList<Session>()
        for (s in sessions.filter { it.end > it.start }.sortedBy { it.start }) {
            val last = out.lastOrNull()
            if (last != null && s.start <= last.end) out[out.lastIndex] = Session(last.start, maxOf(last.end, s.end))
            else out.add(s)
        }
        return out
    }
}
