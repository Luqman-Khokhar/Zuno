package dev.zuno.brain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoodForecastTest {
    private fun s(cont: Int = 0, today: Int = cont, ratio: Float = 0f, hour: Int = 12, battery: Int = 80) =
        Signals(batteryPct = battery, hour = hour, scrollRatio = ratio, usage = Usage.Available(today * 60_000L, cont * 60_000L))

    @Test fun freshPhoneShowsWhatIsLeft() {
        val f = MoodForecast.of(s(cont = 20), listOf(ScrollLoad("ig", 10, 30), ScrollLoad("yt", 0, 100), ScrollLoad("off", 5, 0)))
        assertEquals(HappyWhen.Now, f.happy)
        assertEquals(Mood.Exhausted, f.worse)
        assertEquals(40, f.worseInMin)
        assertEquals(ScrollLeft("ig", 20), f.worseInScroll)
        assertEquals(161, f.sadInMin)
        assertTrue(f.needle < 1f / 3f)
    }

    @Test fun longRunZombieIsCuredByABreak() {
        val f = MoodForecast.of(s(cont = 190, today = 190), c = BrainConfig(goalMin = 300))
        assertEquals(MoodCause.Nonstop, f.cause)
        assertEquals(HappyWhen.Rest, f.happy)
        assertEquals(Mood.Normal, f.afterRest)
        assertNull(f.worse)
        assertTrue(f.needle >= 2f / 3f)
    }

    @Test fun scrollZombieWaitsForTomorrow() {
        val f = MoodForecast.of(s(cont = 10, ratio = 24f))
        assertEquals(MoodCause.Scroll, f.cause)
        assertEquals(HappyWhen.TomorrowMorning, f.happy)
        assertNull(f.afterRest)
        assertEquals(1f, f.needle)
    }

    @Test fun restHelpsButGoalStillHolds() {
        val f = MoodForecast.of(s(cont = 70, today = 250))
        assertEquals(Mood.Sad, f.afterRest)
        assertEquals(HappyWhen.TomorrowMorning, f.happy)
        assertEquals(110, f.worseInMin)
    }

    @Test fun nightAndBattery() {
        assertEquals(HappyWhen.Morning, MoodForecast.of(s(hour = 2)).happy)
        assertEquals(HappyWhen.PlugIn, MoodForecast.of(s(battery = 3)).happy)
    }

    @Test fun lowBatteryDoesNotHideOtherBlockers() {
        assertEquals(HappyWhen.Morning, MoodForecast.of(s(cont = 70, hour = 2, battery = 3)).happy)
        assertEquals(HappyWhen.Rest, MoodForecast.of(s(cont = 70, battery = 3)).happy)
    }

    @Test fun noWarningThatOnlyComesDueAfterBedtime() {
        val late = MoodForecast.of(s(cont = 20, hour = 23), minute = 30)
        assertNull(late.worseInMin)
        assertNull(late.sadInMin)
        assertEquals(10, MoodForecast.of(s(cont = 50, hour = 23), minute = 30).worseInMin)
    }

    @Test fun exhaustedCountsDownToZombie() {
        val f = MoodForecast.of(s(ratio = 1.2f), listOf(ScrollLoad("ig", 36, 30)))
        assertEquals(Mood.Zombie, f.worse)
        assertEquals(ScrollLeft("ig", 24), f.worseInScroll)
    }
}
