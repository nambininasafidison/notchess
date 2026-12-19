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
import app.notchess.core.play.MistakeContext
import app.notchess.core.play.ReviewItem
import app.notchess.core.review.Opening
import app.notchess.core.review.OpeningBook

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
    /** The coach's verdict on the move, whichever side played it; null if unknown. */
    val judgement: MoveJudgement? = null,
)

/**
 * What the coach found in one game: every move with its evaluation, the moves of both
 * sides judged, the player's mistakes to review and the opening played.
 */
data class GameAnalysis(
    val game: AnalysableGame,
    /** The moves that could be replayed, in order. */
    val moves: List<AnalysedMove>,
    /** The player's mistakes, misses and blunders, ready for the reviews. */
    val reviews: List<ReviewItem>,
    /** The last named opening the game went through, if any. */
    val opening: Opening? = null,
) {
    private val firstMover: Side by lazy {
        game.startFen?.let { runCatching { Position.fromFen(it).sideToMove }.getOrNull() } ?: Side.WHITE
    }

    /** The side that played move [ply]. */
    fun sideOf(ply: Int): Side = if (ply % 2 == 0) firstMover else firstMover.opposite

    /** The moves of [side], judged, in order. */
    fun judgementsOf(side: Side): List<MoveJudgement> = moves.filter { sideOf(it.ply) == side }.mapNotNull { it.judgement }

    /** The player's moves, judged, in order. */
    val judgements: List<MoveJudgement> get() = judgementsOf(game.playerSide)

    fun count(quality: MoveQuality): Int = judgements.count { it.quality == quality }

    /** Accuracy of [side] in this game (0 to 100), null if none of its moves was judged. */
    fun accuracyOf(side: Side): Double? =
        judgementsOf(side).takeIf { it.isNotEmpty() }?.let { list -> Accuracy.ofGame(list.map { it.accuracy }) }

    /** Accuracy of the player in this game (0 to 100), null if no move was judged. */
    val accuracy: Double? get() = accuracyOf(game.playerSide)
}

/**
 * Analyses finished games on the phone with the engine, in one pass per game: the
 * evaluation after every move, and the moves of both sides judged on the coach's scale
 * ([MoveJudge], [MoveQuality]), as chess sites do; the player's mistakes become reviews.
 * Cancelling the coroutine stops the engine.
 */
class GameAnalyzer(
    private val engines: EngineFactory,
    private val settings: AnalysisSettings = AnalysisSettings(),
    private val book: OpeningBook? = OpeningBook.standard,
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
        fun mover(ply: Int) = positions[ply].sideToMove
        fun isPlayerPly(ply: Int) = mover(ply) == player
        // Every position before a move and after the last one, unless the game ended there.
        val needed = sortedSetOf<Int>()
        for (ply in moves.indices) {
            needed.add(ply)
            if (finalScore(positions[ply + 1], mover(ply)) == null) needed.add(ply + 1)
        }
        // Rechecking errors comes after the first pass: room is kept for it in the progress.
        val reserve = if (needed.isEmpty()) 0 else maxOf(1, needed.size / 6)
        val steps = needed.size + reserve
        val analyses = HashMap<Int, SearchResult>()
        if (needed.isNotEmpty()) engine.use { it.newGame() }
        for ((done, ply) in needed.withIndex()) {
            onStep(done, steps)
            val lines = if (settings.thorough && ply < moves.size) 2 else 1
            analyses[ply] = engine.use { it.search(request(game, ucis.take(ply), settings.depth, settings.moveTimeMs, lines)) }
        }

        fun verdict(ply: Int): MoveJudgement? {
            val before = analyses[ply] ?: return null
            val played = moves[ply]
            val side = mover(ply)
            val scoreBefore = before.score ?: Score.Centipawns(0)
            val final = finalScore(positions[ply + 1], side)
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
            return when {
                brilliant -> plain.copy(quality = MoveQuality.BRILLIANT)
                isGreat(positions, moves, ply, plain, before) -> plain.copy(quality = MoveQuality.GREAT)
                else -> plain
            }
        }

        val judgements = HashMap<Int, MoveJudgement>()
        for (ply in moves.indices) verdict(ply)?.let { judgements[ply] = it }
        // A quick analysis can be wrong: recount deeper before calling a move a mistake (or brilliant).
        // The opponent's moves are only checked again for the errors that matter.
        val toVerify = moves.indices.filter { ply ->
            val quality = judgements[ply]?.quality ?: return@filter false
            finalScore(positions[ply + 1], mover(ply)) == null && settings.verifyDepth > settings.depth &&
                when {
                    quality.isReview -> true
                    !settings.thorough || !isPlayerPly(ply) -> false
                    else -> quality.isError || quality == MoveQuality.BRILLIANT
                }
        }
        for ((done, ply) in toVerify.withIndex()) {
            onStep(needed.size + done * reserve / toVerify.size, steps)
            val lines = if (settings.thorough) 2 else 1
            analyses[ply] = engine.use { it.search(request(game, ucis.take(ply), settings.verifyDepth, settings.verifyTimeMs, lines)) }
            analyses[ply + 1] = engine.use { it.search(request(game, ucis.take(ply + 1), settings.verifyDepth, settings.verifyTimeMs)) }
            verdict(ply)?.let { judgements[ply] = it }
        }
        // An error right after the opponent's own error lets their gift go: a miss.
        for (ply in 1 until moves.size) {
            val own = judgements[ply] ?: continue
            val gift = judgements[ply - 1] ?: continue
            if (isMiss(own, gift)) judgements[ply] = own.copy(quality = MoveQuality.MISS)
        }
        // Theory first: the opening moves on the book's lines, unless they lose much.
        val bookLine = book?.follow(start, moves)
        for (ply in 0 until (bookLine?.plies ?: 0)) {
            val judgement = judgements[ply] ?: continue
            if (!judgement.quality.isReview) judgements[ply] = judgement.copy(quality = MoveQuality.BOOK)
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
            if (isPlayerPly(ply) && judgement != null && judgement.quality.isReview && best != null && best != played) {
                val leadStart = maxOf(0, ply - MistakeContext.LEAD_PLIES)
                val context = MistakeContext(
                    leadFen = positions[leadStart].toFen().takeIf { leadStart < ply },
                    lead = moves.subList(leadStart, ply).toList(),
                    bestLine = MistakeContext.legalLine(positions[ply], analyses[ply]?.best?.moves.orEmpty()).takeIf { it.firstOrNull() == best }
                        ?: listOf(best),
                    refutation = MistakeContext.legalLine(after, analyses[ply + 1]?.best?.moves.orEmpty()),
                    gameId = game.key,
                    ply = ply,
                )
                reviews.add(ReviewItem(positions[ply].toFen(), played, best, judgement.quality, context))
            }
        }
        onStep(steps, steps)
        return GameAnalysis(game, analysed, reviews, bookLine?.opening)
    }

    /**
     * A great move: the best one when every other move gives away a large part of the
     * chances (the engine's second line is far behind). Not an obvious recapture, nor a
     * move in a position won either way, nor the only legal move.
     */
    private fun isGreat(positions: List<Position>, moves: List<Move>, ply: Int, judgement: MoveJudgement, before: SearchResult): Boolean {
        if (judgement.quality != MoveQuality.BEST) return false
        val position = positions[ply]
        if (position.legalMoves.size < 2) return false
        val second = before.lines.getOrNull(1)?.score ?: return false
        val best = before.lines.firstOrNull()?.score ?: return false
        val gap = best.winPercent() - second.winPercent()
        if (gap < GREAT_GAP || second.winPercent() >= GREAT_CEILING) return false
        val previous = moves.getOrNull(ply - 1)
        val recapture = previous != null && positions[ply - 1].isCapture(previous) && moves[ply].to == previous.to
        return !recapture
    }

    /**
     * A miss: the opponent's move [gift] gave away a good part of their chances, and the
     * reply [own] let most of it go again, while the player ends up no worse than before.
     */
    private fun isMiss(own: MoveJudgement, gift: MoveJudgement): Boolean {
        if (!own.quality.isError || gift.winPercentLoss < MISS_GIFT) return false
        if (own.winPercentLoss < MISS_GIFT) return false
        // The player's chances before the gift, from their side.
        val beforeGift = 100.0 - gift.winBefore
        return own.winAfter >= beforeGift - MISS_SLACK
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

    private companion object {
        /** Points of winning chances between the best move and the next one that make the best move great. */
        const val GREAT_GAP = 10.0

        /** If the second-best move still keeps this much, the position is won anyway: no great move. */
        const val GREAT_CEILING = 80.0

        /** Points given away by the opponent that make a chance worth taking. */
        const val MISS_GIFT = 10.0

        /** Room left when comparing with the chances before the opponent's error. */
        const val MISS_SLACK = 5.0
    }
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
