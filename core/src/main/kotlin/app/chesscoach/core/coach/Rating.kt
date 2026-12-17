package app.chesscoach.core.coach

import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Classement Elo du joueur, mis à jour après chaque partie contre le moteur. */
object Elo {
    const val INITIAL = 800
    const val MIN = 100
    const val MAX = 3200

    /** Plafond du coefficient K pendant une série de victoires. */
    const val MAX_STREAK_K = 120

    /** Score attendu (0 à 1) de [rating] contre [opponent]. */
    fun expectedScore(rating: Int, opponent: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponent - rating) / 400.0))

    /**
     * Coefficient K : fort au début pour trouver vite le bon niveau, puis plus stable.
     * Pendant une série de victoires ([winStreak] avant cette partie), il remonte :
     * un joueur bien plus fort que son classement le rattrape en quelques parties.
     */
    fun kFactor(gamesPlayed: Int, winStreak: Int = 0): Int {
        val base = when {
            gamesPlayed < 10 -> 80
            gamesPlayed < 30 -> 40
            else -> 24
        }
        return maxOf(base, min(MAX_STREAK_K, 40 * winStreak))
    }

    /** Nouveau classement après une partie ([score] = 1, 0,5 ou 0). */
    fun update(rating: Int, opponent: Int, score: Double, gamesPlayed: Int, winStreak: Int = 0): Int {
        val delta = kFactor(gamesPlayed, winStreak) * (score - expectedScore(rating, opponent))
        return (rating + delta).roundToInt().coerceIn(MIN, MAX)
    }
}

/**
 * Le classement du joueur et ce qui règle sa vitesse : nombre de parties classées
 * et victoires classées d'affilée.
 */
data class Rating(
    val elo: Int = Elo.INITIAL,
    val ratedGames: Int = 0,
    val winStreak: Int = 0,
) {
    /** L'adversaire de la prochaine partie, relevé pendant une série. */
    val nextOpponent: Int get() = AdaptiveOpponent.targetElo(elo, winStreak)

    /** Après une partie classée contre [opponent] ([score] = 1, 0,5 ou 0). */
    fun after(opponent: Int, score: Double): Rating = Rating(
        elo = Elo.update(elo, opponent, score, ratedGames, winStreak),
        ratedGames = ratedGames + 1,
        winStreak = if (score == 1.0) winStreak + 1 else 0,
    )
}
