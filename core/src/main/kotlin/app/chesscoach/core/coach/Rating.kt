package app.chesscoach.core.coach

import kotlin.math.pow
import kotlin.math.roundToInt

/** Classement Elo du joueur, mis à jour après chaque partie contre le moteur. */
object Elo {
    const val INITIAL = 800
    const val MIN = 100
    const val MAX = 3200

    /** Score attendu (0 à 1) de [rating] contre [opponent]. */
    fun expectedScore(rating: Int, opponent: Int): Double =
        1.0 / (1.0 + 10.0.pow((opponent - rating) / 400.0))

    /** Coefficient K : plus fort au début pour trouver vite le bon niveau. */
    fun kFactor(gamesPlayed: Int): Int = if (gamesPlayed < 30) 40 else 24

    /** Nouveau classement après une partie ([score] = 1, 0,5 ou 0). */
    fun update(rating: Int, opponent: Int, score: Double, gamesPlayed: Int): Int {
        val delta = kFactor(gamesPlayed) * (score - expectedScore(rating, opponent))
        return (rating + delta).roundToInt().coerceIn(MIN, MAX)
    }
}
