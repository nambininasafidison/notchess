package app.chesscoach.core.engine

import app.chesscoach.core.Move
import app.chesscoach.core.PieceType
import app.chesscoach.core.Position
import app.chesscoach.core.Side
import app.chesscoach.core.coach.Score

/**
 * A tiny "engine" for tests: it counts material over two half-moves
 * and sees mates in one. Enough for a hanging queen to be a blunder.
 */
object MaterialEngine {
    private fun value(type: PieceType) = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 300
        PieceType.BISHOP -> 300
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 0
    }

    private fun material(position: Position, side: Side): Int {
        var total = 0
        for (sq in 0 until 64) {
            val piece = position.pieceAt(sq) ?: continue
            total += if (piece.side == side) value(piece.type) else -value(piece.type)
        }
        return total
    }

    /** Score of [move] for the side to move in [position]. */
    fun scoreOf(position: Position, move: Move): Int {
        val us = position.sideToMove
        val next = position.play(move)
        if (next.isCheckmate) return MATE
        if (next.legalMoves.isEmpty()) return 0
        // The opponent's best reply: a capture, or nothing.
        var worst = material(next, us)
        for (reply in next.legalMoves) {
            val after = next.play(reply)
            if (after.isCheckmate) return -MATE
            worst = minOf(worst, material(after, us))
        }
        return worst
    }

    fun analyse(position: Position, multiPv: Int): SearchResult {
        val ranked = position.legalMoves
            .map { it to scoreOf(position, it) }
            .sortedWith(compareByDescending<Pair<Move, Int>> { it.second }.thenBy { it.first.uci })
            .take(multiPv)
        val lines = ranked.mapIndexed { i, (move, cp) ->
            val score = when (cp) {
                MATE -> Score.Mate(1)
                -MATE -> Score.Mate(-1)
                else -> Score.Centipawns(cp)
            }
            PvLine(i + 1, 12, score, listOf(move))
        }
        return SearchResult(ranked.firstOrNull()?.first, lines)
    }

    const val MATE = 100_000
}

/** This engine behind the coach's interface, with a search count. */
class MaterialChessEngine : ChessEngine {
    var searches = 0
        private set
    var closed = false
        private set

    override val name = "Material engine"

    override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult {
        searches++
        var position = request.startFen?.let(Position::fromFen) ?: Position.START
        for (uci in request.moves) position = position.playUci(uci) ?: error("illegal move $uci")
        val multiPv = request.options["MultiPV"]?.toInt() ?: 1
        return MaterialEngine.analyse(position, multiPv)
    }

    override suspend fun newGame() {}

    override fun close() {
        closed = true
    }
}
