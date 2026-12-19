package app.notchess.core.play

import app.notchess.core.Move
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import kotlin.math.abs

/** How many moves the player may queue while the opponent thinks. */
enum class PremoveMode(val key: String, val limit: Int) {
    OFF("off", 0),
    SINGLE("single", 1),
    MULTIPLE("multiple", 8);

    companion object {
        fun fromKey(key: String?): PremoveMode = entries.firstOrNull { it.key == key } ?: SINGLE
    }
}

/**
 * Moves queued in advance ("premoves"), as on the chess sites: while the opponent
 * thinks, the player picks their next moves by the pieces' patterns (blockers and
 * checks are not known yet); each is played the moment the turn comes, if it is legal
 * then, and the whole queue is dropped otherwise. A pawn reaching the last rank
 * becomes a queen.
 */
object Premoves {
    /**
     * The board as the player sees it with [queue] played for [side]: their pieces
     * moved, the opponent's not (yet).
     */
    fun virtual(position: Position, side: Side, queue: List<Move>): Position {
        var board = position
        for (move in queue) {
            val turned = withTurn(board, side)
            if (turned.pieceAt(move.from)?.side != side) break
            board = turned.play(move)
        }
        return board
    }

    /** The squares [side]'s piece on [from] could premove to, in [virtual] (see [virtual]). */
    fun targets(virtual: Position, from: Int, side: Side, castlingRights: Int): Set<Int> {
        val piece = virtual.pieceAt(from)?.takeIf { it.side == side } ?: return emptySet()
        val file = Squares.file(from)
        val rank = Squares.rank(from)
        val found = HashSet<Int>()
        fun add(f: Int, r: Int) {
            if (f in 0..7 && r in 0..7 && (f != file || r != rank)) found += Squares.of(f, r)
        }
        when (piece.type) {
            PieceType.PAWN -> {
                val forward = if (side == Side.WHITE) 1 else -1
                val home = if (side == Side.WHITE) 1 else 6
                add(file, rank + forward)
                if (rank == home) add(file, rank + 2 * forward)
                add(file - 1, rank + forward)
                add(file + 1, rank + forward)
            }
            PieceType.KNIGHT -> for ((df, dr) in KNIGHT_JUMPS) add(file + df, rank + dr)
            PieceType.BISHOP -> for (f in 0..7) for (r in 0..7) if (abs(f - file) == abs(r - rank)) add(f, r)
            PieceType.ROOK -> for (f in 0..7) for (r in 0..7) if (f == file || r == rank) add(f, r)
            PieceType.QUEEN -> for (f in 0..7) for (r in 0..7) if (f == file || r == rank || abs(f - file) == abs(r - rank)) add(f, r)
            PieceType.KING -> {
                for (df in -1..1) for (dr in -1..1) add(file + df, rank + dr)
                val homeRank = if (side == Side.WHITE) 0 else 7
                if (from == Squares.of(4, homeRank)) {
                    val (kingside, queenside) = if (side == Side.WHITE) 1 to 2 else 4 to 8
                    val rook = { f: Int -> virtual.pieceAt(Squares.of(f, homeRank)).let { it?.type == PieceType.ROOK && it.side == side } }
                    if (castlingRights and kingside != 0 && rook(7)) add(6, homeRank)
                    if (castlingRights and queenside != 0 && rook(0)) add(2, homeRank)
                }
            }
        }
        return found
    }

    /** The premove from [from] to [to] (a queen if the pawn reaches the last rank). */
    fun move(virtual: Position, from: Int, to: Int): Move {
        val promotes = virtual.pieceAt(from)?.type == PieceType.PAWN && Squares.rank(to).let { it == 0 || it == 7 }
        return Move(from, to, if (promotes) PieceType.QUEEN else null)
    }

    /**
     * The first queued move if it is legal in [position] ([side] to move), with the rest
     * of the queue; null when it is not: the whole queue is dropped.
     */
    fun next(position: Position, side: Side, queue: List<Move>): Pair<Move, List<Move>>? {
        if (position.sideToMove != side) return null
        val first = queue.firstOrNull() ?: return null
        val legal = position.legalMoves.firstOrNull { it.from == first.from && it.to == first.to && (it.promotion == null || it.promotion == first.promotion) }
            ?: position.legalMoves.firstOrNull { it.from == first.from && it.to == first.to }
            ?: return null
        return legal to queue.drop(1)
    }

    /** [position] with [side] to move and no en passant square (premoves are pattern moves). */
    private fun withTurn(position: Position, side: Side): Position {
        if (position.sideToMove == side && position.enPassantSquare < 0) return position
        val fields = position.toFen().split(' ').toMutableList()
        fields[1] = if (side == Side.WHITE) "w" else "b"
        fields[3] = "-"
        return Position.fromFen(fields.joinToString(" "))
    }

    private val KNIGHT_JUMPS = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
}
