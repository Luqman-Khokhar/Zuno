package dev.zuno.brain

/** Which goal a day is judged by: days before the last change keep the goal they were lived under. */
object GoalHistory {
    fun goalFor(epochDay: Long, current: Int, previous: Int, changedDay: Long): Int =
        if (epochDay < changedDay) previous else current
}
