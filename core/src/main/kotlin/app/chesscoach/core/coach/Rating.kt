package app.chesscoach.core.coach

import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** The player's Elo rating, updated after each game against the engine. */
object Elo {
    const val INITIAL = 800
    const val MIN = 100
    const val MAX = 3200

    /** Cap on the K-factor, however fast the player is climbing. */
    const val MAX_K = 200

    /** How much the recent overperformance ([Rating.momentum]) raises the K-factor. */
    const val MOMENTUM_K = 500

    /** Expected score (0 to 1) of [rating] against [opponent]. */
    fun expectedScore(rating: Int, opponent: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponent - rating) / 400.0))

    /**
     * K-factor: high at first to find the right level quickly, then steadier. It rises
     * again when the player keeps beating expectations, either as a winning streak
     * ([winStreak] before this game) or as a steady overperformance ([momentum]): a
     * player who improves fast is followed at their own pace, never held back.
     */
    fun kFactor(gamesPlayed: Int, winStreak: Int = 0, momentum: Double = 0.0): Int {
        val base = when {
            gamesPlayed < 10 -> 80
            gamesPlayed < 30 -> 40
            else -> 24
        }
        val streak = min(MAX_K, 40 * winStreak.coerceAtLeast(0))
        val pace = min(MAX_K, (base + MOMENTUM_K * momentum.coerceAtLeast(0.0)).roundToInt())
        return maxOf(base, streak, pace)
    }

    /** New rating after a game ([score] = 1, 0.5 or 0). */
    fun update(rating: Int, opponent: Int, score: Double, gamesPlayed: Int, winStreak: Int = 0, momentum: Double = 0.0): Int {
        val delta = kFactor(gamesPlayed, winStreak, momentum) * (score - expectedScore(rating, opponent))
        return (rating + delta).roundToInt().coerceIn(MIN, MAX)
    }
}

/**
 * The player's rating and what sets its speed: number of rated games, consecutive
 * rated wins, and momentum. None of it is shown: it is the coach's own strategy.
 */
data class Rating(
    val elo: Int = Elo.INITIAL,
    val ratedGames: Int = 0,
    val winStreak: Int = 0,
    /**
     * Recent results minus expected results, smoothed (about the last five games).
     * Positive when the player is stronger than their rating.
     */
    val momentum: Double = 0.0,
) {
    /** The next opponent (or puzzle), raised during a streak or a fast climb. */
    val nextOpponent: Int get() = AdaptiveOpponent.targetElo(elo, winStreak, momentum)

    /** After a rated game against [opponent] ([score] = 1, 0.5 or 0). */
    fun after(opponent: Int, score: Double): Rating = Rating(
        elo = Elo.update(elo, opponent, score, ratedGames, winStreak, momentum),
        ratedGames = ratedGames + 1,
        winStreak = if (score == 1.0) winStreak + 1 else 0,
        momentum = (1 - MOMENTUM_WEIGHT) * momentum + MOMENTUM_WEIGHT * (score - Elo.expectedScore(elo, opponent)),
    )

    companion object {
        /** Weight of the latest game in [momentum]. */
        const val MOMENTUM_WEIGHT = 0.2
    }
}
