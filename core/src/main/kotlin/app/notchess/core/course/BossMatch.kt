package app.notchess.core.course

import app.notchess.core.Side

/**
 * A match against a boss: [Curriculum.BOSS_WINS] wins out of [Curriculum.BOSS_GAMES] games,
 * which may be days apart. A draw is a game without a win. Once too many games are missed to
 * reach the wins needed, the match is lost and the next game starts a new one. The player
 * takes White in the first game, then the colours alternate.
 */
data class BossMatch(
    /** The player's score in each game of the match, in order: 1 a win, one half a draw, 0 a defeat. */
    val games: List<Double> = emptyList(),
) {
    val played: Int get() = games.size
    val wins: Int get() = games.count { it == 1.0 }

    /** Games that can still be missed; below zero, the match is lost. */
    val missesLeft: Int get() = Curriculum.BOSS_GAMES - Curriculum.BOSS_WINS - (played - wins)

    val isWon: Boolean get() = wins >= Curriculum.BOSS_WINS
    val isLost: Boolean get() = !isWon && missesLeft < 0

    /** Number of the next game, from 1. */
    val nextGame: Int get() = played + 1

    val nextSide: Side get() = if (played % 2 == 0) Side.WHITE else Side.BLACK

    /** The match after a game the player scored [score] in. */
    fun after(score: Double): BossMatch = BossMatch(games + score)

    fun encode(): String = games.joinToString("") { score -> SIGNS.entries.first { it.value == score }.key.toString() }

    companion object {
        private val SIGNS = mapOf('1' to 1.0, 'd' to 0.5, '0' to 0.0)

        /** Reads back a match in progress, or lost; null if it is unreadable. */
        fun decode(text: String): BossMatch? {
            val games = if ('/' in text) bestOfThree(text) else text.map { SIGNS[it] ?: return null }
            return games?.takeIf { it.isNotEmpty() }?.let(::BossMatch)?.takeIf { it.played <= Curriculum.BOSS_GAMES && !it.isWon }
        }

        /** The games of a match saved as "played/wins", as they were until 3.0.2: their order was not kept. */
        private fun bestOfThree(text: String): List<Double>? {
            val (played, wins) = text.split('/').map { it.toIntOrNull() ?: return null }.takeIf { it.size == 2 } ?: return null
            return if (played in 0..3 && wins in 0..played) List(played) { if (it < wins) 1.0 else 0.0 } else null
        }
    }
}
