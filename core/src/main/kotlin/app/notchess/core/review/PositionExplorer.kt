package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.Score
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.SearchLimits
import app.notchess.core.engine.SearchRequest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * What the engine says of a position explored in a report: its evaluation from White's
 * point of view, and the best line from there. A finished position has no line.
 */
data class Exploration(
    val fen: String,
    /** White's evaluation; null if the engine gave none. */
    val score: Score?,
    val line: List<Move>,
    val depth: Int,
    /** The game is over in this position (mate, stalemate, no mating material). */
    val over: Boolean = false,
) {
    val best: Move? get() = line.firstOrNull()

    /** White's winning chances (0 to 100). */
    val whiteWin: Double get() = score?.winPercent() ?: 50.0
}

/**
 * Evaluates the positions the player tries in a report ("what if I had played…"), one at
 * a time with one engine kept for the whole report, at full strength and for a short time.
 * [close] stops the engine.
 */
class PositionExplorer(
    private val engines: EngineFactory,
    private val depth: Int = 18,
    private val timeMs: Int = 700,
) : AutoCloseable {
    private val lock = Mutex()
    private var engine: ChessEngine? = null

    /** The evaluation of [position]; a mate or a draw on the board needs no engine. */
    suspend fun evaluate(position: Position): Exploration {
        val fen = position.toFen()
        when {
            // White's score when the game is over on the board: mated, or a draw.
            position.isCheckmate -> return Exploration(fen, if (position.sideToMove == Side.WHITE) MATED else MATING, emptyList(), 0, over = true)
            position.isStalemate || position.hasInsufficientMaterial ->
                return Exploration(fen, Score.Centipawns(0), emptyList(), 0, over = true)
        }
        return lock.withLock {
            val e = engine ?: engines.start().also { engine = it }
            val result = e.search(
                SearchRequest(
                    startFen = fen,
                    moves = emptyList(),
                    limits = SearchLimits(depth = depth, moveTimeMs = timeMs),
                    options = EngineSettings.analysis(multiPv = 1),
                ),
            )
            val score = result.score?.let { if (position.sideToMove == Side.WHITE) it else it.negate() }
            Exploration(fen, score, result.best?.moves ?: listOfNotNull(result.bestMove), result.depth)
        }
    }

    override fun close() {
        engine?.close()
        engine = null
    }

    private companion object {
        /** White is mated / Black is mated, seen from White. */
        val MATED: Score = Score.Mate(-1)
        val MATING: Score = Score.Mate(1)
    }
}
