package app.chesscoach.core

import kotlin.math.abs

/**
 * Immutable chess position: piece placement, side to move, castling rights,
 * en passant square and counters. [play] returns a new position.
 */
class Position private constructor(
    private val board: Array<Piece?>,
    val sideToMove: Side,
    /** Bits: 1 = white kingside, 2 = white queenside, 4 = black kingside, 8 = black queenside. */
    val castlingRights: Int,
    /** En passant square, or -1. */
    val enPassantSquare: Int,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    fun pieceAt(square: Int): Piece? = board[square]

    fun pieceAt(name: String): Piece? = board[Squares.parse(name)]

    fun kingSquare(side: Side): Int {
        val king = Piece.of(PieceType.KING, side)
        for (sq in 0 until 64) if (board[sq] === king) return sq
        return -1
    }

    val inCheck: Boolean by lazy {
        val king = kingSquare(sideToMove)
        king >= 0 && isAttacked(board, king, sideToMove.opposite)
    }

    /** All legal moves of the side to move. */
    val legalMoves: List<Move> by lazy { generateLegalMoves() }

    val isCheckmate: Boolean get() = inCheck && legalMoves.isEmpty()
    val isStalemate: Boolean get() = !inCheck && legalMoves.isEmpty()

    fun legalMovesFrom(square: Int): List<Move> = legalMoves.filter { it.from == square }

    fun isLegal(move: Move): Boolean = move in legalMoves

    /** True if the square is attacked by [by]. */
    fun isSquareAttacked(square: Int, by: Side): Boolean = isAttacked(board, square, by)

    fun isCapture(move: Move): Boolean = capturedPiece(move) != null

    /** The piece captured by this move (en passant included), or null. */
    fun capturedPiece(move: Move): Piece? {
        board[move.to]?.let { return it }
        val piece = board[move.from] ?: return null
        if (piece.type == PieceType.PAWN && move.to == enPassantSquare && Squares.file(move.from) != Squares.file(move.to)) {
            return Piece.of(PieceType.PAWN, piece.side.opposite)
        }
        return null
    }

    fun isCastling(move: Move): Boolean {
        val piece = board[move.from] ?: return false
        return piece.type == PieceType.KING && abs(Squares.file(move.to) - Squares.file(move.from)) == 2
    }

    /** True if this pawn move must specify a promotion piece. */
    fun needsPromotion(from: Int, to: Int): Boolean {
        val piece = board[from] ?: return false
        if (piece.type != PieceType.PAWN) return false
        val lastRank = if (piece.side == Side.WHITE) 7 else 0
        return Squares.rank(to) == lastRank
    }

    /** Plays a move assumed to be legal and returns the new position. */
    fun play(move: Move): Position {
        val piece = requireNotNull(board[move.from]) { "No piece on ${Squares.name(move.from)}" }
        val next = board.copyOf()
        val captured = capturedPiece(move)
        applyMove(next, move)

        var rights = castlingRights
        if (piece.type == PieceType.KING) {
            rights = rights and if (piece.side == Side.WHITE) 0b1100 else 0b0011
        }
        rights = rights and ROOK_RIGHTS_MASK[move.from] and ROOK_RIGHTS_MASK[move.to]

        var ep = -1
        if (piece.type == PieceType.PAWN && abs(move.to - move.from) == 16) {
            val middle = (move.from + move.to) / 2
            val enemyPawn = Piece.of(PieceType.PAWN, piece.side.opposite)
            val file = Squares.file(move.to)
            val leftHas = file > 0 && next[move.to - 1] === enemyPawn
            val rightHas = file < 7 && next[move.to + 1] === enemyPawn
            if (leftHas || rightHas) ep = middle
        }

        val halfmove = if (piece.type == PieceType.PAWN || captured != null) 0 else halfmoveClock + 1
        val fullmove = if (sideToMove == Side.BLACK) fullmoveNumber + 1 else fullmoveNumber
        return Position(next, sideToMove.opposite, rights, ep, halfmove, fullmove)
    }

    /** Plays a move from its UCI notation (e.g. "e2e4", "e7e8q") if it is legal. */
    fun playUci(uci: String): Position? {
        val move = runCatching { Move.fromUci(uci) }.getOrNull() ?: return null
        return if (isLegal(move)) play(move) else null
    }

    /** Not enough material to mate (king vs king, king and minor piece, same-colored bishops). */
    val hasInsufficientMaterial: Boolean
        get() {
            var minorCount = 0
            var knights = 0
            var lightBishops = 0
            var darkBishops = 0
            for (sq in 0 until 64) {
                val p = board[sq] ?: continue
                when (p.type) {
                    PieceType.KING -> Unit
                    PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                    PieceType.KNIGHT -> { knights++; minorCount++ }
                    PieceType.BISHOP -> {
                        minorCount++
                        if (Squares.isLight(sq)) lightBishops++ else darkBishops++
                    }
                }
            }
            if (minorCount <= 1) return true
            return knights == 0 && (lightBishops == 0 || darkBishops == 0)
        }

    /**
     * Identity key for the threefold repetition rule: placement, side to move, castling,
     * and the en passant square only if an en passant capture is actually playable.
     */
    val repetitionKey: String by lazy {
        val fields = toFen().split(' ')
        val epPlayable = enPassantSquare >= 0 && legalMoves.any {
            it.to == enPassantSquare && board[it.from]?.type == PieceType.PAWN
        }
        "${fields[0]} ${fields[1]} ${fields[2]} ${if (epPlayable) fields[3] else "-"}"
    }

    // ---------------------------------------------------------------- FEN

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = board[Squares.of(file, rank)]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(if (sideToMove == Side.WHITE) " w " else " b ")
        if (castlingRights == 0) {
            sb.append('-')
        } else {
            if (castlingRights and WK != 0) sb.append('K')
            if (castlingRights and WQ != 0) sb.append('Q')
            if (castlingRights and BK != 0) sb.append('k')
            if (castlingRights and BQ != 0) sb.append('q')
        }
        sb.append(' ').append(if (enPassantSquare >= 0) Squares.name(enPassantSquare) else "-")
        sb.append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber)
        return sb.toString()
    }

    override fun toString(): String = toFen()

    override fun equals(other: Any?): Boolean = other is Position && other.toFen() == toFen()

    override fun hashCode(): Int = toFen().hashCode()

    // ---------------------------------------------------------------- SAN

    /** Short algebraic notation of the move (e.g. "Cf3" in French, "Nf3" in English). */
    fun toSan(move: Move, notation: Notation = Notation.ENGLISH): String {
        val piece = requireNotNull(board[move.from]) { "No piece on ${Squares.name(move.from)}" }
        val sb = StringBuilder()
        if (isCastling(move)) {
            sb.append(if (Squares.file(move.to) == 6) "O-O" else "O-O-O")
        } else if (piece.type == PieceType.PAWN) {
            if (isCapture(move)) sb.append('a' + Squares.file(move.from)).append('x')
            sb.append(Squares.name(move.to))
            move.promotion?.let { sb.append('=').append(letterOf(it, notation)) }
        } else {
            sb.append(letterOf(piece.type, notation))
            val rivals = legalMoves.filter {
                it.to == move.to && it.from != move.from && board[it.from] === piece
            }
            if (rivals.isNotEmpty()) {
                val sameFile = rivals.any { Squares.file(it.from) == Squares.file(move.from) }
                val sameRank = rivals.any { Squares.rank(it.from) == Squares.rank(move.from) }
                when {
                    !sameFile -> sb.append('a' + Squares.file(move.from))
                    !sameRank -> sb.append('1' + Squares.rank(move.from))
                    else -> sb.append(Squares.name(move.from))
                }
            }
            if (isCapture(move)) sb.append('x')
            sb.append(Squares.name(move.to))
        }
        val after = play(move)
        if (after.inCheck) sb.append(if (after.legalMoves.isEmpty()) '#' else '+')
        return sb.toString()
    }

    /**
     * Parses a move in short algebraic notation (English or French, per [notation]).
     * Tolerates annotations (+, #, !, ?), "0-0", promotion without "=" and
     * superfluous disambiguation. Returns null if the move is illegal or ambiguous.
     */
    fun parseSan(san: String, notation: Notation = Notation.ENGLISH): Move? {
        var s = san.trim().replace("e.p.", "").trimEnd('+', '#', '!', '?', ' ')
        if (s.isEmpty()) return null
        val castle = s.replace('0', 'O')
        if (castle == "O-O" || castle == "O-O-O") {
            val toFile = if (castle == "O-O") 6 else 2
            return legalMoves.firstOrNull { isCastling(it) && Squares.file(it.to) == toFile }
        }

        var promotion: PieceType? = null
        val eq = s.indexOf('=')
        if (eq >= 0) {
            if (eq + 1 >= s.length) return null
            promotion = pieceFromLetter(s[eq + 1], notation) ?: return null
            s = s.substring(0, eq)
        } else if (s.length >= 3 && s.last().isUpperCase() && s[s.length - 2].isDigit()) {
            promotion = pieceFromLetter(s.last(), notation) ?: return null
            s = s.dropLast(1)
        }

        var type = PieceType.PAWN
        if (s.first().isUpperCase()) {
            type = pieceFromLetter(s.first(), notation) ?: return null
            s = s.substring(1)
        }
        s = s.filter { it != 'x' && it != ':' && it != '-' }
        if (s.length < 2) return null
        val target = runCatching { Squares.parse(s.takeLast(2)) }.getOrNull() ?: return null
        val hint = s.dropLast(2)
        var fileHint = -1
        var rankHint = -1
        for (c in hint) {
            when (c) {
                in 'a'..'h' -> fileHint = c - 'a'
                in '1'..'8' -> rankHint = c - '1'
                else -> return null
            }
        }

        val candidates = legalMoves.filter { m ->
            val p = board[m.from]
            p != null && p.type == type && m.to == target && !isCastling(m) &&
                (fileHint < 0 || Squares.file(m.from) == fileHint) &&
                (rankHint < 0 || Squares.rank(m.from) == rankHint) &&
                (m.promotion == promotion || (promotion == null && m.promotion == PieceType.QUEEN))
        }
        return candidates.singleOrNull()
    }

    // ---------------------------------------------------------------- move generation

    private fun generateLegalMoves(): List<Move> {
        val pseudo = ArrayList<Move>(48)
        generatePseudoMoves(pseudo)
        val legal = ArrayList<Move>(pseudo.size)
        val us = sideToMove
        val king = Piece.of(PieceType.KING, us)
        val scratch = arrayOfNulls<Piece>(64)
        for (m in pseudo) {
            board.copyInto(scratch)
            applyMove(scratch, m)
            val kingSq = if (board[m.from] === king) m.to else kingSquareIn(scratch, king)
            if (kingSq < 0 || !isAttacked(scratch, kingSq, us.opposite)) legal.add(m)
        }
        return legal
    }

    private fun generatePseudoMoves(out: MutableList<Move>) {
        val us = sideToMove
        for (from in 0 until 64) {
            val p = board[from] ?: continue
            if (p.side != us) continue
            when (p.type) {
                PieceType.PAWN -> pawnMoves(from, us, out)
                PieceType.KNIGHT -> stepMoves(from, us, KNIGHT_STEPS, out)
                PieceType.BISHOP -> slideMoves(from, us, BISHOP_DIRS, out)
                PieceType.ROOK -> slideMoves(from, us, ROOK_DIRS, out)
                PieceType.QUEEN -> { slideMoves(from, us, BISHOP_DIRS, out); slideMoves(from, us, ROOK_DIRS, out) }
                PieceType.KING -> { stepMoves(from, us, KING_STEPS, out); castlingMoves(from, us, out) }
            }
        }
    }

    private fun pawnMoves(from: Int, us: Side, out: MutableList<Move>) {
        val dir = if (us == Side.WHITE) 1 else -1
        val startRank = if (us == Side.WHITE) 1 else 6
        val lastRank = if (us == Side.WHITE) 7 else 0
        val file = Squares.file(from)
        val rank = Squares.rank(from)
        val r1 = rank + dir
        if (r1 !in 0..7) return

        fun add(to: Int) {
            if (Squares.rank(to) == lastRank) {
                for (promo in PROMOTIONS) out.add(Move(from, to, promo))
            } else {
                out.add(Move(from, to))
            }
        }

        val one = Squares.of(file, r1)
        if (board[one] == null) {
            add(one)
            if (rank == startRank) {
                val two = Squares.of(file, rank + 2 * dir)
                if (board[two] == null) out.add(Move(from, two))
            }
        }
        for (df in intArrayOf(-1, 1)) {
            val f = file + df
            if (f !in 0..7) continue
            val to = Squares.of(f, r1)
            val target = board[to]
            if (target != null && target.side != us) {
                add(to)
            } else if (target == null && to == enPassantSquare) {
                out.add(Move(from, to))
            }
        }
    }

    private fun stepMoves(from: Int, us: Side, steps: Array<IntArray>, out: MutableList<Move>) {
        val file = Squares.file(from)
        val rank = Squares.rank(from)
        for (step in steps) {
            val f = file + step[0]
            val r = rank + step[1]
            if (!Squares.onBoard(f, r)) continue
            val to = Squares.of(f, r)
            val target = board[to]
            if (target == null || target.side != us) out.add(Move(from, to))
        }
    }

    private fun slideMoves(from: Int, us: Side, dirs: Array<IntArray>, out: MutableList<Move>) {
        val file = Squares.file(from)
        val rank = Squares.rank(from)
        for (d in dirs) {
            var f = file + d[0]
            var r = rank + d[1]
            while (Squares.onBoard(f, r)) {
                val to = Squares.of(f, r)
                val target = board[to]
                if (target == null) {
                    out.add(Move(from, to))
                } else {
                    if (target.side != us) out.add(Move(from, to))
                    break
                }
                f += d[0]
                r += d[1]
            }
        }
    }

    private fun castlingMoves(from: Int, us: Side, out: MutableList<Move>) {
        val home = if (us == Side.WHITE) 4 else 60
        if (from != home) return
        val them = us.opposite
        val rook = Piece.of(PieceType.ROOK, us)
        val kingSide = if (us == Side.WHITE) WK else BK
        val queenSide = if (us == Side.WHITE) WQ else BQ
        if (castlingRights and (kingSide or queenSide) == 0) return
        if (isAttacked(board, home, them)) return
        if (castlingRights and kingSide != 0 && board[home + 3] === rook &&
            board[home + 1] == null && board[home + 2] == null &&
            !isAttacked(board, home + 1, them) && !isAttacked(board, home + 2, them)
        ) {
            out.add(Move(home, home + 2))
        }
        if (castlingRights and queenSide != 0 && board[home - 4] === rook &&
            board[home - 1] == null && board[home - 2] == null && board[home - 3] == null &&
            !isAttacked(board, home - 1, them) && !isAttacked(board, home - 2, them)
        ) {
            out.add(Move(home, home - 2))
        }
    }

    companion object {
        const val WK = 1
        const val WQ = 2
        const val BK = 4
        const val BQ = 8

        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        val START: Position by lazy { fromFen(START_FEN) }

        private val PROMOTIONS = arrayOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
        private val KNIGHT_STEPS = arrayOf(
            intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
            intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2),
        )
        private val KING_STEPS = arrayOf(
            intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(0, 1), intArrayOf(-1, 1),
            intArrayOf(-1, 0), intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1),
        )
        private val ROOK_DIRS = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        private val BISHOP_DIRS = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))

        /** Castling rights kept when a piece leaves or reaches this square. */
        private val ROOK_RIGHTS_MASK = IntArray(64) { 0b1111 }.also {
            it[0] = 0b1111 and WQ.inv()
            it[7] = 0b1111 and WK.inv()
            it[56] = 0b1111 and BQ.inv()
            it[63] = 0b1111 and BK.inv()
        }

        /** Parses a full (6 fields) or short (4 fields) FEN. */
        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Incomplete FEN: $fen" }
            val board = arrayOfNulls<Piece>(64)
            val ranks = parts[0].split('/')
            require(ranks.size == 8) { "FEN: 8 ranks expected" }
            for ((i, row) in ranks.withIndex()) {
                val rank = 7 - i
                var file = 0
                for (c in row) {
                    if (c.isDigit()) {
                        file += c - '0'
                    } else {
                        require(file < 8) { "FEN: rank too long ($row)" }
                        board[Squares.of(file, rank)] = Piece.fromFen(c)
                            ?: throw IllegalArgumentException("FEN: unknown piece '$c'")
                        file++
                    }
                }
                require(file == 8) { "FEN: rank '$row' is not 8 squares" }
            }
            val side = when (parts[1]) {
                "w" -> Side.WHITE
                "b" -> Side.BLACK
                else -> throw IllegalArgumentException("FEN: invalid side to move '${parts[1]}'")
            }
            var rights = 0
            if (parts[2] != "-") {
                for (c in parts[2]) {
                    rights = rights or when (c) {
                        'K' -> WK
                        'Q' -> WQ
                        'k' -> BK
                        'q' -> BQ
                        else -> throw IllegalArgumentException("FEN: invalid castling '$c'")
                    }
                }
            }
            // Drop rights that do not match the position (king or rook missing).
            if (board[4] !== Piece.of(PieceType.KING, Side.WHITE)) rights = rights and (WK or WQ).inv()
            if (board[60] !== Piece.of(PieceType.KING, Side.BLACK)) rights = rights and (BK or BQ).inv()
            if (board[7] !== Piece.of(PieceType.ROOK, Side.WHITE)) rights = rights and WK.inv()
            if (board[0] !== Piece.of(PieceType.ROOK, Side.WHITE)) rights = rights and WQ.inv()
            if (board[63] !== Piece.of(PieceType.ROOK, Side.BLACK)) rights = rights and BK.inv()
            if (board[56] !== Piece.of(PieceType.ROOK, Side.BLACK)) rights = rights and BQ.inv()

            val ep = if (parts[3] == "-") -1 else Squares.parse(parts[3])
            val halfmove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullmove = parts.getOrNull(5)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            require(board.count { it === Piece.of(PieceType.KING, Side.WHITE) } == 1) { "FEN: exactly one white king required" }
            require(board.count { it === Piece.of(PieceType.KING, Side.BLACK) } == 1) { "FEN: exactly one black king required" }
            return Position(board, side, rights, ep, halfmove, fullmove)
        }

        fun letterOf(type: PieceType, notation: Notation): Char =
            if (notation == Notation.FRENCH) type.frenchLetter else type.letter

        private fun pieceFromLetter(c: Char, notation: Notation): PieceType? = when (notation) {
            Notation.ENGLISH -> PieceType.entries.firstOrNull { it != PieceType.PAWN && it.letter == c }
            Notation.FRENCH -> PieceType.entries.firstOrNull { it != PieceType.PAWN && it.frenchLetter == c }
        }

        private fun kingSquareIn(board: Array<Piece?>, king: Piece): Int {
            for (sq in 0 until 64) if (board[sq] === king) return sq
            return -1
        }

        /** Applies a move to a board array (castling, en passant and promotion included). */
        private fun applyMove(board: Array<Piece?>, move: Move) {
            val piece = board[move.from] ?: return
            val fromFile = Squares.file(move.from)
            val toFile = Squares.file(move.to)
            if (piece.type == PieceType.PAWN && fromFile != toFile && board[move.to] == null) {
                // En passant: the captured pawn is alongside, on the starting rank.
                board[Squares.of(toFile, Squares.rank(move.from))] = null
            }
            if (piece.type == PieceType.KING && abs(toFile - fromFile) == 2) {
                val rank = Squares.rank(move.from)
                val rookFrom = Squares.of(if (toFile == 6) 7 else 0, rank)
                val rookTo = Squares.of(if (toFile == 6) 5 else 3, rank)
                board[rookTo] = board[rookFrom]
                board[rookFrom] = null
            }
            board[move.to] = if (move.promotion != null) Piece.of(move.promotion, piece.side) else piece
            board[move.from] = null
        }

        private fun isAttacked(board: Array<Piece?>, square: Int, by: Side): Boolean {
            val file = Squares.file(square)
            val rank = Squares.rank(square)

            val pawnRank = if (by == Side.WHITE) rank - 1 else rank + 1
            if (pawnRank in 0..7) {
                val pawn = Piece.of(PieceType.PAWN, by)
                if (file > 0 && board[Squares.of(file - 1, pawnRank)] === pawn) return true
                if (file < 7 && board[Squares.of(file + 1, pawnRank)] === pawn) return true
            }
            val knight = Piece.of(PieceType.KNIGHT, by)
            for (s in KNIGHT_STEPS) {
                val f = file + s[0]
                val r = rank + s[1]
                if (Squares.onBoard(f, r) && board[Squares.of(f, r)] === knight) return true
            }
            val king = Piece.of(PieceType.KING, by)
            for (s in KING_STEPS) {
                val f = file + s[0]
                val r = rank + s[1]
                if (Squares.onBoard(f, r) && board[Squares.of(f, r)] === king) return true
            }
            val queen = Piece.of(PieceType.QUEEN, by)
            if (slideHits(board, file, rank, ROOK_DIRS, Piece.of(PieceType.ROOK, by), queen)) return true
            if (slideHits(board, file, rank, BISHOP_DIRS, Piece.of(PieceType.BISHOP, by), queen)) return true
            return false
        }

        private fun slideHits(board: Array<Piece?>, file: Int, rank: Int, dirs: Array<IntArray>, a: Piece, b: Piece): Boolean {
            for (d in dirs) {
                var f = file + d[0]
                var r = rank + d[1]
                while (Squares.onBoard(f, r)) {
                    val p = board[Squares.of(f, r)]
                    if (p != null) {
                        if (p === a || p === b) return true
                        break
                    }
                    f += d[0]
                    r += d[1]
                }
            }
            return false
        }
    }
}
