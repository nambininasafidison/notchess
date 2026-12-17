package app.notchess.core.course

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.Score
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.SearchLimits
import app.notchess.core.engine.SearchRequest

/**
 * Repertoire lines: is a move off the line still sound? Then the coach says "good,
 * but your repertoire plays X" instead of "wrong".
 */
object RepertoireJudge {
    /** How much worse than the best move a sound move may be (centipawns). */
    const val MARGIN = 60

    private val limits = SearchLimits(depth = 12, moveTimeMs = 800)

    /** True if [move] in [position] is within [MARGIN] of the engine's best move. */
    suspend fun isSound(engine: ChessEngine, position: Position, move: Move): Boolean {
        val after = position.play(move)
        if (after.isCheckmate) return true
        if (after.legalMoves.isEmpty()) return false
        val best = value(engine.search(SearchRequest(position.toFen(), emptyList(), limits, EngineSettings.analysis())).score)
        val played = -value(engine.search(SearchRequest(after.toFen(), emptyList(), limits, EngineSettings.analysis())).score)
        return played >= best - MARGIN
    }

    /** Centipawns for the side to move; a mate counts as a huge value. */
    private fun value(score: Score?): Int = when (score) {
        null -> 0
        is Score.Centipawns -> score.value
        is Score.Mate -> if (score.moves > 0) 100_000 - score.moves else -100_000 - score.moves
    }
}
