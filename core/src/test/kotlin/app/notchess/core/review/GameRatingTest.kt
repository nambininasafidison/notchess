package app.notchess.core.review

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.coach.Elo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameRatingTest {
    @Test
    fun noRatingWithoutAccuracyOrForAShortGame() {
        assertNull(GameRating.of(null, 30))
        assertNull(GameRating.of(85.0, GameRating.MIN_MOVES - 1))
        assertNotNull(GameRating.of(85.0, GameRating.MIN_MOVES))
    }

    @Test
    fun theMoreAccurateTheHigher() {
        val ratings = (0..100 step 5).map { GameRating.of(it.toDouble(), 30)!! }
        assertTrue(ratings.zipWithNext().all { (a, b) -> a <= b }, "$ratings")
        assertTrue(ratings.first() < ratings.last())
    }

    @Test
    fun ratingsAreRoundAndOnTheAppsScale() {
        for (accuracy in 0..100) {
            val rating = GameRating.of(accuracy.toDouble(), 30)!!
            assertEquals(0, rating % 50, "accuracy $accuracy")
            assertTrue(rating in Elo.MIN..Elo.MAX, "accuracy $accuracy: $rating")
        }
    }

    @Test
    fun theCalibratedCurve() {
        // The measured levels' typical accuracy (tools/calibrate_game_rating.py).
        assertEquals(950, GameRating.of(80.0, 30))
        assertEquals(1800, GameRating.of(90.0, 30))
        assertEquals(2850, GameRating.of(95.0, 30))
        // Below and above the levels measured, the curve goes on, within the app's scale.
        assertEquals(Elo.MIN, GameRating.of(50.0, 30))
        assertEquals(3900, GameRating.of(99.5, 30))
    }

    @Test
    fun aPerfectGameIsNotOffTheScale() {
        assertEquals(GameRating.of(99.5, 30), GameRating.of(100.0, 30))
    }

    @Test
    fun eachSideIsRatedOnceTheGameIsAnalysed() {
        val moves = List(40) { listOf("g1f3", "b8c6", "f3g1", "c6b8").map(Move::fromUci)[it % 4] }
        val record = GameRecord(
            finishedAt = 1_734_000_000_000L,
            playerSide = Side.BLACK,
            opponentElo = 1500,
            result = GameResult(Outcome.DRAW, EndReason.AGREEMENT),
            moves = moves,
            accuracy = 92.0,
            opponentAccuracy = 61.0,
        )
        assertEquals(GameRating.of(92.0, 20), GameRating.of(record, Side.BLACK))
        assertEquals(GameRating.of(61.0, 20), GameRating.of(record, Side.WHITE))
        assertTrue(GameRating.of(record, Side.BLACK)!! > GameRating.of(record, Side.WHITE)!!)
        assertNull(GameRating.of(record.withoutAnalysis(), Side.BLACK))
        // Too short a game for a rating.
        assertNull(GameRating.of(record.copy(moves = moves.take(18)), Side.WHITE))
    }
}
