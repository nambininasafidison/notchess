package app.notchess.ui

import app.notchess.core.Move
import app.notchess.core.coach.Elo
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Rating
import app.notchess.core.course.CourseProgress
import app.notchess.core.review.ReviewDrill
import app.notchess.core.review.ReviewSchedule
import app.notchess.core.review.ReviewStatus
import app.notchess.core.review.SpacedRepetition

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
    /**
     * The player's recent review answers (true = right), the latest last. Internal:
     * it sets the pace of the reviews (see [SpacedRepetition.pace]), never displayed.
     */
    val reviewAnswers: List<Boolean> = emptyList(),
) {
    /** Reviews due now (by the phone's clock). */
    val reviewsDue: Int get() = reviewsDueAt(System.currentTimeMillis())

    fun reviewsDueAt(now: Long): Int = reviews.count { it.schedule.isDue(now) }

    /** The due reviews in drill order: the longest overdue first. */
    fun dueReviews(now: Long): List<StoredReview> =
        ReviewDrill.order(reviews.filter { it.schedule.isDue(now) }, { it.schedule }, { it.createdAt })

    val rating: Rating get() = Rating(elo, ratedGames, winStreak, momentum)

    /** The rating stays provisional during the first rated games. */
    val isProvisional: Boolean get() = ratedGames < PROVISIONAL_GAMES

    val averageAccuracy: Double? get() = recentAccuracy.takeIf { it.isNotEmpty() }?.average()

    companion object {
        const val PROVISIONAL_GAMES = 5
        const val RECENT_GAMES = 10
    }
}

/**
 * A mistake to review: a game mistake, or a missed puzzle. The player has to find
 * [best] in [fen]; [schedule] says when the position comes back.
 */
data class StoredReview(
    val fen: String,
    /** The move played instead; null when the player asked for a puzzle's solution without playing. */
    val played: Move?,
    val best: Move,
    val quality: MoveQuality,
    val createdAt: Long,
    val schedule: ReviewSchedule = SpacedRepetition.new(createdAt),
) {
    /** The same question, whatever the move counters. */
    val key: String get() = ReviewDrill.positionKey(fen)

    val isLearned: Boolean get() = schedule.isLearned

    fun status(now: Long): ReviewStatus = schedule.status(now)
}
