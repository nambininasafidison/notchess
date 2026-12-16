package app.chesscoach.core

/** Issue d'une partie. */
enum class Outcome {
    WHITE_WINS, BLACK_WINS, DRAW;

    companion object {
        fun winner(side: Side): Outcome = if (side == Side.WHITE) WHITE_WINS else BLACK_WINS
    }
}

/** Raison de la fin de partie. */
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
    /** « 1-0 », « 0-1 » ou « 1/2-1/2 », comme en PGN. */
    val pgnResult: String
        get() = when (outcome) {
            Outcome.WHITE_WINS -> "1-0"
            Outcome.BLACK_WINS -> "0-1"
            Outcome.DRAW -> "1/2-1/2"
        }

    /** Score du point de vue d'un camp : 1, 0,5 ou 0. */
    fun scoreFor(side: Side): Double = when (outcome) {
        Outcome.DRAW -> 0.5
        Outcome.WHITE_WINS -> if (side == Side.WHITE) 1.0 else 0.0
        Outcome.BLACK_WINS -> if (side == Side.BLACK) 1.0 else 0.0
    }
}

/** Un demi-coup joué, avec la position avant et après. */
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
 * Une partie : suite de coups depuis une position initiale, avec annulation
 * et détection automatique des fins de partie (mat, pat, répétition, 50 coups,
 * matériel insuffisant).
 */
class Game(val initialPosition: Position = Position.START) {
    private val history = ArrayList<PlayedMove>()
    private var manualResult: GameResult? = null

    val moves: List<PlayedMove> get() = history

    val position: Position get() = history.lastOrNull()?.after ?: initialPosition

    val sideToMove: Side get() = position.sideToMove

    val lastMove: PlayedMove? get() = history.lastOrNull()

    /** Résultat si la partie est terminée, sinon null. */
    val result: GameResult?
        get() = manualResult ?: automaticResult()

    val isOver: Boolean get() = result != null

    /** Joue un coup s'il est légal et si la partie n'est pas finie. */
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

    /** Annule le dernier demi-coup (et un éventuel abandon). */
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
        // Si l'adversaire ne peut pas mater, la chute du drapeau donne nulle.
        manualResult = if (position.hasInsufficientMaterial) {
            GameResult(Outcome.DRAW, EndReason.TIMEOUT)
        } else {
            GameResult(Outcome.winner(side.opposite), EndReason.TIMEOUT)
        }
    }

    /** Coups au format UCI depuis la position initiale (pour le moteur). */
    fun uciMoves(): List<String> = history.map { it.move.uci }

    /** Export PGN minimal. */
    fun toPgn(tags: Map<String, String> = emptyMap()): String {
        val sb = StringBuilder()
        val allTags = LinkedHashMap<String, String>()
        allTags["Event"] = "Chess Coach"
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
        // Seules les positions depuis le dernier coup irréversible peuvent se répéter.
        for (i in history.indices.reversed()) {
            val pm = history[i]
            if (pm.after.repetitionKey == key) count++
            if (pm.after.halfmoveClock == 0) return count
        }
        if (initialPosition.repetitionKey == key) count++
        return count
    }

    companion object {
        /** Construit une partie à partir d'une suite de coups SAN ou UCI séparés par des espaces. */
        fun fromMoves(moves: String, start: Position = Position.START): Game {
            val game = Game(start)
            for (token in moves.trim().split(Regex("\\s+"))) {
                if (token.isEmpty() || token.matches(Regex("\\d+\\.+"))) continue
                val clean = token.replace(Regex("^\\d+\\.+"), "")
                if (clean.isEmpty()) continue
                val ok = game.playSan(clean) || game.playUci(clean)
                require(ok) { "Coup illégal ou inconnu : $token" }
            }
            return game
        }
    }
}
