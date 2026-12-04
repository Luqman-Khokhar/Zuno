package dev.zuno.brain

import java.text.Normalizer

/**
 * Tells religious apps apart by name and package id, so they are never thrown around in the game.
 * Errs on the side of leaving an app out. The word lists live in a data file.
 */
class ReligiousApps(contains: List<String>, words: List<String>, packages: List<String>) {
    private val contains = contains.map(::plain).filter { it.isNotBlank() }
    private val words = words.map(::plain).filter { it.isNotBlank() }.toSet()
    private val packages = packages.map(::plain).filter { it.isNotBlank() }

    fun matches(label: String, packageName: String): Boolean {
        val name = plain(label)
        val id = plain(packageName)
        return contains.any { it in name } || name.split(BREAK).any { it in words } || packages.any { it in id }
    }

    private companion object {
        /** Accents and Arabic or Hindi vowel marks, and the apostrophe inside words like Qur'an. */
        val MARKS = Regex("[\\p{Mn}'’`]")
        val BREAK = Regex("[^\\p{L}\\p{M}\\p{N}]+")

        fun plain(s: String) = MARKS.replace(Normalizer.normalize(s, Normalizer.Form.NFKD), "").lowercase()
    }
}
