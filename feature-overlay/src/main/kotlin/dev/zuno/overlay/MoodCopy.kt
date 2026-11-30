package dev.zuno.overlay

import dev.zuno.brain.Mood

fun moodWordRes(m: Mood): Int = when (m) {
    Mood.Normal -> R.string.mood_word_normal
    Mood.LowBattery -> R.string.mood_word_low_battery
    Mood.Sleepy -> R.string.mood_word_sleepy
    Mood.Exhausted -> R.string.mood_word_exhausted
    Mood.Zombie -> R.string.mood_word_zombie
    Mood.Sad -> R.string.mood_word_sad
}
