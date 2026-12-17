package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.coach.Elo
import app.notchess.core.coach.MoveQuality
import app.notchess.core.course.CourseProgress
import app.notchess.core.course.Stage
import app.notchess.core.play.GameSummary
import app.notchess.core.play.ReviewItem
import app.notchess.core.play.SessionSnapshot
import app.notchess.core.review.ReviewResult
import app.notchess.core.review.ReviewSchedule
import app.notchess.core.review.SpacedRepetition
import app.notchess.ui.PlayerProfile
import app.notchess.ui.StoredReview
import java.util.Locale

/** Effect of a game on the rating. */
data class EloChange(val before: Int, val after: Int, val rated: Boolean) {
    val delta: Int get() = after - before
}

/**
 * The player's profile and game in progress, read from and written to a [KeyValueStore].
 * Screens observe [profile] and [savedGame] (Compose state).
 */
class ProfileRepository(
    private val store: KeyValueStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    var profile by mutableStateOf(load())
        private set

    /** Game against Stockfish in progress, to resume; null if there is none. */
    var savedGame by mutableStateOf(SessionSnapshot.decode(store.get(KEY_GAME)))
        private set

    /** Coach enabled for new games. */
    var coachEnabled: Boolean
        get() = store.get(KEY_COACH) != "0"
        set(value) = store.put(KEY_COACH, if (value) "1" else "0")

    /** The player's color for the next game: it alternates, starting with White. */
    fun nextSide(): Side = if (store.get(KEY_LAST_SIDE) == "w") Side.BLACK else Side.WHITE

    fun saveGame(snapshot: SessionSnapshot?) {
        if (snapshot != null && savedGame == null) {
            store.put(KEY_LAST_SIDE, if (snapshot.config.playerSide == Side.WHITE) "w" else "b")
        }
        savedGame = snapshot
        store.put(KEY_GAME, snapshot?.encode())
    }

    /** Current time, by the repository's clock (the one that schedules the reviews). */
    fun now(): Long = clock()

    /** A game mistake becomes a review. */
    fun addReview(item: ReviewItem) = addReview(item.fen, item.played, item.best, item.quality)

    /**
     * A position to review: due at once. The same position again (the same mistake made
     * again, even if it was learned) goes back to the first box.
     */
    fun addReview(fen: String, played: Move?, best: Move, quality: MoveQuality) {
        val now = clock()
        val fresh = StoredReview(fen, played, best, quality, now)
        val existing = profile.reviews.firstOrNull { it.key == fresh.key }
        val review = if (existing != null && existing.schedule.answers > 0) {
            fresh.copy(schedule = SpacedRepetition.relapse(existing.schedule, now))
        } else {
            fresh
        }
        val others = profile.reviews.filterNot { it.key == review.key }
        val all = SpacedRepetition.trim(others + review, MAX_REVIEWS, { it.schedule }, { it.createdAt })
        update(profile.copy(reviews = all))
    }

    /**
     * The player's answer in the review drill: right moves the position up the schedule,
     * wrong sends it back to the first box. Returns the review as it is now.
     */
    fun answerReview(review: StoredReview, correct: Boolean): StoredReview {
        val p = profile
        val current = p.reviews.firstOrNull { it.key == review.key } ?: review
        val pace = SpacedRepetition.pace(p.reviewAnswers)
        val answered = current.copy(schedule = SpacedRepetition.answer(current.schedule, correct, clock(), pace))
        update(
            p.copy(
                reviews = p.reviews.map { if (it.key == answered.key) answered else it },
                reviewAnswers = (p.reviewAnswers + correct).takeLast(SpacedRepetition.PACE_WINDOW),
            ),
        )
        return answered
    }

    fun removeReview(review: StoredReview) {
        update(profile.copy(reviews = profile.reviews.filterNot { it.key == review.key }))
    }

    /** End of game: result, accuracy and, if rated, the new Elo. */
    fun recordGame(summary: GameSummary): EloChange {
        val p = profile
        val rating = if (summary.rated) p.rating.after(summary.opponentElo, summary.playerScore) else p.rating
        val accuracy = summary.accuracy
        update(
            p.copy(
                elo = rating.elo,
                gamesPlayed = p.gamesPlayed + 1,
                ratedGames = rating.ratedGames,
                winStreak = rating.winStreak,
                momentum = rating.momentum,
                wins = p.wins + if (summary.playerScore == 1.0) 1 else 0,
                draws = p.draws + if (summary.playerScore == 0.5) 1 else 0,
                losses = p.losses + if (summary.playerScore == 0.0) 1 else 0,
                recentAccuracy = if (accuracy == null) p.recentAccuracy else (p.recentAccuracy + accuracy).takeLast(PlayerProfile.RECENT_GAMES),
            ),
        )
        return EloChange(p.elo, rating.elo, summary.rated)
    }

    /** Starting Elo from the placement test; only before the first rated game. */
    fun applyPlacement(elo: Int) {
        if (profile.ratedGames > 0) return
        update(profile.copy(elo = elo.coerceIn(Elo.MIN, Elo.MAX)))
    }

    fun completeStage(stage: Stage) {
        update(profile.copy(progress = profile.progress.complete(stage)))
    }

    private fun update(newProfile: PlayerProfile) {
        profile = newProfile
        save(newProfile)
    }

    private fun load(): PlayerProfile {
        fun int(key: String, default: Int) = store.get(key)?.toIntOrNull() ?: default
        return PlayerProfile(
            elo = int(KEY_ELO, Elo.INITIAL),
            gamesPlayed = int(KEY_GAMES, 0),
            ratedGames = int(KEY_RATED, 0),
            winStreak = int(KEY_STREAK, 0),
            momentum = store.get(KEY_MOMENTUM)?.toDoubleOrNull() ?: 0.0,
            wins = int(KEY_WINS, 0),
            draws = int(KEY_DRAWS, 0),
            losses = int(KEY_LOSSES, 0),
            recentAccuracy = store.get(KEY_ACCURACY).orEmpty().split(',').mapNotNull { it.toDoubleOrNull() },
            progress = CourseProgress(store.get(KEY_STAGES).orEmpty().split(',').filter { it.isNotBlank() }.toSet()),
            // One review per position (older saves could hold several): the latest stays.
            reviews = store.get(KEY_REVIEWS).orEmpty().lines().mapNotNull(::decodeReview)
                .asReversed().distinctBy { it.key }.asReversed(),
            reviewAnswers = store.get(KEY_REVIEW_ANSWERS).orEmpty().map { it == '1' },
        )
    }

    private fun save(p: PlayerProfile) {
        store.put(KEY_ELO, p.elo.toString())
        store.put(KEY_GAMES, p.gamesPlayed.toString())
        store.put(KEY_RATED, p.ratedGames.toString())
        store.put(KEY_STREAK, p.winStreak.toString())
        store.put(KEY_MOMENTUM, String.format(Locale.ROOT, "%.4f", p.momentum))
        store.put(KEY_WINS, p.wins.toString())
        store.put(KEY_DRAWS, p.draws.toString())
        store.put(KEY_LOSSES, p.losses.toString())
        store.put(KEY_ACCURACY, p.recentAccuracy.joinToString(",") { String.format(Locale.ROOT, "%.1f", it) })
        store.put(KEY_STAGES, p.progress.completed.sorted().joinToString(","))
        store.put(KEY_REVIEWS, p.reviews.joinToString("\n", transform = ::encodeReview))
        store.put(KEY_REVIEW_ANSWERS, p.reviewAnswers.joinToString("") { if (it) "1" else "0" })
    }

    /**
     * One line per review: fen|played|best|quality|created|box|due|last result|last review|answers|lapses.
     * The played move is empty for a puzzle whose solution was shown.
     */
    private fun encodeReview(r: StoredReview): String {
        val s = r.schedule
        val last = when (s.lastResult) {
            ReviewResult.RIGHT -> "R"
            ReviewResult.WRONG -> "W"
            null -> ""
        }
        return listOf(
            r.fen, r.played?.uci.orEmpty(), r.best.uci, r.quality.name, r.createdAt,
            s.box, s.dueAt, last, s.lastReviewedAt ?: "", s.answers, s.lapses,
        ).joinToString("|")
    }

    /** Reads a review line; the old 5-field lines (before the schedule) become due now. */
    private fun decodeReview(line: String): StoredReview? {
        val parts = line.split('|')
        if (parts.size != 5 && parts.size < 11) return null
        return runCatching {
            val played = parts[1].takeIf { it.isNotEmpty() }?.let(Move::fromUci)
            val review = StoredReview(parts[0], played, Move.fromUci(parts[2]), MoveQuality.valueOf(parts[3]), parts[4].toLong())
            if (parts.size == 5) {
                review.copy(schedule = SpacedRepetition.new(minOf(review.createdAt, clock())))
            } else {
                review.copy(
                    schedule = ReviewSchedule(
                        box = parts[5].toInt().coerceIn(0, SpacedRepetition.LEARNED_BOX),
                        dueAt = parts[6].toLong(),
                        lastResult = when (parts[7]) {
                            "R" -> ReviewResult.RIGHT
                            "W" -> ReviewResult.WRONG
                            else -> null
                        },
                        lastReviewedAt = parts[8].toLongOrNull(),
                        answers = parts[9].toInt(),
                        lapses = parts[10].toInt(),
                    ),
                )
            }
        }.getOrNull()
    }

    companion object {
        private const val MAX_REVIEWS = 200
        private const val KEY_ELO = "elo"
        private const val KEY_GAMES = "games"
        private const val KEY_RATED = "rated_games"
        private const val KEY_STREAK = "win_streak"
        private const val KEY_MOMENTUM = "momentum"
        private const val KEY_WINS = "wins"
        private const val KEY_DRAWS = "draws"
        private const val KEY_LOSSES = "losses"
        private const val KEY_ACCURACY = "accuracy"
        private const val KEY_STAGES = "stages"
        private const val KEY_REVIEWS = "reviews"
        private const val KEY_REVIEW_ANSWERS = "review_answers"
        private const val KEY_GAME = "game"
        private const val KEY_COACH = "coach"
        private const val KEY_LAST_SIDE = "last_side"
    }
}
