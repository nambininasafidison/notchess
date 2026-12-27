package app.notchess.core.course

import app.notchess.core.Side

/**
 * The player's games against a boss. It is beaten once [Curriculum.BOSS_WINS] of the last
 * [Curriculum.BOSS_GAMES] games are won, in any order; a draw is a game without a win. The
 * count never starts over: a game that was not won leaves it when newer ones push it out,
 * and the games may be days apart. The player takes White in the first game, then the
 * colours alternate.
 */
data class BossMatch(
    /** Games played against the boss so far. */
    val played: Int = 0,
    /** The games that count, oldest first: true for a win. */
    val recent: List<Boolean> = emptyList(),
) {
    /** Wins among the games that count. */
    val wins: Int get() = recent.count { it }

    val isWon: Boolean get() = wins >= Curriculum.BOSS_WINS

    val nextSide: Side get() = if (played % 2 == 0) Side.WHITE else Side.BLACK

    /** The match after a game the player scored [score] in (1 a win). */
    fun after(score: Double): BossMatch = BossMatch(played + 1, (recent + (score == 1.0)).takeLast(Curriculum.BOSS_GAMES))

    fun encode(): String = "$played:" + recent.joinToString("") { if (it) "1" else "0" }

    companion object {
        /** The match after games already played, their [scores] oldest first. */
        fun of(scores: List<Double>): BossMatch = scores.fold(BossMatch(), BossMatch::after)

        /** Reads a match in progress back; null if it is unreadable. */
        fun decode(text: String): BossMatch? {
            if ('/' in text) return decodeBestOfThree(text)
            val (played, recent) = text.split(':').takeIf { it.size == 2 } ?: return null
            val games = played.toIntOrNull() ?: return null
            if (recent.length != minOf(games, Curriculum.BOSS_GAMES) || recent.any { it != '0' && it != '1' }) return null
            return BossMatch(games, recent.map { it == '1' }).takeIf { !it.isWon }
        }

        /**
         * A match saved when two wins out of three beat a boss: "played/wins". The order of
         * the games is not known: the wins are taken as the latest, which keeps them longest.
         */
        private fun decodeBestOfThree(text: String): BossMatch? {
            val (played, wins) = text.split('/').map { it.toIntOrNull() ?: return null }.takeIf { it.size == 2 } ?: return null
            if (played !in 0..3 || wins !in 0..played) return null
            return BossMatch(played, List(played) { it >= played - wins })
        }
    }
}
