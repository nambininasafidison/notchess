package app.chesscoach.ui

import app.chesscoach.core.Move
import app.chesscoach.core.coach.Elo
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.coach.Rating
import app.chesscoach.core.course.CourseProgress

/** What the app knows about the player; saved on the phone. */
data class PlayerProfile(
    val elo: Int = Elo.INITIAL,
    /** Games finished against Stockfish. */
    val gamesPlayed: Int = 0,
    /** Rated games (no help taken): only these move the Elo. */
    val ratedGames: Int = 0,
    /**
     * Consecutive rated wins. Internal coach strategy, never displayed:
     * each one raises the next opponent and speeds up the Elo climb.
     */
    val winStreak: Int = 0,
    /** Recent overperformance (see [Rating.momentum]); internal too. */
    val momentum: Double = 0.0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    /** Accuracy of recent games, the latest last. */
    val recentAccuracy: List<Double> = emptyList(),
    val progress: CourseProgress = CourseProgress(),
    val reviews: List<StoredReview> = emptyList(),
) {
    val reviewsDue: Int get() = reviews.size

    val rating: Rating get() = Rating(elo, ratedGames, winStreak, momentum)

    /** The rating stays provisional during the first rated games. */
    val isProvisional: Boolean get() = ratedGames < PROVISIONAL_GAMES

    val averageAccuracy: Double? get() = recentAccuracy.takeIf { it.isNotEmpty() }?.average()

    companion object {
        const val PROVISIONAL_GAMES = 5
        const val RECENT_GAMES = 10
    }
}

/** A game mistake to review. */
data class StoredReview(
    val fen: String,
    val played: Move,
    val best: Move,
    val quality: MoveQuality,
    val createdAt: Long,
)
