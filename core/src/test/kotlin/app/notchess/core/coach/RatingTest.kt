package app.notchess.core.coach

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RatingTest {
    private companion object {
        const val DAY = 86_400_000L
    }

    @Test
    fun glickmansWorkedExample() {
        // Mark Glickman, "Example of the Glicko-2 system" (2012): one rating period, three games.
        val (rating, deviation, volatility) = Glicko.update(
            rating = 1500.0,
            deviation = 200.0,
            volatility = 0.06,
            results = listOf(
                Glicko.Result(1400.0, 30.0, 1.0),
                Glicko.Result(1550.0, 100.0, 0.0),
                Glicko.Result(1700.0, 300.0, 0.0),
            ),
            tau = 0.5,
        )
        assertEquals(1464.06, rating, 0.01)
        assertEquals(151.52, deviation, 0.01)
        assertEquals(0.05999, volatility, 0.00001)
    }

    @Test
    fun theDeviationShrinksWithGamesAndGrowsBackAway() {
        var rating = Rating(elo = 1200)
        assertTrue(rating.isProvisional)
        repeat(12) { rating = rating.after(1200, if (it % 2 == 0) 1.0 else 0.0, now = DAY * (it + 1)) }
        assertTrue(rating.deviation < Glicko.PROVISIONAL_DEVIATION, "settled after a dozen games: ${rating.deviation}")
        assertTrue(!rating.isProvisional)
        val back = Glicko.idleDeviation(rating.deviation, rating.volatility, 365 * DAY)
        assertTrue(back > rating.deviation + 20, "a year away: ${rating.deviation} -> $back")
        assertTrue(Glicko.idleDeviation(rating.deviation, rating.volatility, 0) == rating.deviation)
    }

    @Test
    fun aWinRaisesALossLowersADrawAgainstAnEqualKeeps() {
        val steady = Rating(value = 1500.0, deviation = 80.0)
        assertTrue(steady.after(1500, 1.0).value > 1500)
        assertTrue(steady.after(1500, 0.0).value < 1500)
        assertEquals(1500.0, steady.after(1500, 0.5).value, 0.01)
        assertTrue(steady.after(1900, 1.0).value - 1500 > steady.after(1500, 1.0).value - 1500, "beating a stronger engine is worth more")
    }

    @Test
    fun opponentIsRaisedByTheStreak() {
        assertEquals(1244, AdaptiveOpponent.targetElo(1184))
        assertEquals(1244, AdaptiveOpponent.targetElo(1184, winStreak = 1), "one win is not a trend yet")
        assertEquals(1344, AdaptiveOpponent.targetElo(1184, winStreak = 2))
        assertEquals(1644, AdaptiveOpponent.targetElo(1184, winStreak = 5))
        assertEquals(2344, AdaptiveOpponent.targetElo(1184, winStreak = 12), "no cap on the streak")
        assertEquals(1424, AdaptiveOpponent.targetElo(1184, momentum = 0.3))
        assertEquals(1344, Rating(elo = 1184, winStreak = 2).nextOpponent)
    }

    @Test
    fun aSlumpSoftensThePullWithoutStoppingIt() {
        assertEquals(1229, AdaptiveOpponent.targetElo(1184, momentum = -0.1))
        assertEquals(1214, AdaptiveOpponent.targetElo(1184, momentum = -0.3), "never less than a notch above")
        assertEquals(1214, AdaptiveOpponent.targetElo(1184, momentum = -0.9))
    }

    @Test
    fun streakResetsWithoutAWin() {
        val start = Rating(value = 1000.0, deviation = 80.0, ratedGames = 40, winStreak = 3)
        val win = start.after(opponent = 1375, score = 1.0)
        assertEquals(4, win.winStreak)
        assertEquals(41, win.ratedGames)
        assertTrue(win.elo > 1030, "a win against +375 pays off: ${win.elo}")
        assertEquals(0, start.after(1375, 0.5).winStreak)
        val loss = start.after(1375, 0.0)
        assertEquals(0, loss.winStreak)
        assertTrue(loss.elo >= 990, "losing to a much stronger opponent costs little: ${loss.elo}")
    }

    /** Plays [games] rated games for a player whose true strength is [strength]. */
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
    fun aStrongPlayerReachesTheirLevelWithinAFewDozenGames() {
        for ((strength, maxGames) in listOf(2000 to 45, 2800 to 60)) {
            val needed = (0 until 200).map { seed ->
                career(strength, 300, seed).indexOfFirst { it >= strength - 100 }.let { if (it < 0) 999 else it + 1 }
            }
            assertTrue(median(needed) <= maxGames, "level $strength reached in ${median(needed)} games (median)")
        }
    }

    /** Like [career], for a player whose real strength grows by [perGame] each game. */
    private fun fastCareer(perGame: Int, games: Int, seed: Int): List<Int> {
        val random = Random(seed)
        var rating = Rating()
        return List(games) { game ->
            val strength = minOf(2800, 800 + perGame * game)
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
            strength - rating.elo
        }
    }

    @Test
    fun aFastImproverIsFollowedWithoutBeingHeldBack() {
        for ((perGame, maxLag) in listOf(15 to 150, 30 to 110)) {
            val lag = (0 until 100).map { seed -> fastCareer(perGame, 160, seed).subList(40, 120).average() }.average()
            assertTrue(lag < maxLag, "+$perGame per game: the rating trails by $lag")
        }
    }

    /** Average expected score against the opponents met by a player improving by [perGame]. */
    private fun comfort(perGame: Int, games: Int, seed: Int): Pair<Double, Double> {
        val random = Random(seed)
        var rating = Rating()
        val gaps = mutableListOf<Int>()
        val odds = mutableListOf<Double>()
        repeat(games) { game ->
            val strength = 800 + perGame * game
            val opponent = rating.nextOpponent
            val p = Elo.expectedScore(strength, opponent)
            val score = if (random.nextDouble() < p) 1.0 else 0.0
            rating = rating.after(opponent, score)
            if (game >= 40) {
                gaps += opponent - strength
                odds += p
            }
        }
        return gaps.average() to odds.average()
    }

    @Test
    fun aSlowLearnerIsPulledUpWithoutBeingForced() {
        for (perGame in listOf(0, 1, 3)) {
            val runs = (0 until 100).map { seed -> comfort(perGame, 160, seed) }
            val gap = runs.map { it.first }.average()
            val odds = runs.map { it.second }.average()
            assertTrue(gap > 30, "+$perGame per game: the opponent stays above the player's real level ($gap)")
            assertTrue(odds > 0.36, "+$perGame per game: games stay winnable (expected score $odds)")
        }
    }

    @Test
    fun noInflationWhenPlayingAtYourLevel() {
        for (strength in listOf(800, 1200, 2000)) {
            val late = (0 until 100).map { seed -> career(strength, 300, seed).drop(150).average() }.average()
            assertTrue(kotlin.math.abs(late - strength) < 60, "level $strength, average rating $late")
        }
    }
}
