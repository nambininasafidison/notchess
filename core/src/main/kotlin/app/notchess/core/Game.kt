package app.notchess.core

/** Outcome of a game. */
enum class Outcome {
    WHITE_WINS, BLACK_WINS, DRAW;

    companion object {
        fun winner(side: Side): Outcome = if (side == Side.WHITE) WHITE_WINS else BLACK_WINS
    }
}

/** Why the game ended. */
enum class EndReason {
    CHECKMATE,
    STALEMATE,
    THREEFOLD_REPETITION,
    FIFTY_MOVES,
    INSUFFICIENT_MATERIAL,
    RESIGNATION,
    AGREEMENT,
    TIMEOUT,
}

data class GameResult(val outcome: Outcome, val reason: EndReason) {
    /** "1-0", "0-1" or "1/2-1/2", as in PGN. */
    val pgnResult: String
        get() = when (outcome) {
            Outcome.WHITE_WINS -> "1-0"
            Outcome.BLACK_WINS -> "0-1"
            Outcome.DRAW -> "1/2-1/2"
        }

    /** Score from one side's point of view: 1, 0.5 or 0. */
    fun scoreFor(side: Side): Double = when (outcome) {
        Outcome.DRAW -> 0.5
        Outcome.WHITE_WINS -> if (side == Side.WHITE) 1.0 else 0.0
        Outcome.BLACK_WINS -> if (side == Side.BLACK) 1.0 else 0.0
    }
}

/** A played half-move, with the position before and after. */
data class PlayedMove(
    val move: Move,
    val san: String,
    val before: Position,
    val after: Position,
) {
    val side: Side get() = before.sideToMove
    val moveNumber: Int get() = before.fullmoveNumber

    fun san(notation: Notation): String =
        if (notation == Notation.ENGLISH) san else before.toSan(move, notation)
}

/**
 * A game: a sequence of moves from an initial position, with undo and automatic
 * detection of game endings (checkmate, stalemate, repetition, 50 moves,
 * insufficient material).
 */
class Game(val initialPosition: Position = Position.START) {
    private val history = ArrayList<PlayedMove>()
    private var manualResult: GameResult? = null

    val moves: List<PlayedMove> get() = history

    val position: Position get() = history.lastOrNull()?.after ?: initialPosition

    val sideToMove: Side get() = position.sideToMove

    val lastMove: PlayedMove? get() = history.lastOrNull()

    /** Result if the game is over, otherwise null. */
    val result: GameResult?
        get() = manualResult ?: automaticResult()

    val isOver: Boolean get() = result != null

    /** Plays a move if it is legal and the game is not over. */
    fun play(move: Move): Boolean {
        if (isOver) return false
        val before = position
        if (!before.isLegal(move)) return false
        val san = before.toSan(move)
        history.add(PlayedMove(move, san, before, before.play(move)))
        return true
    }

    fun playSan(san: String, notation: Notation = Notation.ENGLISH): Boolean {
        val move = position.parseSan(san, notation) ?: return false
        return play(move)
    }

    fun playUci(uci: String): Boolean {
        val move = runCatching { Move.fromUci(uci) }.getOrNull() ?: return false
        return play(move)
    }

    /** Takes back the last half-move (and any resignation). */
    fun undo(): PlayedMove? {
        manualResult = null
        return if (history.isEmpty()) null else history.removeAt(history.size - 1)
    }

    fun resign(side: Side) {
        if (!isOver) manualResult = GameResult(Outcome.winner(side.opposite), EndReason.RESIGNATION)
    }

    fun agreeDraw() {
        if (!isOver) manualResult = GameResult(Outcome.DRAW, EndReason.AGREEMENT)
    }

    fun timeout(side: Side) {
        if (isOver) return
        // If the opponent cannot mate, a flag fall is a draw.
        manualResult = if (position.hasInsufficientMaterial || !canMate(position, side.opposite)) {
            GameResult(Outcome.DRAW, EndReason.TIMEOUT)
        } else {
            GameResult(Outcome.winner(side.opposite), EndReason.TIMEOUT)
        }
    }

    /** False when [side] has only its king, or its king and one knight or bishop: it cannot mate. */
    private fun canMate(position: Position, side: Side): Boolean {
        var minors = 0
        for (square in 0 until 64) {
            val piece = position.pieceAt(square) ?: continue
            if (piece.side != side) continue
            when (piece.type) {
                PieceType.KING -> Unit
                PieceType.KNIGHT, PieceType.BISHOP -> minors++
                else -> return true
            }
        }
        return minors >= 2
    }

    /** Moves in UCI format from the initial position (for the engine). */
    fun uciMoves(): List<String> = history.map { it.move.uci }

    /** Minimal PGN export. */
    fun toPgn(tags: Map<String, String> = emptyMap()): String {
        val sb = StringBuilder()
        val allTags = LinkedHashMap<String, String>()
        allTags["Event"] = "Notchess"
        allTags.putAll(tags)
        allTags["Result"] = result?.pgnResult ?: "*"
        if (initialPosition.toFen() != Position.START_FEN) {
            allTags["SetUp"] = "1"
            allTags["FEN"] = initialPosition.toFen()
        }
        for ((k, v) in allTags) sb.append('[').append(k).append(" \"").append(v.replace("\"", "'")).append("\"]\n")
        sb.append('\n')
        val body = StringBuilder()
        for ((i, pm) in history.withIndex()) {
            if (pm.side == Side.WHITE) {
                body.append(pm.moveNumber).append(". ")
            } else if (i == 0) {
                body.append(pm.moveNumber).append("... ")
            }
            body.append(pm.san).append(' ')
        }
        body.append(result?.pgnResult ?: "*")
        sb.append(body)
        return sb.toString()
    }

    private fun automaticResult(): GameResult? {
        val pos = position
        if (pos.legalMoves.isEmpty()) {
            return if (pos.inCheck) {
                GameResult(Outcome.winner(pos.sideToMove.opposite), EndReason.CHECKMATE)
            } else {
                GameResult(Outcome.DRAW, EndReason.STALEMATE)
            }
        }
        if (pos.hasInsufficientMaterial) return GameResult(Outcome.DRAW, EndReason.INSUFFICIENT_MATERIAL)
        if (pos.halfmoveClock >= 100) return GameResult(Outcome.DRAW, EndReason.FIFTY_MOVES)
        if (repetitionCount(pos) >= 3) return GameResult(Outcome.DRAW, EndReason.THREEFOLD_REPETITION)
        return null
    }

    private fun repetitionCount(pos: Position): Int {
        val key = pos.repetitionKey
        var count = 0
        // Only positions since the last irreversible move can repeat.
        for (i in history.indices.reversed()) {
            val pm = history[i]
            if (pm.after.repetitionKey == key) count++
            if (pm.after.halfmoveClock == 0) return count
        }
        if (initialPosition.repetitionKey == key) count++
        return count
    }

    companion object {
        /** Builds a game from space-separated SAN or UCI moves. */
        fun fromMoves(moves: String, start: Position = Position.START): Game {
            val game = Game(start)
            for (token in moves.trim().split(Regex("\\s+"))) {
                if (token.isEmpty() || token.matches(Regex("\\d+\\.+"))) continue
                val clean = token.replace(Regex("^\\d+\\.+"), "")
                if (clean.isEmpty()) continue
                val ok = game.playSan(clean) || game.playUci(clean)
                require(ok) { "Illegal or unknown move: $token" }
            }
            return game
        }
    }
}
