package dev.zuno.appui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import dev.zuno.brain.Mood

/** Exhausted has no art yet (uses normal still); Sad uses the crying still, as in the design. */
@DrawableRes
fun moodArt(m: Mood): Int = when (m) {
    Mood.Normal, Mood.Exhausted -> R.drawable.zuno_normal
    Mood.LowBattery -> R.drawable.zuno_low_battery
    Mood.Sleepy -> R.drawable.zuno_sleepy
    Mood.Zombie -> R.drawable.zuno_zombie
    Mood.Sad -> R.drawable.zuno_crying
}

@StringRes
fun moodWhy(m: Mood): Int = when (m) {
    Mood.Normal -> R.string.why_normal
    Mood.LowBattery -> R.string.why_low_battery
    Mood.Sleepy -> R.string.why_sleepy
    Mood.Exhausted -> R.string.why_exhausted
    Mood.Zombie -> R.string.why_zombie
    Mood.Sad -> R.string.why_sad
}
