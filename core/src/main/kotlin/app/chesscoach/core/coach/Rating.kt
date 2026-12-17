package app.chesscoach.core.coach

import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** The player's Elo rating, updated after each game against the engine. */
object Elo {
    const val INITIAL = 800
    const val MIN = 100
    const val MAX = 3200

    /** Cap on the K-factor during a winning streak. */
    const val MAX_STREAK_K = 120

    /** Expected score (0 to 1) of [rating] against [opponent]. */
    fun expectedScore(rating: Int, opponent: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponent - rating) / 400.0))

    /**
     * K-factor: high at first to find the right level quickly, then steadier.
     * During a winning streak ([winStreak] before this game) it rises again:
     * a player much stronger than their rating catches up within a few games.
     */
    fun kFactor(gamesPlayed: Int, winStreak: Int = 0): Int {
        val base = when {
            gamesPlayed < 10 -> 80
            gamesPlayed < 30 -> 40
            else -> 24
        }
        return maxOf(base, min(MAX_STREAK_K, 40 * winStreak))
    }

    /** New rating after a game ([score] = 1, 0.5 or 0). */
    fun update(rating: Int, opponent: Int, score: Double, gamesPlayed: Int, winStreak: Int = 0): Int {
        val delta = kFactor(gamesPlayed, winStreak) * (score - expectedScore(rating, opponent))
        return (rating + delta).roundToInt().coerceIn(MIN, MAX)
    }
}

/**
 * The player's rating and what sets its speed: number of rated games
 * and consecutive rated wins.
 */
data class Rating(
    val elo: Int = Elo.INITIAL,
    val ratedGames: Int = 0,
    val winStreak: Int = 0,
) {
    /** The next game's opponent, raised during a streak. */
    val nextOpponent: Int get() = AdaptiveOpponent.targetElo(elo, winStreak)

    /** After a rated game against [opponent] ([score] = 1, 0.5 or 0). */
    fun after(opponent: Int, score: Double): Rating = Rating(
        elo = Elo.update(elo, opponent, score, ratedGames, winStreak),
        ratedGames = ratedGames + 1,
        winStreak = if (score == 1.0) winStreak + 1 else 0,
    )
}
