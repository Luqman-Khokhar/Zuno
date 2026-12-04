package dev.zuno.signals

import android.content.Context

/** The user's yes to scroll counting, given inside the app. Switching the service on in Android alone is not one. */
object ScrollConsentStore {
    // Same file and key the app's settings have always used, so an earlier yes still counts.
    private const val FILE = "zuno"
    private const val KEY = "scroll_consent"

    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun given(ctx: Context): Boolean = p(ctx).getBoolean(KEY, false)

    fun give(ctx: Context) {
        p(ctx).edit().putBoolean(KEY, true).apply()
    }
}
