package app.notchess.core.online

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.Accuracy
import app.notchess.core.coach.Brilliance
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
 * How deep games are analysed: modest, so that a phone gets through a batch of imported
 * games in a few minutes. A move that looks like a mistake is checked again deeper
 * before it becomes a review.
 */
data class AnalysisSettings(
    val depth: Int = 12,
    val moveTimeMs: Int = 600,
    val verifyDepth: Int = 16,
    val verifyTimeMs: Int = 2_000,
    /**
     * The full report of a game just played: two engine lines before each of the
     * player's moves, to spot brilliant moves, and every error or brilliant move
     * checked again deeper (not only mistakes and blunders).
     */
    val thorough: Boolean = false,
) {
    companion object {
        /** The report of a game played against Stockfish in the app, analysed once it is over. */
        val REPORT = AnalysisSettings(depth = 13, moveTimeMs = 500, verifyDepth = 17, verifyTimeMs = 2_000, thorough = true)
    }
}

/** Where the analysis is: game [game] (from 0) of [games], step [ply] of [plies] in that game. */
data class AnalysisProgress(val game: Int, val games: Int, val ply: Int, val plies: Int) {
    val fraction: Float
        get() {
            if (games <= 0) return 1f
            val inGame = if (plies <= 0) 0f else ply.toFloat() / plies
            return ((game + inGame) / games).coerceIn(0f, 1f)
        }
}

/** One move of an analysed game. */
data class AnalysedMove(
    /** Index of the move in the game. */
    val ply: Int,
    val move: Move,
    /** Evaluation after the move, from the player's point of view; null if unknown. */
    val evalAfter: Score?,
    /** The engine's best move in the position before this one; null if unknown. */
    val best: Move?,
    /** The coach's verdict, for the player's moves only. */
    val judgement: MoveJudgement? = null,
)

/** What the coach found in one game: every move with its evaluation, the player's moves judged, the mistakes to review. */
data class GameAnalysis(
    val game: AnalysableGame,
    /** The moves that could be replayed, in order. */
    val moves: List<AnalysedMove>,
    /** Mistakes and blunders, ready for the reviews. */
    val reviews: List<ReviewItem>,
) {
    /** The player's moves, judged, in order. */
    val judgements: List<MoveJudgement> get() = moves.mapNotNull { it.judgement }

    fun count(quality: MoveQuality): Int = judgements.count { it.quality == quality }

    /** Accuracy of the player in this game (0 to 100), null if no move was judged. */
    val accuracy: Double? get() = judgements.takeIf { it.isNotEmpty() }?.let { list -> Accuracy.ofGame(list.map { it.accuracy }) }
}

/**
 * Analyses finished games on the phone with the engine, in one pass per game: the
 * evaluation after every move, and the player's moves judged on the coach's scale
 * ([MoveJudge], [MoveQuality]); mistakes and blunders become reviews.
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
        onStep: (Int, Int) -> Unit,
    ): GameAnalysis {
        val start = game.startFen?.let { runCatching { Position.fromFen(it) }.getOrNull() } ?: Position.START
        // Positions before each move, then the final one; the replay stops at the first illegal move.
        val positions = arrayListOf(start)
        val moves = ArrayList<Move>()
        for (move in game.moves) {
            val current = positions.last()
            if (!current.isLegal(move)) break
            moves.add(move)
            positions.add(current.play(move))
        }
        val ucis = moves.map { it.uci }
        val player = game.playerSide
        fun isPlayerPly(ply: Int) = positions[ply].sideToMove == player
        // Every position after a move (unless the game ended there), and the one before each of the player's moves.
        val needed = sortedSetOf<Int>()
        for (ply in moves.indices) {
            if (isPlayerPly(ply)) needed.add(ply)
            if (finalScore(positions[ply + 1], player) == null) needed.add(ply + 1)
        }
        // Rechecking errors comes after the first pass: room is kept for it in the progress.
        val reserve = if (needed.isEmpty()) 0 else maxOf(1, needed.size / 6)
        val steps = needed.size + reserve
        val analyses = HashMap<Int, SearchResult>()
        if (needed.isNotEmpty()) engine.use { it.newGame() }
        for ((done, ply) in needed.withIndex()) {
            onStep(done, steps)
            val lines = if (settings.thorough && ply < moves.size && isPlayerPly(ply)) 2 else 1
            analyses[ply] = engine.use { it.search(request(game, ucis.take(ply), settings.depth, settings.moveTimeMs, lines)) }
        }

        fun verdict(ply: Int): MoveJudgement? {
            val before = analyses[ply] ?: return null
            val played = moves[ply]
            val scoreBefore = before.score ?: Score.Centipawns(0)
            val final = finalScore(positions[ply + 1], player)
            if (final != null) return MoveJudge.judgeFinal(played, scoreBefore, before.bestMove, final)
            val after = analyses[ply + 1] ?: return null
            val plain = MoveJudge.judge(played, scoreBefore, before.bestMove, after.score ?: Score.Centipawns(0), after.bestMove)
            if (!settings.thorough) return plain
            val brilliant = Brilliance.isBrilliant(
                before = positions[ply],
                judgement = plain,
                scoreBefore = scoreBefore,
                reply = after.best?.moves.orEmpty(),
                alternatives = before.lines.map { it.moves },
            )
            return if (brilliant) plain.copy(quality = MoveQuality.BRILLIANT) else plain
        }

        val playerPlies = moves.indices.filter(::isPlayerPly)
        val judgements = HashMap<Int, MoveJudgement>()
        for (ply in playerPlies) verdict(ply)?.let { judgements[ply] = it }
        // A quick analysis can be wrong: recount deeper before calling a move a mistake (or brilliant).
        val toVerify = playerPlies.filter { ply ->
            val quality = judgements[ply]?.quality ?: return@filter false
            finalScore(positions[ply + 1], player) == null && settings.verifyDepth > settings.depth &&
                (quality.isReview || settings.thorough && (quality.isError || quality == MoveQuality.BRILLIANT))
        }
        for ((done, ply) in toVerify.withIndex()) {
            onStep(needed.size + done * reserve / toVerify.size, steps)
            val lines = if (settings.thorough) 2 else 1
            analyses[ply] = engine.use { it.search(request(game, ucis.take(ply), settings.verifyDepth, settings.verifyTimeMs, lines)) }
            analyses[ply + 1] = engine.use { it.search(request(game, ucis.take(ply + 1), settings.verifyDepth, settings.verifyTimeMs)) }
            verdict(ply)?.let { judgements[ply] = it }
        }

        val analysed = ArrayList<AnalysedMove>(moves.size)
        val reviews = ArrayList<ReviewItem>()
        for ((ply, played) in moves.withIndex()) {
            val after = positions[ply + 1]
            val evalAfter = finalScore(after, player)?.let(::finalEval)
                ?: analyses[ply + 1]?.score?.let { if (after.sideToMove == player) it else it.negate() }
            val best = analyses[ply]?.bestMove?.takeIf { positions[ply].isLegal(it) }
            val judgement = judgements[ply]
            analysed.add(AnalysedMove(ply, played, evalAfter, best, judgement))
            if (judgement != null && judgement.quality.isReview && best != null && best != played) {
                reviews.add(ReviewItem(positions[ply].toFen(), played, best, judgement.quality))
            }
        }
        onStep(steps, steps)
        return GameAnalysis(game, analysed, reviews)
    }

    private fun request(game: AnalysableGame, moves: List<String>, depth: Int, timeMs: Int, lines: Int = 1) = SearchRequest(
        startFen = game.startFen,
        moves = moves,
        limits = SearchLimits(depth = depth, moveTimeMs = timeMs),
        options = EngineSettings.analysis(multiPv = lines),
    )

    /**
     * The player's score if the game is over in [position] (1, 0.5 or 0), else null.
     * Only what ends a game by itself counts: mate, stalemate, no mating material.
     */
    private fun finalScore(position: Position, player: Side): Double? = when {
        position.isCheckmate -> if (position.sideToMove == player) 0.0 else 1.0
        position.isStalemate || position.hasInsufficientMaterial -> 0.5
        else -> null
    }

    /** The evaluation of a finished game, from the player's point of view. */
    private fun finalEval(playerScore: Double): Score = when {
        playerScore >= 1.0 -> Score.Mate(1)
        playerScore <= 0.0 -> Score.Mate(-1)
        else -> Score.Centipawns(0)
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
