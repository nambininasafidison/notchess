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

    /** A game mistake becomes a review. */
    fun addReview(item: ReviewItem) {
        val review = StoredReview(item.fen, item.played, item.best, item.quality, clock())
        val others = profile.reviews.filterNot { it.fen == review.fen && it.played == review.played }
        update(profile.copy(reviews = (others + review).takeLast(MAX_REVIEWS)))
    }

    fun removeReview(review: StoredReview) {
        update(profile.copy(reviews = profile.reviews - review))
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
            reviews = store.get(KEY_REVIEWS).orEmpty().lines().mapNotNull(::decodeReview),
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
    }

    private fun encodeReview(r: StoredReview) = listOf(r.fen, r.played.uci, r.best.uci, r.quality.name, r.createdAt).joinToString("|")

    private fun decodeReview(line: String): StoredReview? {
        val parts = line.split('|')
        if (parts.size != 5) return null
        return runCatching {
            StoredReview(parts[0], Move.fromUci(parts[1]), Move.fromUci(parts[2]), MoveQuality.valueOf(parts[3]), parts[4].toLong())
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
        private const val KEY_GAME = "game"
        private const val KEY_COACH = "coach"
        private const val KEY_LAST_SIDE = "last_side"
    }
}
