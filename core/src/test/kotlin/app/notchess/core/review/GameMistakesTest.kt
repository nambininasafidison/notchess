package app.notchess.core.review

import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.EndReason
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import app.notchess.core.play.MistakeContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameMistakesTest {
    private val moves = Game.fromMoves("e4 e5 Qh5 Nc6 Qxe5+ Nxe5 Nf3 Nxf3+").moves.map { it.move }

    private fun record(notes: Map<Int, MoveNote>, kind: GameKind = GameKind.STOCKFISH, analysed: Boolean = true) = GameRecord(
        finishedAt = 1_000L,
        playerSide = Side.WHITE,
        opponentElo = 1500,
        result = GameResult(Outcome.BLACK_WINS, EndReason.RESIGNATION),
        moves = moves,
        notes = notes,
        analysed = analysed,
        kind = kind,
    )

    private val blunder = MoveNote(MoveQuality.BLUNDER, 0.0, Score.Centipawns(-900), Move.fromUci("b1c3"), Move.fromUci("c6e5"))

    @Test
    fun thePlayersMistakesComeWithTheirContext() {
        val notes = mapOf(
            4 to blunder,
            // An inaccuracy is not replayed, nor the opponent's error.
            6 to MoveNote(MoveQuality.INACCURACY, 70.0, Score.Centipawns(-950), Move.fromUci("d2d4")),
            5 to MoveNote(MoveQuality.MISTAKE, 40.0, Score.Centipawns(-900), Move.fromUci("g8f6")),
        )
        val mistakes = GameMistakes.of(record(notes))
        val item = mistakes.single()
        assertEquals(Game.fromMoves("e4 e5 Qh5 Nc6").position.toFen(), item.fen)
        assertEquals(Move.fromUci("h5e5"), item.played)
        assertEquals(Move.fromUci("b1c3"), item.best)
        assertEquals(MoveQuality.BLUNDER, item.quality)
        assertEquals(moves.take(4), item.context.lead)
        assertEquals(Position.START.toFen(), item.context.leadFen)
        assertEquals(listOf(Move.fromUci("c6e5")), item.context.refutation)
        assertEquals("notchess:1000", item.context.gameId)
        assertEquals(4, item.context.ply)
    }

    @Test
    fun theFreeBoardGivesBothSidesMistakes() {
        val notes = mapOf(4 to blunder, 5 to MoveNote(MoveQuality.MISTAKE, 40.0, Score.Centipawns(-900), Move.fromUci("f8e7")))
        assertEquals(listOf(4, 5), GameMistakes.of(record(notes, GameKind.FREE_BOARD)).map { it.context.ply })
    }

    @Test
    fun nothingBeforeTheAnalysisNorWithoutABetterMove() {
        assertTrue(GameMistakes.of(record(mapOf(4 to blunder), analysed = false)).isEmpty())
        // The best move is the one played: nothing to find.
        assertTrue(GameMistakes.of(record(mapOf(4 to blunder.copy(best = Move.fromUci("h5e5"))))).isEmpty())
    }

    @Test
    fun theLeadStopsAtTheStart() {
        val early = MoveNote(MoveQuality.BLUNDER, 0.0, Score.Centipawns(-300), Move.fromUci("g1f3"))
        val item = GameMistakes.of(record(mapOf(2 to early))).single()
        assertEquals(moves.take(2), item.context.lead)
        assertFalse(item.context.refutation.isNotEmpty(), "no refutation known")
    }

    @Test
    fun legalLinesStopAtTheFirstImpossibleMove() {
        val line = MistakeContext.legalLine(Position.START, listOf("e2e4", "e7e5", "e4e5", "g1f3").map(Move::fromUci))
        assertEquals(listOf(Move.fromUci("e2e4"), Move.fromUci("e7e5")), line)
        assertEquals(1, MistakeContext.legalLine(Position.START, listOf("e2e4", "e7e5").map(Move::fromUci), max = 1).size)
    }

    @Test
    fun aMoveAsGoodAsTheBestCounts() {
        assertTrue(ReviewDrill.isAsGood(Score.Centipawns(150), Score.Centipawns(140)))
        assertFalse(ReviewDrill.isAsGood(Score.Centipawns(150), Score.Centipawns(-100)))
        assertTrue(ReviewDrill.isAsGood(Score.Mate(3), Score.Mate(5)))
        assertFalse(ReviewDrill.isAsGood(Score.Mate(3), Score.Centipawns(200)))
    }
}
