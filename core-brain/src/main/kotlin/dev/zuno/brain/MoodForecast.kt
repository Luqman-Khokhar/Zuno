package dev.zuno.brain

/** What is behind the current mood. */
enum class MoodCause { None, Battery, Night, Scroll, Nonstop, Goal }

/** When he can be happy again. */
enum class HappyWhen { Now, PlugIn, Rest, Morning, TomorrowMorning }

/** One tracked app today: [count] against the user's own [limit], 0 = off. */
data class ScrollLoad(val pkg: String, val count: Int, val limit: Int)

/** [more] counts in [pkg] until the next worse mood. */
data class ScrollLeft(val pkg: String, val more: Int)

data class Forecast(
    /** Tiredness 0..1: below a third is fine, from a third exhausted, from two thirds zombie. */
    val needle: Float,
    val cause: MoodCause,
    val happy: HappyWhen,
    /** Mood a real break would give, when that differs from now. */
    val afterRest: Mood?,
    /** The next worse tiredness mood, or null when there is none to warn about. */
    val worse: Mood?,
    val worseInMin: Int?,
    val worseInScroll: ScrollLeft?,
    /** Minutes of screen time left before the daily goal makes him sad. */
    val sadInMin: Int?,
)

object MoodForecast {

    fun of(s: Signals, apps: List<ScrollLoad> = emptyList(), c: BrainConfig = BrainConfig(), minute: Int = 0): Forecast {
        val mood = MoodResolver.resolve(s, c)
        val u = s.usage as? Usage.Available
        val cont = ((u?.continuousMs ?: 0L) / 60_000L).toInt()
        val today = ((u?.todayMs ?: 0L) / 60_000L).toInt()
        val longRun = cont >= c.exhaustedAfterMin
        val night = MoodResolver.resolve(Signals(hour = s.hour), c) == Mood.Sleepy
        // A time warning that only comes due after bedtime would never happen.
        val toNight = (c.nightStartHour - s.hour + 24) % 24 * 60 - minute
        fun beforeNight(min: Int) = min.takeIf { it > 0 && (night || it <= (if (toNight > 0) toNight else toNight + 24 * 60)) }
        // Counts and screen time only reset at midnight, and he sleeps after that.
        val dayLocked = s.scrollRatio >= c.scrollExhaustedAt || today > c.goalMin

        val happy = when {
            mood == Mood.Normal -> HappyWhen.Now
            dayLocked -> HappyWhen.TomorrowMorning
            night -> HappyWhen.Morning
            longRun -> HappyWhen.Rest
            else -> HappyWhen.PlugIn
        }
        val cause = when (mood) {
            Mood.Normal -> MoodCause.None
            Mood.LowBattery -> MoodCause.Battery
            Mood.Sleepy -> MoodCause.Night
            Mood.Zombie -> if (s.scrollRatio >= c.scrollZombieAt) MoodCause.Scroll else MoodCause.Nonstop
            Mood.Exhausted -> if (longRun) MoodCause.Nonstop else MoodCause.Scroll
            Mood.Sad -> MoodCause.Goal
        }
        val afterRest = if (u != null && longRun) {
            MoodResolver.resolve(s.copy(usage = u.copy(continuousMs = 0L)), c).takeIf { it != mood }
        } else null

        val worse = when (mood) {
            Mood.Normal, Mood.Sad -> Mood.Exhausted
            Mood.Exhausted -> Mood.Zombie
            else -> null
        }
        val minAt = if (worse == Mood.Zombie) c.zombieAfterMin else c.exhaustedAfterMin
        val ratioAt = if (worse == Mood.Zombie) c.scrollZombieAt else c.scrollExhaustedAt
        val scrollLeft = if (worse == null) null else apps.filter { it.limit > 0 }
            .map { ScrollLeft(it.pkg, kotlin.math.ceil(ratioAt * it.limit).toInt() - it.count) }
            .filter { it.more > 0 }
            .minByOrNull { it.more }

        return Forecast(
            needle = maxOf(
                zone(cont.toFloat(), c.exhaustedAfterMin.toFloat(), c.zombieAfterMin.toFloat()),
                zone(s.scrollRatio, c.scrollExhaustedAt, c.scrollZombieAt),
            ),
            cause = cause,
            happy = happy,
            afterRest = afterRest,
            worse = worse,
            worseInMin = if (worse != null && u != null) beforeNight(minAt - cont) else null,
            worseInScroll = scrollLeft,
            sadInMin = if (mood == Mood.Normal && u != null) beforeNight(c.goalMin - today + 1) else null,
        )
    }

    private fun zone(v: Float, tired: Float, zombie: Float): Float {
        val third = 1f / 3f
        return when {
            v < tired -> v / tired * third
            v < zombie -> third + (v - tired) / (zombie - tired) * third
            else -> 2 * third + ((v - zombie) / (zombie - tired)).coerceAtMost(1f) * third
        }.coerceIn(0f, 1f)
    }
}
