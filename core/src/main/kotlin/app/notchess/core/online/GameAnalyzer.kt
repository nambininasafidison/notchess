package app.notchess.core.online

import app.notchess.core.Position
import app.notchess.core.coach.Accuracy
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.MoveJudge
import app.notchess.core.coach.MoveJudgement
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.SearchLimits
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.play.ReviewItem

/**
 * How deep imported games are analysed: modest, so that a phone gets through a batch
 * of games in a few minutes. A move that looks like a mistake is checked again deeper
 * before it becomes a review, as the coach does during a game.
 */
data class AnalysisSettings(
    val depth: Int = 12,
    val moveTimeMs: Int = 600,
    val verifyDepth: Int = 16,
    val verifyTimeMs: Int = 2_000,
)

/** Where the analysis is: game [game] (from 0) of [games], position [ply] of [plies]. */
data class AnalysisProgress(val game: Int, val games: Int, val ply: Int, val plies: Int) {
    val fraction: Float
        get() {
            if (games <= 0) return 1f
            val inGame = if (plies <= 0) 0f else ply.toFloat() / plies
            return ((game + inGame) / games).coerceIn(0f, 1f)
        }
}

/** What the coach found in one game: every judged move of the player, and the mistakes to review. */
data class GameAnalysis(
    val game: AnalysableGame,
    val judgements: List<MoveJudgement>,
    /** Mistakes and blunders, ready for the reviews. */
    val reviews: List<ReviewItem>,
) {
    fun count(quality: MoveQuality): Int = judgements.count { it.quality == quality }

    /** Accuracy of the player in this game (0 to 100), null if no move was judged. */
    val accuracy: Double? get() = judgements.takeIf { it.isNotEmpty() }?.let { list -> Accuracy.ofGame(list.map { it.accuracy }) }
}

/**
 * Analyses finished games on the phone with the engine and judges the player's moves on
 * the coach's scale ([MoveJudge], [MoveQuality]): mistakes and blunders become reviews.
 * Cancelling the coroutine stops the engine.
 */
class GameAnalyzer(
    private val engines: EngineFactory,
    private val settings: AnalysisSettings = AnalysisSettings(),
) {
    /**
     * Analyses [games] one after the other with one engine. [onGame] receives each game as
     * soon as it is done, so that a cancellation keeps the games already analysed.
     */
    suspend fun analyse(
        games: List<AnalysableGame>,
        onProgress: (AnalysisProgress) -> Unit = {},
        onGame: (GameAnalysis) -> Unit = {},
    ): List<GameAnalysis> {
        if (games.isEmpty()) return emptyList()
        val engine = EngineHolder(engines)
        try {
            val results = ArrayList<GameAnalysis>()
            for ((index, game) in games.withIndex()) {
                onProgress(AnalysisProgress(index, games.size, 0, 1))
                val analysis = analyseGame(game, engine) { ply, plies -> onProgress(AnalysisProgress(index, games.size, ply, plies)) }
                results.add(analysis)
                onGame(analysis)
            }
            onProgress(AnalysisProgress(games.size, games.size, 0, 1))
            return results
        } finally {
            engine.close()
        }
    }

    private suspend fun analyseGame(
        game: AnalysableGame,
        engine: EngineHolder,
        onPly: (Int, Int) -> Unit,
    ): GameAnalysis {
        val start = game.startFen?.let { runCatching { Position.fromFen(it) }.getOrNull() } ?: Position.START
        // Positions before each move; the replay stops at the first illegal move.
        val positions = arrayListOf(start)
        val moves = ArrayList<app.notchess.core.Move>()
        for (move in game.moves) {
            val current = positions.last()
            if (!current.isLegal(move)) break
            moves.add(move)
            positions.add(current.play(move))
        }
        val ucis = moves.map { it.uci }
        val playerPlies = moves.indices.filter { positions[it].sideToMove == game.playerSide }
        // Positions to analyse: before each of the player's moves and after it (unless the game ended there).
        val needed = sortedSetOf<Int>()
        for (ply in playerPlies) {
            needed.add(ply)
            if (finalScore(positions[ply + 1], game.playerSide) == null) needed.add(ply + 1)
        }
        val analyses = HashMap<Int, SearchResult>()
        if (needed.isNotEmpty()) engine.use { it.newGame() }
        for ((done, ply) in needed.withIndex()) {
            onPly(done, needed.size)
            analyses[ply] = engine.use { it.search(request(game, ucis.take(ply), settings.depth, settings.moveTimeMs)) }
        }

        val judgements = ArrayList<MoveJudgement>()
        val reviews = ArrayList<ReviewItem>()
        for (ply in playerPlies) {
            var before = analyses[ply] ?: continue
            val played = moves[ply]
            val finalScore = finalScore(positions[ply + 1], game.playerSide)
            var judgement = if (finalScore != null) {
                MoveJudge.judgeFinal(played, before.score ?: Score.Centipawns(0), before.bestMove, finalScore)
            } else {
                val after = analyses[ply + 1] ?: continue
                MoveJudge.judge(played, before.score ?: Score.Centipawns(0), before.bestMove, after.score ?: Score.Centipawns(0), after.bestMove)
            }
            if (finalScore == null && judgement.quality.isReview && settings.verifyDepth > settings.depth) {
                // A quick analysis can be wrong: recount deeper before calling it a mistake.
                before = engine.use { it.search(request(game, ucis.take(ply), settings.verifyDepth, settings.verifyTimeMs)) }
                val after = engine.use { it.search(request(game, ucis.take(ply + 1), settings.verifyDepth, settings.verifyTimeMs)) }
                judgement = MoveJudge.judge(played, before.score ?: Score.Centipawns(0), before.bestMove, after.score ?: Score.Centipawns(0), after.bestMove)
            }
            judgements.add(judgement)
            val best = before.bestMove
            if (judgement.quality.isReview && best != null && best != played && positions[ply].isLegal(best)) {
                reviews.add(ReviewItem(positions[ply].toFen(), played, best, judgement.quality))
            }
        }
        onPly(needed.size, needed.size)
        return GameAnalysis(game, judgements, reviews)
    }

    private fun request(game: AnalysableGame, moves: List<String>, depth: Int, timeMs: Int) = SearchRequest(
        startFen = game.startFen,
        moves = moves,
        limits = SearchLimits(depth = depth, moveTimeMs = timeMs),
        options = EngineSettings.analysis(multiPv = 1),
    )

    /**
     * The player's score if the game is over in [position] (1, 0.5 or 0), else null.
     * Only what ends a game by itself counts: mate, stalemate, no mating material.
     */
    private fun finalScore(position: Position, player: app.notchess.core.Side): Double? = when {
        position.isCheckmate -> if (position.sideToMove == player) 0.0 else 1.0
        position.isStalemate || position.hasInsufficientMaterial -> 0.5
        else -> null
    }

    private val MoveQuality.isReview: Boolean get() = this == MoveQuality.MISTAKE || this == MoveQuality.BLUNDER
}

/** One engine for the whole batch, restarted once if it crashes. */
private class EngineHolder(private val factory: EngineFactory) : AutoCloseable {
    private var engine: ChessEngine? = null

    suspend fun <T> use(block: suspend (ChessEngine) -> T): T {
        var restarted = false
        while (true) {
            val e = engine ?: factory.start().also { engine = it }
            try {
                return block(e)
            } catch (ex: EngineException) {
                if (restarted) throw ex
                restarted = true
                e.close()
                engine = null
            }
        }
    }

    override fun close() {
        engine?.close()
        engine = null
    }
}
