package app.chesscoach.core

/** A side: White or Black. */
enum class Side {
    WHITE, BLACK;

    val opposite: Side get() = if (this == WHITE) BLACK else WHITE
}

/**
 * Piece type, with its letter in English notation (FEN, UCI, PGN)
 * and in French notation (R, D, T, F, C).
 */
enum class PieceType(val letter: Char, val frenchLetter: Char) {
    PAWN('P', 'P'),
    KNIGHT('N', 'C'),
    BISHOP('B', 'F'),
    ROOK('R', 'T'),
    QUEEN('Q', 'D'),
    KING('K', 'R');

    companion object {
        fun fromLetter(c: Char): PieceType? = entries.firstOrNull { it.letter == c.uppercaseChar() }
    }
}

/** A piece: its type and side. Instances are shared (see [of]). */
class Piece private constructor(val type: PieceType, val side: Side) {
    val fenChar: Char get() = if (side == Side.WHITE) type.letter else type.letter.lowercaseChar()

    override fun toString(): String = fenChar.toString()

    companion object {
        private val ALL: Array<Piece> = Array(12) { i -> Piece(PieceType.entries[i % 6], Side.entries[i / 6]) }

        fun of(type: PieceType, side: Side): Piece = ALL[side.ordinal * 6 + type.ordinal]

        fun fromFen(c: Char): Piece? {
            val type = PieceType.fromLetter(c) ?: return null
            return of(type, if (c.isUpperCase()) Side.WHITE else Side.BLACK)
        }
    }
}

/**
 * Squares are numbered from 0 (a1) to 63 (h8): square = rank * 8 + file.
 */
object Squares {
    fun of(file: Int, rank: Int): Int = rank * 8 + file
    fun file(square: Int): Int = square and 7
    fun rank(square: Int): Int = square shr 3
    fun isLight(square: Int): Boolean = (file(square) + rank(square)) % 2 == 1
    fun onBoard(file: Int, rank: Int): Boolean = file in 0..7 && rank in 0..7

    fun name(square: Int): String = "${'a' + file(square)}${rank(square) + 1}"

    fun parse(name: String): Int {
        require(name.length == 2) { "Invalid square: $name" }
        val file = name[0] - 'a'
        val rank = name[1] - '1'
        require(onBoard(file, rank)) { "Invalid square: $name" }
        return of(file, rank)
    }
}

/** A move: from square, to square and optional promotion piece. */
data class Move(val from: Int, val to: Int, val promotion: PieceType? = null) {
    val uci: String
        get() = Squares.name(from) + Squares.name(to) + (promotion?.letter?.lowercaseChar()?.toString() ?: "")

    override fun toString(): String = uci

    companion object {
        fun fromUci(uci: String): Move {
            require(uci.length == 4 || uci.length == 5) { "Invalid UCI move: $uci" }
            val promotion = if (uci.length == 5) {
                PieceType.fromLetter(uci[4]) ?: throw IllegalArgumentException("Invalid promotion: $uci")
            } else {
                null
            }
            return Move(Squares.parse(uci.substring(0, 2)), Squares.parse(uci.substring(2, 4)), promotion)
        }
    }
}

/** Notation used to display moves. */
enum class Notation { ENGLISH, FRENCH }
