package app.notchess.core.review

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameRecordTest {
    private val moves = "e2e4 e7e5 g1f3 d7d6 f1c4 c8g4 b1c3 g7g6 f3e5 g4d1 c4f7 e8e7 c3d5".split(' ').map(Move::fromUci)

    /** Légal's mate, White's moves judged; 5.Nxe5!! is brilliant, 2…d6 was an opponent move. */
    private val record = GameRecord(
        finishedAt = 1_734_000_000_000L,
        playerSide = Side.WHITE,
        opponentElo = 1275,
        result = GameResult(Outcome.WHITE_WINS, EndReason.CHECKMATE),
        moves = moves,
        accuracy = 91.5,
        rated = true,
        notes = mapOf(
            0 to MoveNote(MoveQuality.BEST, 100.0, Score.Centipawns(30)),
            2 to MoveNote(MoveQuality.EXCELLENT, 98.0, Score.Centipawns(40)),
            4 to MoveNote(MoveQuality.GOOD, 92.0, Score.Centipawns(20)),
            6 to MoveNote(MoveQuality.MISTAKE, 70.0, Score.Centipawns(-150), best = Move.fromUci("h2h3")),
            8 to MoveNote(MoveQuality.BRILLIANT, 100.0, Score.Centipawns(350)),
            10 to MoveNote(MoveQuality.BEST, 100.0, Score.Mate(2)),
            12 to MoveNote(MoveQuality.BEST, 100.0, Score.Mate(1)),
        ),
    )

    @Test
    fun encodesAndDecodesAGame() {
        val decoded = GameRecord.decode(record.encode())
        assertEquals(record, decoded)
        val custom = record.copy(startFen = "4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1", moves = listOf(Move.fromUci("d1d5")), notes = emptyMap(), accuracy = null, rated = false)
        assertEquals(custom, GameRecord.decode(custom.encode()))
        val blunder = custom.copy(notes = mapOf(0 to MoveNote(MoveQuality.BLUNDER, 12.5, Score.Mate(-3), Move.fromUci("d1h5"))))
        assertEquals(blunder, GameRecord.decode(blunder.encode()))
    }

    @Test
    fun unreadableSavesAreIgnored() {
        assertNull(GameRecord.decode(null))
        assertNull(GameRecord.decode(""))
        assertNull(GameRecord.decode("game-v0\nat=1"))
        assertNull(GameRecord.decode("game-v1\nat=1\nside=w"))
    }

    @Test
    fun replaysThePositions() {
        val positions = record.positions()
        assertEquals(moves.size + 1, positions.size)
        assertTrue(positions.last().isCheckmate)
        assertTrue(record.isPlayerMove(0))
        assertFalse(record.isPlayerMove(1))
        val asBlack = record.copy(playerSide = Side.BLACK)
        assertTrue(asBlack.isPlayerMove(1))
        // A damaged move list stops the replay.
        val damaged = record.copy(moves = moves.take(2) + Move.fromUci("a1a8") + moves.drop(3))
        assertEquals(3, damaged.positions().size)
    }

    @Test
    fun countsThePlayersMovesByQuality() {
        val counts = GameReport.counts(record)
        assertEquals(MoveQuality.entries.toSet(), counts.keys)
        assertEquals(3, counts[MoveQuality.BEST])
        assertEquals(1, counts[MoveQuality.BRILLIANT])
        assertEquals(1, counts[MoveQuality.MISTAKE])
        assertEquals(0, counts[MoveQuality.BLUNDER])
        // A note on an opponent move (should not happen) is not the player's.
        val odd = record.copy(notes = record.notes + (1 to MoveNote(MoveQuality.BLUNDER)))
        assertEquals(0, GameReport.counts(odd)[MoveQuality.BLUNDER])
    }

    @Test
    fun keyMomentsAreTheTurningPoints() {
        val moments = GameReport.keyMoments(record)
        assertEquals(listOf(6, 8), moments.map { it.ply })
        assertEquals(MoveQuality.MISTAKE, moments[0].quality)
        assertTrue(moments[0].swing!! < -10, "the mistake lost winning chances (${moments[0].swing})")
        assertTrue(moments[1].swing!! > 10, "the brilliant move won some back")
    }

    @Test
    fun keyMomentsKeepTheHeaviestWhenThereAreMany() {
        val notes = (0 until 20 step 2).associateWith { MoveNote(if (it == 10) MoveQuality.BLUNDER else MoveQuality.MISTAKE) }
        val long = record.copy(moves = List(20) { Move.fromUci("e2e4") }, notes = notes)
        val moments = GameReport.keyMoments(long, max = 3)
        assertEquals(3, moments.size)
        assertTrue(moments.any { it.quality == MoveQuality.BLUNDER })
        assertEquals(moments.sortedBy { it.ply }, moments, "in game order")
    }

    @Test
    fun theWinCurveFollowsTheKnownEvaluations() {
        val curve = GameReport.winCurve(record)
        assertEquals(listOf(0, 2, 4, 6, 8, 10, 12), curve.map { it.first })
        assertEquals(100.0, curve.last().second)
        assertTrue(curve[3].second < 40)
    }
}
