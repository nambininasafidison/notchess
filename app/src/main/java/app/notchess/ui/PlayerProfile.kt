package app.notchess.ui

import app.notchess.core.Move
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Rating
import app.notchess.core.course.BossMatch
import app.notchess.core.course.CourseProgress
import app.notchess.core.play.MistakeContext
import app.notchess.core.review.ReviewDrill
import app.notchess.core.review.ReviewSchedule
import app.notchess.core.review.ReviewStatus
import app.notchess.core.review.SpacedRepetition

/** What the app knows about the player; saved on the phone. */
data class PlayerProfile(
    /**
     * The game rating (Glicko-2): moved only by rated games (no help taken). Its streak
     * and momentum are the coach's own strategy, never displayed: they raise the next
     * opponent while the player climbs.
     */
    val rating: Rating = Rating(),
    /** Games finished against Stockfish. */
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
    /** Accuracy of recent games, the latest last. */
    val recentAccuracy: List<Double> = emptyList(),
    val progress: CourseProgress = CourseProgress(),
    /** Boss matches in progress, by stage id. */
    val bossMatches: Map<String, BossMatch> = emptyMap(),
    /** History chapters read to the end, by id (see [app.notchess.core.course.History]). */
    val historyDone: Set<String> = emptySet(),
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

    val elo: Int get() = rating.elo

    /** Rated games (no help taken): only these move the rating. */
    val ratedGames: Int get() = rating.ratedGames

    /** Consecutive rated wins (see [Rating.winStreak]). */
    val winStreak: Int get() = rating.winStreak

    /** The rating is not settled yet (see [Rating.isProvisional]). */
    val isProvisional: Boolean get() = rating.isProvisional

    val averageAccuracy: Double? get() = recentAccuracy.takeIf { it.isNotEmpty() }?.average()

    companion object {
        const val RECENT_GAMES = 10
    }
}

/**
 * A mistake to review: a game mistake, or a missed puzzle. The player has to find
 * [best] in [fen]; [schedule] says when the position comes back. A game mistake knows
 * its [context]: the moves that led to it, the best line, the punishment, its game.
 */
data class StoredReview(
    val fen: String,
    /** The move played instead; null when the player asked for a puzzle's solution without playing. */
    val played: Move?,
    val best: Move,
    val quality: MoveQuality,
    val createdAt: Long,
    val schedule: ReviewSchedule = SpacedRepetition.new(createdAt),
    val context: MistakeContext = MistakeContext.NONE,
) {
    /** A mistake from a game (not a puzzle or a lesson). */
    val fromGame: Boolean get() = context.gameId != null

    /** The same question, whatever the move counters. */
    val key: String get() = ReviewDrill.positionKey(fen)

    val isLearned: Boolean get() = schedule.isLearned

    fun status(now: Long): ReviewStatus = schedule.status(now)
}
