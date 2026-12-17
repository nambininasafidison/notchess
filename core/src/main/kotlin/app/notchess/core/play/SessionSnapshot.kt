package app.notchess.core.play

import app.notchess.core.Side

/**
 * A game in progress, as plain text that is easy to save, so it can be resumed
 * after the app is closed.
 */
data class SessionSnapshot(
    val config: GameConfig,
    val moves: List<String>,
    val aids: Int,
) {
    fun encode(): String = buildString {
        appendLine(VERSION)
        appendLine("side=${if (config.playerSide == Side.WHITE) "w" else "b"}")
        appendLine("elo=${config.opponentElo}")
        config.startFen?.let { appendLine("fen=$it") }
        appendLine("moves=${moves.joinToString(" ")}")
        appendLine("aids=$aids")
    }

    companion object {
        private const val VERSION = "partie-v1"

        /** Reads a save back; null if it is unreadable. Lines of older saves (coach, judged moves) are ignored. */
        fun decode(text: String?): SessionSnapshot? {
            if (text.isNullOrBlank()) return null
            val lines = text.lines()
            if (lines.firstOrNull() != VERSION) return null
            val values = lines.drop(1).filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            return runCatching {
                val config = GameConfig(
                    playerSide = if (values.getValue("side") == "w") Side.WHITE else Side.BLACK,
                    opponentElo = values.getValue("elo").toInt(),
                    startFen = values["fen"]?.takeIf { it.isNotBlank() },
                )
                val moves = values["moves"].orEmpty().split(' ').filter { it.isNotBlank() }
                SessionSnapshot(config, moves, values["aids"]?.toInt() ?: 0)
            }.getOrNull()
        }
    }
}
