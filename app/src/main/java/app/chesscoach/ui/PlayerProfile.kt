package app.chesscoach.ui

import app.chesscoach.core.coach.Elo
import app.chesscoach.core.course.CourseProgress

/**
 * Ce que l'app sait du joueur. Pour l'instant en mémoire ; la sauvegarde
 * sur le téléphone arrive avec les parties contre Stockfish.
 */
data class PlayerProfile(
    val elo: Int = Elo.INITIAL,
    val gamesPlayed: Int = 0,
    val progress: CourseProgress = CourseProgress(),
    val reviewsDue: Int = 0,
) {
    /** Le classement reste provisoire pendant les premières parties. */
    val isProvisional: Boolean get() = gamesPlayed < PROVISIONAL_GAMES

    companion object {
        const val PROVISIONAL_GAMES = 5
    }
}
