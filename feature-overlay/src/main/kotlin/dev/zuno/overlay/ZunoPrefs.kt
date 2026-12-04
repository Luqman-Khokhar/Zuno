package dev.zuno.overlay

import android.content.Context
import android.content.SharedPreferences
import dev.zuno.signals.ScrollConsentStore
import java.time.LocalDate
import dev.zuno.brain.BrainConfig
import dev.zuno.brain.Fx
import dev.zuno.brain.GoalHistory
import dev.zuno.brain.FxSlot
import dev.zuno.brain.StarShop
import dev.zuno.brain.PadSpot
import dev.zuno.brain.Pads
import dev.zuno.brain.StarWallet

/** Tiny settings store shared by app and service. Moves to DataStore in :data when streaks land (M5). */
object ZunoPrefs {
    private const val FILE = "zuno"
    private const val GOAL_MIN = "goal_min"
    private const val NAME = "pet_name"
    private const val ONBOARDED = "onboarded"
    private const val FIRST_RUN = "first_run_ms"
    private const val CLOSET = "closet_pick"
    private const val OEM_SEEN = "oem_guide_seen"
    private const val BLOCK_MODE = "block_mode"
    private const val SLINGSHOT = "slingshot"
    private const val PADS = "pads"
    private const val FX_OWNED = "fx_owned"
    private const val ARENA_LEVEL = "arena_level"
    private const val FX_ON = "fx_on_"
    private const val STARS = "stars"
    private const val STAR_BEST = "star_best"
    private const val STAR_DAY = "star_day"
    private const val STAR_PAID = "star_paid_today"
    private const val PET_OUT = "pet_out"
    private const val GOAL_BEFORE = "goal_before"
    private const val GOAL_CHANGED = "goal_changed_day"
    private const val LOW_BATTERY = "low_battery_pct"
    private const val HIDDEN_UNTIL = "hidden_until"
    const val DEFAULT_NAME = "Buddy"

    private fun p(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun goalMin(ctx: Context): Int = p(ctx).getInt(GOAL_MIN, 180)

    fun setGoalMin(ctx: Context, minutes: Int) {
        val today = LocalDate.now().toEpochDay()
        val e = p(ctx).edit()
        // Only the first change of a day moves the old goal along; later ones that day just replace the new one.
        if (p(ctx).getLong(GOAL_CHANGED, 0L) != today) e.putInt(GOAL_BEFORE, goalMin(ctx)).putLong(GOAL_CHANGED, today)
        e.putInt(GOAL_MIN, minutes).apply()
    }

    /** The goal that [epochDay] was lived under. */
    fun goalFor(ctx: Context, epochDay: Long): Int =
        GoalHistory.goalFor(epochDay, goalMin(ctx), p(ctx).getInt(GOAL_BEFORE, goalMin(ctx)), p(ctx).getLong(GOAL_CHANGED, 0L))

    fun lowBatteryPct(ctx: Context): Int = p(ctx).getInt(LOW_BATTERY, BrainConfig().lowBatteryPct)

    fun setLowBatteryPct(ctx: Context, pct: Int) {
        p(ctx).edit().putInt(LOW_BATTERY, pct.coerceIn(5, 50)).apply()
    }

    /** The mood rules with the user's own settings. */
    fun brainConfig(ctx: Context) = BrainConfig(goalMin = goalMin(ctx), lowBatteryPct = lowBatteryPct(ctx))

    /** Calls [action] when a setting the pet shows changes, until the returned function is run. */
    fun watchPet(ctx: Context, action: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == NAME || key == GOAL_MIN || key == LOW_BATTERY) action() }
        p(ctx).registerOnSharedPreferenceChangeListener(listener)
        return { p(ctx).unregisterOnSharedPreferenceChangeListener(listener) }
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
    fun scrollConsent(ctx: Context): Boolean = ScrollConsentStore.given(ctx)

    fun setScrollConsent(ctx: Context) = ScrollConsentStore.give(ctx)

    /** false = Zuno Free (full size, flies anywhere), true = Zuno Block (small, home screen icons are solid). */
    fun blockMode(ctx: Context): Boolean = p(ctx).getBoolean(BLOCK_MODE, false)

    fun setBlockMode(ctx: Context, on: Boolean) {
        p(ctx).edit().putBoolean(BLOCK_MODE, on).apply()
    }

    /** false = flick to throw, true = pull back and release. */
    fun slingshot(ctx: Context): Boolean = p(ctx).getBoolean(SLINGSHOT, false)

    fun setSlingshot(ctx: Context, on: Boolean) {
        p(ctx).edit().putBoolean(SLINGSHOT, on).apply()
    }

    fun pads(ctx: Context): List<PadSpot> = Pads.decode(p(ctx).getString(PADS, "") ?: "")

    fun setPads(ctx: Context, spots: List<PadSpot>) {
        p(ctx).edit().putString(PADS, Pads.encode(spots)).apply()
    }

    fun ownedFx(ctx: Context): Set<Fx> {
        val names = p(ctx).getStringSet(FX_OWNED, emptySet()).orEmpty()
        return Fx.values().filter { it.name in names }.toSet()
    }

    /** The look in use for [slot], or null for none. */
    fun equipped(ctx: Context, slot: FxSlot): Fx? {
        val name = p(ctx).getString(FX_ON + slot.name, null) ?: return null
        return Fx.values().firstOrNull { it.name == name && it.slot == slot }
    }

    fun equip(ctx: Context, slot: FxSlot, item: Fx?) {
        p(ctx).edit().putString(FX_ON + slot.name, item?.name).apply()
    }

    /** Spends the stars and puts [item] straight into use. False if it cannot be bought. */
    fun buyFx(ctx: Context, item: Fx): Boolean {
        val (wallet, owned) = StarShop.buy(starWallet(ctx), ownedFx(ctx), item) ?: return false
        setStarWallet(ctx, wallet)
        p(ctx).edit().putStringSet(FX_OWNED, owned.map { it.name }.toSet()).apply()
        equip(ctx, item.slot, item)
        return true
    }

    /** The game mode level to play next; passed levels are kept across days. */
    fun arenaLevel(ctx: Context) = p(ctx).getInt(ARENA_LEVEL, 1).coerceAtLeast(1)

    fun setArenaLevel(ctx: Context, level: Int) {
        p(ctx).edit().putInt(ARENA_LEVEL, level).apply()
    }

    fun starWallet(ctx: Context): StarWallet = p(ctx).let {
        StarWallet(it.getInt(STARS, 0), it.getInt(STAR_BEST, 0), it.getLong(STAR_DAY, 0L), it.getInt(STAR_PAID, 0))
    }

    fun setStarWallet(ctx: Context, w: StarWallet) {
        p(ctx).edit().putInt(STARS, w.stars).putInt(STAR_BEST, w.best).putLong(STAR_DAY, w.day).putInt(STAR_PAID, w.paidToday).apply()
    }

    /** Calls [action] when the play mode or throw style changes, until the returned function is run. */
    fun watchPlay(ctx: Context, action: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == BLOCK_MODE || key == SLINGSHOT) action() }
        p(ctx).registerOnSharedPreferenceChangeListener(listener)
        return { p(ctx).unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** The user wants him on screen: kept so he returns after a reboot, an update or a kill. */
    fun petWanted(ctx: Context): Boolean = p(ctx).getBoolean(PET_OUT, false)

    fun setPetWanted(ctx: Context, on: Boolean) {
        p(ctx).edit().putBoolean(PET_OUT, on).apply()
    }

    /** Wall time until which the user sent him away; 0 = not away. */
    fun hiddenUntil(ctx: Context): Long = p(ctx).getLong(HIDDEN_UNTIL, 0L)

    fun setHiddenUntil(ctx: Context, at: Long) {
        p(ctx).edit().putLong(HIDDEN_UNTIL, at).apply()
    }

    fun oemGuideSeen(ctx: Context): Boolean = p(ctx).getBoolean(OEM_SEEN, false)

    fun setOemGuideSeen(ctx: Context) {
        p(ctx).edit().putBoolean(OEM_SEEN, true).apply()
    }
}
