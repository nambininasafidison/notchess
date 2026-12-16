package app.chesscoach.core.uci

import app.chesscoach.core.Move
import app.chesscoach.core.coach.Score

/** Ligne « info » d'un moteur UCI. */
data class UciInfo(
    val depth: Int?,
    val multiPv: Int,
    val score: Score?,
    /** Vrai si le score n'est qu'une borne (lowerbound / upperbound). */
    val isBound: Boolean,
    val nodes: Long?,
    val pv: List<Move>,
)

/** Ligne « bestmove ». [move] est null si le moteur n'a aucun coup (mat ou pat). */
data class UciBestMove(val move: Move?, val ponder: Move?)

/** Lecture des réponses d'un moteur UCI et écriture des commandes. */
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
                // Ces mots-clés sont suivis de tout le reste de la ligne.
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

    /** Commande « position » pour une FEN de départ et des coups UCI. */
    fun positionCommand(startFen: String?, moves: List<String>): String {
        val base = if (startFen == null) "position startpos" else "position fen $startFen"
        return if (moves.isEmpty()) base else "$base moves ${moves.joinToString(" ")}"
    }
}
