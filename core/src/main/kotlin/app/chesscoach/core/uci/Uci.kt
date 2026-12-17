package app.chesscoach.core.uci

import app.chesscoach.core.Move
import app.chesscoach.core.coach.Score

/** An "info" line from a UCI engine. */
data class UciInfo(
    val depth: Int?,
    val multiPv: Int,
    val score: Score?,
    /** True if the score is only a bound (lowerbound / upperbound). */
    val isBound: Boolean,
    val nodes: Long?,
    val pv: List<Move>,
)

/** A "bestmove" line. [move] is null if the engine has no move (mate or stalemate). */
data class UciBestMove(val move: Move?, val ponder: Move?)

/** Parses UCI engine output and writes commands. */
object Uci {
    fun parseInfo(line: String): UciInfo? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.firstOrNull() != "info") return null
        var depth: Int? = null
        var multiPv = 1
        var score: Score? = null
        var bound = false
        var nodes: Long? = null
        var pv: List<Move> = emptyList()
        var i = 1
        while (i < tokens.size) {
            when (tokens[i]) {
                "depth" -> { depth = tokens.getOrNull(i + 1)?.toIntOrNull(); i += 2 }
                "multipv" -> { multiPv = tokens.getOrNull(i + 1)?.toIntOrNull() ?: 1; i += 2 }
                "nodes" -> { nodes = tokens.getOrNull(i + 1)?.toLongOrNull(); i += 2 }
                "score" -> {
                    val kind = tokens.getOrNull(i + 1)
                    val value = tokens.getOrNull(i + 2)?.toIntOrNull()
                    if (value != null) {
                        score = when (kind) {
                            "cp" -> Score.Centipawns(value)
                            "mate" -> Score.Mate(value)
                            else -> null
                        }
                    }
                    i += 3
                    if (tokens.getOrNull(i) == "lowerbound" || tokens.getOrNull(i) == "upperbound") {
                        bound = true
                        i++
                    }
                }
                "pv" -> {
                    pv = tokens.drop(i + 1).mapNotNull { runCatching { Move.fromUci(it) }.getOrNull() }
                    i = tokens.size
                }
                // These keywords are followed by the whole rest of the line.
                "string" -> i = tokens.size
                else -> i++
            }
        }
        return UciInfo(depth, multiPv, score, bound, nodes, pv)
    }

    fun parseBestMove(line: String): UciBestMove? {
        val tokens = line.trim().split(Regex("\\s+"))
        if (tokens.firstOrNull() != "bestmove") return null
        val move = tokens.getOrNull(1)?.let { runCatching { Move.fromUci(it) }.getOrNull() }
        val ponder = if (tokens.getOrNull(2) == "ponder") {
            tokens.getOrNull(3)?.let { runCatching { Move.fromUci(it) }.getOrNull() }
        } else {
            null
        }
        return UciBestMove(move, ponder)
    }

    /** The "position" command for a start FEN and UCI moves. */
    fun positionCommand(startFen: String?, moves: List<String>): String {
        val base = if (startFen == null) "position startpos" else "position fen $startFen"
        return if (moves.isEmpty()) base else "$base moves ${moves.joinToString(" ")}"
    }
}
