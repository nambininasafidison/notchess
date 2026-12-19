package app.notchess.core.review

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.coach.Elo
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameRatingTest {
    private val moves = List(40) { listOf("g1f3", "b8c6", "f3g1", "c6b8").map(Move::fromUci)[it % 4] }

    /** White's view after each ply: Black lets 50, 50 and 100 go, then White's blunder loses 300. */
    private fun eval(ply: Int) = Score.Centipawns(
        when {
            ply < 5 -> 30
            ply < 7 -> 80
            ply < 9 -> 130
            ply < 10 -> 230
            else -> -70
        },
    )

    /**
     * 40 plies. White plays two book moves, then best moves, with one blunder; Black plays
     * good moves, two inaccuracies and a mistake.
     */
    private fun record(outcome: Outcome = Outcome.WHITE_WINS) = GameRecord(
        finishedAt = 1_734_000_000_000L,
        playerSide = Side.WHITE,
        opponentElo = 1500,
        result = GameResult(outcome, EndReason.RESIGNATION),
        moves = moves,
        accuracy = 90.0,
        opponentAccuracy = 70.0,
        notes = moves.indices.associateWith { ply ->
            val quality = when (ply) {
                0, 2 -> MoveQuality.BOOK
                10 -> MoveQuality.BLUNDER
                5, 7 -> MoveQuality.INACCURACY
                9 -> MoveQuality.MISTAKE
                else -> if (ply % 2 == 0) MoveQuality.BEST else MoveQuality.GOOD
            }
            val accuracy = when (quality) {
                MoveQuality.BLUNDER -> 20.0
                MoveQuality.MISTAKE -> 60.0
                MoveQuality.INACCURACY -> 80.0
                MoveQuality.GOOD -> 95.0
                else -> 100.0
            }
            MoveNote(quality, accuracy, eval(ply))
        },
    )

    @Test
    fun theSignsOfEachSidesPlay() {
        val white = GameRating.signs(record(), Side.WHITE)!!
        assertEquals(20, white.moves)
        assertEquals(90.0, white.accuracy)
        assertEquals(70.0, white.opponentAccuracy)
        assertEquals(1.0, white.score)
        // Out of the book, 18 moves: one blunder, the rest best.
        assertEquals(1.0 / 18, white.blunders, 1e-9)
        assertEquals(17.0 / 18, white.topMoves, 1e-9)
        assertEquals(0.0, white.mistakes)
        // The blunder lost 300 centipawns; the first move has no evaluation before it.
        assertEquals(300.0 / 19, white.centipawnLoss, 1e-9)

        val black = GameRating.signs(record(), Side.BLACK)!!
        assertEquals(0.0, black.score)
        assertEquals(2.0 / 20, black.inaccuracies, 1e-9)
        assertEquals(1.0 / 20, black.mistakes, 1e-9)
        assertEquals(0.0, black.topMoves)
        // The stored evaluations are White's: Black lost 50, 50 and 100 of them.
        assertEquals(200.0 / 20, black.centipawnLoss, 1e-9)
        assertEquals(9, white.inputs().size)
    }

    @Test
    fun noRatingBeforeTheAnalysisOrForAShortGame() {
        assertNull(GameRating.of(record().withoutAnalysis(), Side.WHITE))
        val short = record().let { r -> r.copy(moves = r.moves.take(18), notes = r.notes.filterKeys { it < 18 }) }
        assertNull(GameRating.of(short, Side.WHITE))
        assertNotNull(GameRating.of(record(), Side.WHITE))
    }

    private fun signs(accuracy: Double, blunders: Double, loss: Double, score: Double = 0.5) = RatingSigns(
        accuracy = accuracy,
        centipawnLoss = loss,
        blunders = blunders,
        mistakes = blunders,
        inaccuracies = 2 * blunders,
        topMoves = accuracy / 120.0,
        opponentAccuracy = 85.0,
        score = score,
        moves = 30,
    )

    @Test
    fun betterPlayRatesHigher() {
        val levels = listOf(signs(55.0, 0.20, 180.0), signs(75.0, 0.08, 70.0), signs(88.0, 0.03, 30.0), signs(97.0, 0.0, 8.0))
        for (opponent in listOf(null, 1500)) {
            val ratings = levels.map { GameRating.of(it, opponent)!! }
            assertTrue(ratings.zipWithNext().all { (a, b) -> a < b }, "against $opponent: $ratings")
        }
    }

    @Test
    fun aVeryPoorGameFallsToTheBottomOfTheScale() {
        val poor = RatingSigns(
            accuracy = 35.0, centipawnLoss = 350.0, blunders = 0.35, mistakes = 0.15, inaccuracies = 0.15,
            topMoves = 0.10, opponentAccuracy = 75.0, score = 0.0, moves = 25,
        )
        assertEquals(Elo.MIN, GameRating.of(poor, null))
        assertEquals(Elo.MIN, GameRating.of(poor, 800))
    }

    @Test
    fun theSamePlayAgainstAStrongerOpponentRatesHigher() {
        val play = signs(85.0, 0.04, 40.0)
        assertTrue(GameRating.of(play, 2400)!! > GameRating.of(play, 800)!!)
    }

    @Test
    fun ratingsAreRoundAndOnTheAppsScale() {
        for (accuracy in 0..100 step 5) {
            for (opponent in listOf(null, 100, 1500, 3500)) {
                val rating = GameRating.of(signs(accuracy.toDouble(), (100 - accuracy) / 300.0, (100 - accuracy) * 3.0), opponent)!!
                assertEquals(0, rating % 50, "accuracy $accuracy")
                assertTrue(rating in Elo.MIN..Elo.MAX, "accuracy $accuracy: $rating")
            }
        }
    }

    @Test
    fun theOpponentsRatingWhenKnown() {
        val record = record()
        // Against Stockfish: its strength is known, the player's is not stored.
        assertEquals(1500, record.ratingOf(Side.BLACK))
        assertNull(record.ratingOf(Side.WHITE))
        // Online: both sides' ratings.
        val online = record.copy(kind = GameKind.ONLINE, whiteElo = 1720, blackElo = 1690)
        assertEquals(1720, online.ratingOf(Side.WHITE))
        assertEquals(1690, online.ratingOf(Side.BLACK))
        // The free board: nobody's.
        val free = record.copy(kind = GameKind.FREE_BOARD)
        assertNull(free.ratingOf(Side.BLACK))
        assertNull(free.ratingOf(Side.WHITE))
        // Each side is rated, the player against Stockfish's known strength.
        assertNotNull(GameRating.of(record, Side.WHITE))
        assertNotNull(GameRating.of(record, Side.BLACK))
    }
}
