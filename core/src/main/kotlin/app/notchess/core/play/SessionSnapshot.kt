package app.notchess.core.play

import app.notchess.core.Side
import app.notchess.core.online.TimeControl

/**
 * A game in progress, as plain text that is easy to save, so it can be resumed
 * after the app is closed.
 */
data class SessionSnapshot(
    val config: GameConfig,
    val moves: List<String>,
    val aids: Int,
    /** Both players' time when the game was saved (games with a clock). */
    val clock: ClockState? = null,
) {
    fun encode(): String = buildString {
        appendLine(VERSION)
        appendLine("side=${if (config.playerSide == Side.WHITE) "w" else "b"}")
        appendLine("elo=${config.opponentElo}")
        config.startFen?.let { appendLine("fen=$it") }
        appendLine("moves=${moves.joinToString(" ")}")
        appendLine("aids=$aids")
        config.timeControl?.let { appendLine("clock=${it.label}") }
        clock?.let {
            appendLine("white_ms=${it.whiteMs}")
            appendLine("black_ms=${it.blackMs}")
        }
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
                val control = TimeControl.parse(values["clock"])
                val config = GameConfig(
                    playerSide = if (values.getValue("side") == "w") Side.WHITE else Side.BLACK,
                    opponentElo = values.getValue("elo").toInt(),
                    startFen = values["fen"]?.takeIf { it.isNotBlank() },
                    timeControl = control,
                )
                val moves = values["moves"].orEmpty().split(' ').filter { it.isNotBlank() }
                val white = values["white_ms"]?.toLongOrNull()
                val black = values["black_ms"]?.toLongOrNull()
                val clock = if (control != null && white != null && black != null) ClockState(control, white, black, null, 0) else null
                SessionSnapshot(config, moves, values["aids"]?.toInt() ?: 0, clock)
            }.getOrNull()
        }
    }
}
