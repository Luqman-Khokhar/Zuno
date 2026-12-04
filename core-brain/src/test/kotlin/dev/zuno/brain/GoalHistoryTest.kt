package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals

class GoalHistoryTest {
    @Test fun daysBeforeTheChangeKeepTheOldGoal() {
        assertEquals(180, GoalHistory.goalFor(99, current = 600, previous = 180, changedDay = 100))
        assertEquals(600, GoalHistory.goalFor(100, current = 600, previous = 180, changedDay = 100))
    }

    @Test fun neverChanged() {
        assertEquals(180, GoalHistory.goalFor(99, current = 180, previous = 180, changedDay = 0))
    }
}
