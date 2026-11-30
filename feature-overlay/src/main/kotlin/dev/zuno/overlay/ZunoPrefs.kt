package dev.zuno.overlay

import android.content.Context

/** Tiny settings store shared by app and service. Moves to DataStore in :data at M4. */
object ZunoPrefs {
    private const val FILE = "zuno"
    private const val GOAL_MIN = "goal_min"

    fun goalMin(ctx: Context): Int = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(GOAL_MIN, 180)

    fun setGoalMin(ctx: Context, minutes: Int) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(GOAL_MIN, minutes).apply()
    }
}
