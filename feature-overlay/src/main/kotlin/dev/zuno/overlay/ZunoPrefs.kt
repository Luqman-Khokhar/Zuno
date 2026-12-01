package dev.zuno.overlay

import android.content.Context

/** Tiny settings store shared by app and service. Moves to DataStore in :data when streaks land (M5). */
object ZunoPrefs {
    private const val FILE = "zuno"
    private const val GOAL_MIN = "goal_min"
    private const val NAME = "pet_name"
    private const val ONBOARDED = "onboarded"
    private const val FIRST_RUN = "first_run_ms"
    private const val CLOSET = "closet_pick"
    private const val OEM_SEEN = "oem_guide_seen"
    private const val SCROLL_CONSENT = "scroll_consent"
    const val DEFAULT_NAME = "Buddy"

    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun goalMin(ctx: Context): Int = p(ctx).getInt(GOAL_MIN, 180)

    fun setGoalMin(ctx: Context, minutes: Int) {
        p(ctx).edit().putInt(GOAL_MIN, minutes).apply()
    }

    fun name(ctx: Context): String = p(ctx).getString(NAME, null)?.takeIf { it.isNotBlank() } ?: DEFAULT_NAME

    fun setName(ctx: Context, name: String) {
        p(ctx).edit().putString(NAME, name.trim().take(14).ifEmpty { DEFAULT_NAME }).apply()
    }

    fun onboarded(ctx: Context): Boolean = p(ctx).getBoolean(ONBOARDED, false)

    fun setOnboarded(ctx: Context) {
        p(ctx).edit().putBoolean(ONBOARDED, true).apply()
        if (firstRunMs(ctx) == 0L) p(ctx).edit().putLong(FIRST_RUN, System.currentTimeMillis()).apply()
    }

    fun firstRunMs(ctx: Context): Long = p(ctx).getLong(FIRST_RUN, 0L)

    fun closetPick(ctx: Context): String = p(ctx).getString(CLOSET, "none") ?: "none"

    fun setClosetPick(ctx: Context, id: String) {
        p(ctx).edit().putString(CLOSET, id).apply()
    }

    /** User read the scroll-tracking explanation and chose to turn it on. Android still needs the switch in accessibility settings. */
    fun scrollConsent(ctx: Context): Boolean = p(ctx).getBoolean(SCROLL_CONSENT, false)

    fun setScrollConsent(ctx: Context) {
        p(ctx).edit().putBoolean(SCROLL_CONSENT, true).apply()
    }

    fun oemGuideSeen(ctx: Context): Boolean = p(ctx).getBoolean(OEM_SEEN, false)

    fun setOemGuideSeen(ctx: Context) {
        p(ctx).edit().putBoolean(OEM_SEEN, true).apply()
    }
}
