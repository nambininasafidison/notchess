package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.coach.Elo
import app.notchess.core.coach.EngineLadder
import app.notchess.core.coach.MoveQuality
import app.notchess.core.course.BossMatch
import app.notchess.core.course.CourseProgress
import app.notchess.core.course.Curriculum
import app.notchess.core.course.Stage
import app.notchess.core.course.boss
import app.notchess.core.play.GameSummary
import app.notchess.core.play.MistakeContext
import app.notchess.core.play.ReviewItem
import app.notchess.core.play.SessionSnapshot
import app.notchess.core.review.GameRecord
import app.notchess.core.review.ReviewDrill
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
    private val ratings = RatingCodec(store, "", KEY_ELO, KEY_RATED, KEY_STREAK, KEY_MOMENTUM)

    var profile by mutableStateOf(load())
        private set

    init {
        // Progress saved by the first release is brought up to date once; a placement
        // made before it opened worlds is saved once (see [load]).
        if (store.get(KEY_JOURNEY) == null || store.get(KEY_PLACED_WORLD) == null) save(profile)
    }

    /** Game against Stockfish in progress, to resume; null if there is none. */
    var savedGame by mutableStateOf(SessionSnapshot.decode(store.get(KEY_GAME)))
        private set

    /** The player's color for the next game: it alternates, starting with White. */
    fun nextSide(): Side = if (store.get(KEY_LAST_SIDE) == "w") Side.BLACK else Side.WHITE

    /** The color for a game that is not saved (a journey game): [nextSide], then it alternates. */
    fun takeSide(): Side = nextSide().also(::noteSide)

    private fun noteSide(side: Side) = store.put(KEY_LAST_SIDE, if (side == Side.WHITE) "w" else "b")

    fun saveGame(snapshot: SessionSnapshot?) {
        if (snapshot != null && savedGame == null) noteSide(snapshot.config.playerSide)
        savedGame = snapshot
        store.put(KEY_GAME, snapshot?.encode())
    }

    /** The journey game left in progress on [stageId], to resume; null if there is none. */
    fun savedStageGame(stageId: String): SessionSnapshot? {
        val (stage, game) = store.get(KEY_STAGE_GAME)?.split('\n', limit = 2)?.takeIf { it.size == 2 } ?: return null
        return SessionSnapshot.decode(game).takeIf { stage == stageId }
    }

    /** Keeps the journey game in progress on [stageId] (one at a time); null once it is over. */
    fun saveStageGame(stageId: String, snapshot: SessionSnapshot?) {
        store.put(KEY_STAGE_GAME, snapshot?.let { "$stageId\n${it.encode()}" })
    }

    /** Current time, by the repository's clock (the one that schedules the reviews). */
    fun now(): Long = clock()

    /** A game mistake becomes a review, with what led to it and what followed. */
    fun addReview(item: ReviewItem) = addReview(item.fen, item.played, item.best, item.quality, item.context)

    /**
     * A position to review: due at once. The same position again (the same mistake made
     * again, even if it was learned) goes back to the first box.
     */
    fun addReview(fen: String, played: Move?, best: Move, quality: MoveQuality, context: MistakeContext = MistakeContext.NONE) {
        val now = clock()
        val existing = profile.reviews.firstOrNull { it.key == ReviewDrill.positionKey(fen) }
        // A puzzle missed again keeps what the game had told of the position.
        val fresh = StoredReview(fen, played, best, quality, now, context = if (context == MistakeContext.NONE) existing?.context ?: context else context)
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

    /** End of game: result and, if rated, the new Elo. The accuracy comes later, from the analysis. */
    fun recordGame(summary: GameSummary): EloChange {
        val p = profile
        val rating = if (summary.rated) {
            val opponent = EngineLadder.nearest(summary.opponentElo)
            p.rating.after(opponent.elo, summary.playerScore, opponent.error.toDouble(), clock())
        } else {
            p.rating
        }
        update(
            p.copy(
                rating = rating,
                progress = if (summary.rated) p.progress.afterRatedGame(rating.elo, settled = !rating.isProvisional) else p.progress,
                gamesPlayed = p.gamesPlayed + 1,
                wins = p.wins + if (summary.playerScore == 1.0) 1 else 0,
                draws = p.draws + if (summary.playerScore == 0.5) 1 else 0,
                losses = p.losses + if (summary.playerScore == 0.0) 1 else 0,
            ),
        )
        return EloChange(p.elo, rating.elo, summary.rated)
    }

    /** The accuracy of a game, once its analysis is done. */
    fun recordAccuracy(accuracy: Double) {
        update(profile.copy(recentAccuracy = (profile.recentAccuracy + accuracy).takeLast(PlayerProfile.RECENT_GAMES)))
    }

    /**
     * Starting Elo from the placement test, and the journey's world for it; only before
     * the first rated game.
     */
    fun applyPlacement(elo: Int) {
        if (profile.ratedGames > 0) return
        val value = elo.coerceIn(Elo.MIN, Elo.MAX)
        update(
            profile.copy(
                rating = profile.rating.copy(value = value.toDouble()),
                progress = profile.progress.placedIn(Curriculum.placementWorld(value)),
            ),
        )
    }

    fun completeStage(stage: Stage) {
        update(profile.copy(progress = profile.progress.complete(stage)))
    }

    /** A History chapter was read to the end. */
    fun completeChapter(id: String) {
        update(profile.copy(historyDone = profile.historyDone + id))
    }

    /** The games played so far against the boss of [stageId]. */
    fun bossMatch(stageId: String): BossMatch = profile.bossMatches[stageId] ?: BossMatch()

    /** A game against a boss is over: the match goes on, or it is won and the stage is completed. */
    fun recordBossGame(stage: Stage, score: Double): BossMatch {
        val match = bossMatch(stage.id).after(score)
        update(profile.withBossMatch(stage, match))
        return match
    }

    private fun PlayerProfile.withBossMatch(stage: Stage, match: BossMatch): PlayerProfile = copy(
        bossMatches = if (match.isWon) bossMatches - stage.id else bossMatches + (stage.id to match),
        progress = if (match.isWon) progress.complete(stage) else progress,
    )

    /**
     * Once, after the update that made every boss game count: the games already played
     * against the bosses still standing are taken from [history], those of the matches that
     * the earlier rule had dropped included.
     */
    fun countPastBossGames(history: List<GameRecord>) {
        if (store.get(KEY_BEST_OF_THREE) == null) return
        val played = history.sortedBy { it.finishedAt }.groupBy { it.stageId }
        var p = profile
        for (boss in Curriculum.worlds.map { it.boss }) {
            val games = played[boss.id] ?: continue
            if (boss.id !in p.progress.completed) p = p.withBossMatch(boss, BossMatch.of(games.map { it.playerScore }))
        }
        update(p)
        store.put(KEY_BEST_OF_THREE, null)
    }

    private fun update(newProfile: PlayerProfile) {
        profile = newProfile
        save(newProfile)
    }

    private fun load(): PlayerProfile {
        fun int(key: String, default: Int) = store.get(key)?.toIntOrNull() ?: default
        val rating = ratings.load()
        val stages = CourseProgress(store.get(KEY_STAGES).orEmpty().split(',').filter { it.isNotBlank() }.toSet())
            .let { if (store.get(KEY_JOURNEY) == null) it.fromFirstRelease() else it }
        val placed = store.get(KEY_PLACED_WORLD)?.toIntOrNull()
        val progress = when {
            placed != null -> stages.copy(placedWorld = placed.coerceIn(1, Curriculum.WORLDS), placementSettling = store.get(KEY_PLACEMENT_SETTLING) == "1")
            // A profile saved before the placement opened worlds: a rating still provisional
            // places the player now. A new profile is placed by the welcome screen.
            store.get(KEY_ELO) != null && rating.isProvisional -> stages.placedIn(Curriculum.placementWorld(rating.elo))
            else -> stages
        }
        return PlayerProfile(
            rating = rating,
            gamesPlayed = int(KEY_GAMES, 0),
            wins = int(KEY_WINS, 0),
            draws = int(KEY_DRAWS, 0),
            losses = int(KEY_LOSSES, 0),
            recentAccuracy = store.get(KEY_ACCURACY).orEmpty().split(',').mapNotNull { it.toDoubleOrNull() },
            progress = progress,
            bossMatches = (store.get(KEY_BOSS_GAMES) ?: store.get(KEY_BEST_OF_THREE)).orEmpty().split(',').mapNotNull { entry ->
                val (id, match) = entry.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
                BossMatch.decode(match)?.let { id to it }
            }.toMap(),
            // One review per position (older saves could hold several): the latest stays.
            historyDone = store.get(KEY_HISTORY).orEmpty().split(',').filter { it.isNotBlank() }.toSet(),
            reviews = store.get(KEY_REVIEWS).orEmpty().lines().mapNotNull(::decodeReview)
                .asReversed().distinctBy { it.key }.asReversed(),
            reviewAnswers = store.get(KEY_REVIEW_ANSWERS).orEmpty().map { it == '1' },
        )
    }

    private fun save(p: PlayerProfile) {
        ratings.save(p.rating)
        store.put(KEY_GAMES, p.gamesPlayed.toString())
        store.put(KEY_WINS, p.wins.toString())
        store.put(KEY_DRAWS, p.draws.toString())
        store.put(KEY_LOSSES, p.losses.toString())
        store.put(KEY_ACCURACY, p.recentAccuracy.joinToString(",") { String.format(Locale.ROOT, "%.1f", it) })
        store.put(KEY_STAGES, p.progress.completed.sorted().joinToString(","))
        store.put(KEY_JOURNEY, JOURNEY_VERSION)
        store.put(KEY_PLACED_WORLD, p.progress.placedWorld.toString())
        store.put(KEY_PLACEMENT_SETTLING, if (p.progress.placementSettling) "1" else "0")
        store.put(KEY_BOSS_GAMES, p.bossMatches.entries.joinToString(",") { "${it.key}=${it.value.encode()}" })
        store.put(KEY_HISTORY, p.historyDone.sorted().joinToString(","))
        store.put(KEY_REVIEWS, p.reviews.joinToString("\n", transform = ::encodeReview))
        store.put(KEY_REVIEW_ANSWERS, p.reviewAnswers.joinToString("") { if (it) "1" else "0" })
    }

    /**
     * One line per review: fen|played|best|quality|created|box|due|last result|last review|answers|lapses,
     * then for a game mistake: lead fen|lead|best line|punishment|game|ply (moves in UCI, by spaces).
     * The played move is empty for a puzzle whose solution was shown.
     */
    private fun encodeReview(r: StoredReview): String {
        val s = r.schedule
        val last = when (s.lastResult) {
            ReviewResult.RIGHT -> "R"
            ReviewResult.WRONG -> "W"
            null -> ""
        }
        val fields = mutableListOf<Any>(
            r.fen, r.played?.uci.orEmpty(), r.best.uci, r.quality.name, r.createdAt,
            s.box, s.dueAt, last, s.lastReviewedAt ?: "", s.answers, s.lapses,
        )
        val c = r.context
        if (c != MistakeContext.NONE) {
            fun ucis(moves: List<Move>) = moves.joinToString(" ") { it.uci }
            fields.addAll(listOf(c.leadFen.orEmpty(), ucis(c.lead), ucis(c.bestLine), ucis(c.refutation), c.gameId.orEmpty().replace('|', '/'), c.ply ?: ""))
        }
        return fields.joinToString("|")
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
                    context = if (parts.size >= 17) decodeContext(parts.subList(11, 17)) else MistakeContext.NONE,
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

    private fun decodeContext(fields: List<String>): MistakeContext {
        fun moves(text: String) = text.split(' ').filter { it.isNotBlank() }.mapNotNull { runCatching { Move.fromUci(it) }.getOrNull() }
        return MistakeContext(
            leadFen = fields[0].ifEmpty { null },
            lead = moves(fields[1]),
            bestLine = moves(fields[2]),
            refutation = moves(fields[3]),
            gameId = fields[4].ifEmpty { null },
            ply = fields[5].toIntOrNull(),
        )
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

        /** Version of the journey the saved stages belong to; absent for the first release. */
        private const val KEY_JOURNEY = "journey"
        private const val JOURNEY_VERSION = "2"
        private const val KEY_BOSS_GAMES = "boss_games"

        /** The boss matches saved when two wins out of three beat a boss (see [countPastBossGames]). */
        private const val KEY_BEST_OF_THREE = "boss_matches"
        private const val KEY_PLACED_WORLD = "placed_world"
        private const val KEY_PLACEMENT_SETTLING = "placement_settling"
        private const val KEY_HISTORY = "history_chapters"
        private const val KEY_REVIEWS = "reviews"
        private const val KEY_REVIEW_ANSWERS = "review_answers"
        private const val KEY_GAME = "game"
        private const val KEY_STAGE_GAME = "stage_game"
        private const val KEY_LAST_SIDE = "last_side"
    }
}
