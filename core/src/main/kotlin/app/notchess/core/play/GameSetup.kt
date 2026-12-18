package app.notchess.core.play

import app.notchess.core.Side
import app.notchess.core.online.TimeControl
import kotlin.random.Random

/** Which colour the player takes against Stockfish. */
enum class SideChoice(val key: String) {
    /** White and Black in turn, game after game. */
    ALTERNATE("alternate"),
    WHITE("white"),
    BLACK("black"),
    RANDOM("random");

    /** The colour for the next game; [alternate] is the colour in turn. */
    fun pick(alternate: Side, random: Random = Random.Default): Side = when (this) {
        ALTERNATE -> alternate
        WHITE -> Side.WHITE
        BLACK -> Side.BLACK
        RANDOM -> if (random.nextBoolean()) Side.WHITE else Side.BLACK
    }

    companion object {
        fun fromKey(key: String?): SideChoice = entries.firstOrNull { it.key == key } ?: ALTERNATE
    }
}

/**
 * How the next game against Stockfish is set up from the Play tab: its clock (none by
 * default), the player's colour, and Stockfish's strength (null: matched to the player).
 */
data class GameSetup(
    val clock: TimeControl? = null,
    val side: SideChoice = SideChoice.ALTERNATE,
    val level: Int? = null,
) {
    fun encode(): String = listOf(clock?.label ?: "-", side.key, level?.toString() ?: "-").joinToString(";")

    companion object {
        fun decode(text: String?): GameSetup {
            val parts = text?.split(';') ?: return GameSetup()
            return GameSetup(
                clock = TimeControl.parse(parts.getOrNull(0)),
                side = SideChoice.fromKey(parts.getOrNull(1)),
                level = parts.getOrNull(2)?.toIntOrNull(),
            )
        }
    }
}
