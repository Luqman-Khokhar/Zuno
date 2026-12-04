package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReligiousAppsTest {

    private val filter = ReligiousApps(listOf("quran", "bible", "القرآن", "mandir"), listOf("dua", "gita"), listOf("islam", "gurbani"))

    @Test fun findsThemByName() {
        for (name in listOf("Al Quran", "Qur'an Majeed", "QURAN360", "Holy Bible", "القُرْآن الكريم", "Daily Dua", "Bhagavad Gita", "Ram Mandir")) {
            assertTrue(filter.matches(name, "com.example.app"), name)
        }
    }

    @Test fun findsThemByPackage() {
        assertTrue(filter.matches("360", "com.guidedways.Islam360"))
        assertTrue(filter.matches("Nitnem", "org.example.gurbani"))
    }

    @Test fun shortWordsOnlyCountAlone() {
        for (name in listOf("Digital Wellbeing", "Dual Space", "WhatsApp", "Calculator")) {
            assertFalse(filter.matches(name, "com.example.app"), name)
        }
    }
}
