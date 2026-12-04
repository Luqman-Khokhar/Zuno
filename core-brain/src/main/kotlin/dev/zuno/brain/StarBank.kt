package dev.zuno.brain

/** Stars saved up, best round, and how many rounds have paid on [day] (days since 1970-01-01). */
data class StarWallet(val stars: Int = 0, val best: Int = 0, val day: Long = 0L, val paidToday: Int = 0)

/** What a finished round was worth. [earned] is 0 for a practice round or an empty one. */
data class RoundResult(
    val score: Int,
    val earned: Int,
    val doubled: Boolean,
    val best: Int,
    val newBest: Boolean,
    val paidLeft: Int,
    val stars: Int,
)

object StarBank {
    /** Only this many rounds a day pay, so a screen-time pet does not reward endless play. */
    const val PAID_ROUNDS = 5

    /** Settle a finished round. Staying under the screen goal yesterday doubles what it pays. */
    fun settle(wallet: StarWallet, score: Int, today: Long, underGoalYesterday: Boolean): Pair<StarWallet, RoundResult> {
        val used = if (wallet.day == today) wallet.paidToday else 0
        val pays = score > 0 && used < PAID_ROUNDS
        val earned = if (!pays) 0 else if (underGoalYesterday) score * 2 else score
        val next = StarWallet(wallet.stars + earned, maxOf(wallet.best, score), today, if (pays) used + 1 else used)
        val result = RoundResult(
            score, earned, doubled = pays && underGoalYesterday,
            best = next.best, newBest = score > wallet.best,
            paidLeft = PAID_ROUNDS - next.paidToday, stars = next.stars,
        )
        return next to result
    }
}
