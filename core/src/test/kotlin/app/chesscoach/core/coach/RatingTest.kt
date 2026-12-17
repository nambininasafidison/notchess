package app.chesscoach.core.coach

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RatingTest {
    @Test
    fun kFactorSuitLeDebutEtLesSeries() {
        assertEquals(80, Elo.kFactor(0))
        assertEquals(40, Elo.kFactor(10))
        assertEquals(24, Elo.kFactor(30))
        assertEquals(24, Elo.kFactor(30, winStreak = 0))
        assertEquals(40, Elo.kFactor(30, winStreak = 1))
        assertEquals(80, Elo.kFactor(30, winStreak = 2))
        assertEquals(Elo.MAX_STREAK_K, Elo.kFactor(30, winStreak = 7))
        assertEquals(80, Elo.kFactor(0, winStreak = 1))
    }

    @Test
    fun adversaireReleveParLaSerie() {
        assertEquals(1259, AdaptiveOpponent.targetElo(1184))
        assertEquals(1359, AdaptiveOpponent.targetElo(1184, winStreak = 1))
        assertEquals(1759, AdaptiveOpponent.targetElo(1184, winStreak = 5))
        assertEquals(1759, AdaptiveOpponent.targetElo(1184, winStreak = 12))
        assertEquals(1459, Rating(elo = 1184, winStreak = 2).nextOpponent)
    }

    @Test
    fun serieRemiseAZeroSansVictoire() {
        val start = Rating(elo = 1000, ratedGames = 40, winStreak = 3)
        val win = start.after(opponent = 1375, score = 1.0)
        assertEquals(4, win.winStreak)
        assertEquals(41, win.ratedGames)
        assertTrue(win.elo > 1100, "une victoire en série contre +375 rapporte gros : ${win.elo}")
        assertEquals(0, start.after(1375, 0.5).winStreak)
        val loss = start.after(1375, 0.0)
        assertEquals(0, loss.winStreak)
        assertTrue(loss.elo >= 985, "perdre contre bien plus fort coûte peu : ${loss.elo}")
    }

    /** Joue [games] parties classées pour un joueur dont la vraie force est [strength]. */
    private fun career(strength: Int, games: Int, seed: Int): List<Int> {
        val random = Random(seed)
        var rating = Rating()
        return List(games) {
            val opponent = rating.nextOpponent
            val p = Elo.expectedScore(strength, opponent)
            val draws = 0.4 * minOf(p, 1 - p)
            val x = random.nextDouble()
            val score = when {
                x < p - draws / 2 -> 1.0
                x < p + draws / 2 -> 0.5
                else -> 0.0
            }
            rating = rating.after(opponent, score)
            rating.elo
        }
    }

    private fun median(values: List<Int>) = values.sorted()[values.size / 2]

    @Test
    fun unJoueurFortRattrapeSonNiveauEnQuelquesDizainesDeParties() {
        for ((strength, maxGames) in listOf(2000 to 45, 2800 to 60)) {
            val needed = (0 until 200).map { seed ->
                career(strength, 300, seed).indexOfFirst { it >= strength - 100 }.let { if (it < 0) 999 else it + 1 }
            }
            assertTrue(median(needed) <= maxGames, "niveau $strength atteint en ${median(needed)} parties (médiane)")
        }
    }

    @Test
    fun pasDInflationQuandOnJoueASonNiveau() {
        for (strength in listOf(800, 1200, 2000)) {
            val late = (0 until 100).map { seed -> career(strength, 300, seed).drop(150).average() }.average()
            assertTrue(kotlin.math.abs(late - strength) < 60, "niveau $strength, classement moyen $late")
        }
    }
}
