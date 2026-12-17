package app.chesscoach.core.play

import app.chesscoach.core.Side
import app.chesscoach.core.coach.MoveQuality

/**
 * Une partie en cours, sous une forme texte simple à sauvegarder, pour la reprendre
 * après la fermeture de l'app.
 */
data class SessionSnapshot(
    val config: GameConfig,
    val moves: List<String>,
    val aids: Int,
    val judged: Map<Int, JudgedMove>,
) {
    fun encode(): String = buildString {
        appendLine(VERSION)
        appendLine("side=${if (config.playerSide == Side.WHITE) "w" else "b"}")
        appendLine("elo=${config.opponentElo}")
        appendLine("coach=${if (config.coachEnabled) 1 else 0}")
        config.startFen?.let { appendLine("fen=$it") }
        appendLine("moves=${moves.joinToString(" ")}")
        appendLine("aids=$aids")
        appendLine(
            "judged=" + judged.entries.sortedBy { it.key }.joinToString(",") { (ply, j) ->
                "$ply:${j.quality.name}:${"%.2f".format(java.util.Locale.ROOT, j.accuracy)}"
            },
        )
    }

    companion object {
        private const val VERSION = "partie-v1"

        /** Relit une sauvegarde ; null si elle est illisible. */
        fun decode(text: String?): SessionSnapshot? {
            if (text.isNullOrBlank()) return null
            val lines = text.lines()
            if (lines.firstOrNull() != VERSION) return null
            val values = lines.drop(1).filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            return runCatching {
                val config = GameConfig(
                    playerSide = if (values.getValue("side") == "w") Side.WHITE else Side.BLACK,
                    opponentElo = values.getValue("elo").toInt(),
                    coachEnabled = values["coach"] != "0",
                    startFen = values["fen"]?.takeIf { it.isNotBlank() },
                )
                val moves = values["moves"].orEmpty().split(' ').filter { it.isNotBlank() }
                val judged = values["judged"].orEmpty().split(',').filter { it.isNotBlank() }.associate { entry ->
                    val (ply, quality, accuracy) = entry.split(':')
                    ply.toInt() to JudgedMove(MoveQuality.valueOf(quality), accuracy.toDouble())
                }
                SessionSnapshot(config, moves, values["aids"]?.toInt() ?: 0, judged)
            }.getOrNull()
        }
    }
}
