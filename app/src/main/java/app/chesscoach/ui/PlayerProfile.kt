package app.chesscoach.ui

import app.chesscoach.core.Move
import app.chesscoach.core.coach.Elo
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.coach.Rating
import app.chesscoach.core.course.CourseProgress

/** Ce que l'app sait du joueur ; sauvegardé sur le téléphone. */
data class PlayerProfile(
    val elo: Int = Elo.INITIAL,
    /** Parties terminées contre Stockfish. */
    val gamesPlayed: Int = 0,
    /** Parties classées (sans aide) : elles seules font bouger l'Elo. */
    val ratedGames: Int = 0,
    /**
     * Victoires classées d'affilée. Stratégie interne du coach, jamais affichée :
     * chacune relève l'adversaire suivant et accélère la montée de l'Elo.
     */
    val winStreak: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    /** Précision des dernières parties, la plus récente à la fin. */
    val recentAccuracy: List<Double> = emptyList(),
    val progress: CourseProgress = CourseProgress(),
    val reviews: List<StoredReview> = emptyList(),
) {
    val reviewsDue: Int get() = reviews.size

    val rating: Rating get() = Rating(elo, ratedGames, winStreak)

    /** Le classement reste provisoire pendant les premières parties classées. */
    val isProvisional: Boolean get() = ratedGames < PROVISIONAL_GAMES

    val averageAccuracy: Double? get() = recentAccuracy.takeIf { it.isNotEmpty() }?.average()

    companion object {
        const val PROVISIONAL_GAMES = 5
        const val RECENT_GAMES = 10
    }
}

/** Une erreur de partie à réviser. */
data class StoredReview(
    val fen: String,
    val played: Move,
    val best: Move,
    val quality: MoveQuality,
    val createdAt: Long,
)
