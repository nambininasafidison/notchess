package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.PieceType
import app.chesscoach.core.Position
import app.chesscoach.core.Side

/**
 * The brilliant move (!!): a real sacrifice that Stockfish approves.
 *
 * All of the following are required:
 * - the best move, or nearly (less than 2 points of winning chances lost);
 * - a sacrifice: in the opponent's best line, the player loses at least 2 points of material
 *   (a piece for a pawn, the exchange…), not just a gambit pawn;
 * - a choice: another good move did not lose that material (otherwise the loss was forced);
 * - a sound position afterwards, and not already won without the sacrifice
 *   (unless the sacrifice leads to mate).
 */
object Brilliance {
    /** Minimum material loss to count as a sacrifice (in pawns). */
    const val MIN_SACRIFICE = 2

    /** Longest line analysed (moves of both sides). */
    private const val MAX_PLIES = 10

    /**
     * @param before position before the player's move.
     * @param scoreBefore evaluation before the move, from the player's point of view.
     * @param reply opponent's best line after the move (the engine's principal variation).
     * @param alternatives other engine lines in the starting position, each one
     *   starting with a player move other than the one played.
     */
    fun isBrilliant(
        before: Position,
        judgement: MoveJudgement,
        scoreBefore: Score,
        reply: List<Move>,
        alternatives: List<List<Move>>,
    ): Boolean {
        if (judgement.quality != MoveQuality.BEST && judgement.quality != MoveQuality.EXCELLENT) return false
        if (before.legalMoves.size < 2) return false
        val matingAttack = scoreBefore is Score.Mate && scoreBefore.moves > 0
        if (!matingAttack && judgement.winBefore >= 90.0) return false
        if (judgement.winAfter < 45.0) return false
        if (materialLoss(before, listOf(judgement.played) + reply) < MIN_SACRIFICE) return false
        // If the other moves lost that material too, it was not a choice.
        val others = alternatives.filter { it.isNotEmpty() && it.first() != judgement.played }
        return others.isEmpty() || others.any { materialLoss(before, it) < MIN_SACRIFICE }
    }

    /**
     * Material lost by the side to move in [start] when playing [line] (its move, then the
     * reply, etc.), measured once the position calms down: after two moves without a capture,
     * or at the end of the line, always stopping after an opponent move. Negative if it gains.
     */
    fun materialLoss(start: Position, line: List<Move>): Int {
        val side = start.sideToMove
        var moves = line.take(MAX_PLIES)
        if (moves.size % 2 == 1) moves = moves.dropLast(1)
        var position = start
        var calm = 1
        for (move in moves) {
            if (!position.isLegal(move)) break
            val capture = position.isCapture(move)
            position = position.play(move)
            if (capture) {
                calm = 1
            } else {
                calm--
                if (calm < 0) break
            }
        }
        return balance(start, side) - balance(position, side)
    }

    /** Material of [side] minus the opponent's (pawn 1, knight and bishop 3, rook 5, queen 9). */
    fun balance(position: Position, side: Side): Int {
        var total = 0
        for (square in 0 until 64) {
            val piece = position.pieceAt(square) ?: continue
            val value = when (piece.type) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                PieceType.KING -> 0
            }
            total += if (piece.side == side) value else -value
        }
        return total
    }
}
