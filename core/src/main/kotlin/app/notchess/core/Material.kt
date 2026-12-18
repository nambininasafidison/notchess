package app.notchess.core

/**
 * The material difference on the board, as chess sites show it next to each player: the
 * opponent's pieces a side is up (one per extra piece of that type, queens first), and the
 * points it leads by (pawn 1, knight and bishop 3, rook 5, queen 9). A promoted pawn counts
 * as the piece it became.
 */
data class Material(val whiteUp: List<PieceType>, val blackUp: List<PieceType>, val balance: Int) {
    /** The opponent's pieces [side] is up. */
    fun up(side: Side): List<PieceType> = if (side == Side.WHITE) whiteUp else blackUp

    /** The points [side] leads by, 0 when it does not lead. */
    fun lead(side: Side): Int = (if (side == Side.WHITE) balance else -balance).coerceAtLeast(0)

    companion object {
        val EVEN = Material(emptyList(), emptyList(), 0)

        private val ORDER = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)

        /** Points of a piece; the king has none. */
        fun value(type: PieceType): Int = when (type) {
            PieceType.PAWN -> 1
            PieceType.KNIGHT, PieceType.BISHOP -> 3
            PieceType.ROOK -> 5
            PieceType.QUEEN -> 9
            PieceType.KING -> 0
        }

        fun of(position: Position): Material {
            val white = IntArray(PieceType.entries.size)
            val black = IntArray(PieceType.entries.size)
            for (square in 0 until 64) {
                val piece = position.pieceAt(square) ?: continue
                if (piece.side == Side.WHITE) white[piece.type.ordinal]++ else black[piece.type.ordinal]++
            }
            val whiteUp = mutableListOf<PieceType>()
            val blackUp = mutableListOf<PieceType>()
            var balance = 0
            for (type in ORDER) {
                val diff = white[type.ordinal] - black[type.ordinal]
                repeat(diff.coerceAtLeast(0)) { whiteUp += type }
                repeat((-diff).coerceAtLeast(0)) { blackUp += type }
                balance += diff * value(type)
            }
            return Material(whiteUp, blackUp, balance)
        }
    }
}
