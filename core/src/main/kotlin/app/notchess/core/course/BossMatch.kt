package app.notchess.core.course

import app.notchess.core.Side

/**
 * A boss match in progress: [Curriculum.BOSS_WINS] wins needed out of
 * [Curriculum.BOSS_GAMES] games. A draw is a game without a win. The player takes White
 * in the first game, then the colours alternate.
 */
data class BossMatch(val played: Int = 0, val wins: Int = 0) {
    val isWon: Boolean get() = wins >= Curriculum.BOSS_WINS

    /** Not enough games left to reach the wins needed. */
    val isLost: Boolean get() = !isWon && played - wins > Curriculum.BOSS_GAMES - Curriculum.BOSS_WINS

    val isOver: Boolean get() = isWon || isLost

    /** Number of the next game, from 1. */
    val nextGame: Int get() = played + 1

    val nextSide: Side get() = if (played % 2 == 0) Side.WHITE else Side.BLACK

    /** The match after a game the player scored [score] in (1 a win). */
    fun after(score: Double): BossMatch = BossMatch(played + 1, wins + if (score == 1.0) 1 else 0)

    fun encode(): String = "$played/$wins"

    companion object {
        fun decode(text: String): BossMatch? {
            val (played, wins) = text.split('/').takeIf { it.size == 2 } ?: return null
            val match = BossMatch(played.toIntOrNull() ?: return null, wins.toIntOrNull() ?: return null)
            return match.takeIf { it.played in 0..Curriculum.BOSS_GAMES && it.wins in 0..it.played && !it.isOver }
        }
    }
}
