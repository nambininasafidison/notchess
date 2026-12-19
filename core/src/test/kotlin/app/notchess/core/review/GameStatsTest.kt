package app.notchess.core.review

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.coach.MoveQuality
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameStatsTest {
    private fun record(moves: List<Move>, notes: Map<Int, MoveNote>, startFen: String? = null) = GameRecord(
        finishedAt = 1_734_000_000_000L,
        playerSide = Side.WHITE,
        opponentElo = 1200,
        result = GameResult(Outcome.DRAW, EndReason.AGREEMENT),
        moves = moves,
        startFen = startFen,
        notes = notes,
    )

    /** Knights going out and back: no capture, no check, no thinning out. */
    private fun shuffle(plies: Int): List<Move> {
        val cycle = "g1f3 b8c6 f3g1 c6b8".split(' ').map(Move::fromUci)
        return List(plies) { cycle[it % cycle.size] }
    }

    @Test
    fun theOpeningEndsAtMoveFifteenAtTheLatest() {
        val positions = record(shuffle(40), emptyMap()).positions()
        assertEquals(GamePhases(middlegame = 30, endgame = 40), GameStats.phases(positions))
    }

    @Test
    fun aShortGameStaysInTheOpening() {
        val positions = record(shuffle(12), emptyMap()).positions()
        assertEquals(GamePhases(middlegame = 12, endgame = 12), GameStats.phases(positions))
    }

    @Test
    fun fewPiecesLeftIsAnEndgameFromTheStart() {
        val fen = "3r2k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 40"
        val moves = "g1f1 g8f8 f1g1 f8g8".split(' ').map(Move::fromUci)
        val positions = record(moves, emptyMap(), fen).positions()
        assertEquals(GamePhases(middlegame = 0, endgame = 0), GameStats.phases(positions))
    }

    @Test
    fun anEmptiedBackRankStartsTheMiddlegame() {
        // White's back rank holds only the rook, the king and the other rook after 8.Qe2 and 9.Rd1.
        val moves = "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 e1g1 g8f6 b1c3 e8g8 d2d3 d7d6 c1g5 h7h6 d1e2 a7a6".split(' ').map(Move::fromUci)
        val positions = record(moves, emptyMap()).positions()
        // After 8.Qe2 (ply 14) White has a1 rook, f1 rook and g1 king left on its first rank.
        assertEquals(15, GameStats.phases(positions).middlegame)
    }

    @Test
    fun eachPartIsMarkedFromTheSidesOwnMoves() {
        val moves = shuffle(36)
        val notes = moves.indices.associateWith { ply ->
            when {
                ply % 2 == 1 -> MoveNote(MoveQuality.GOOD, 50.0)
                ply < 30 -> MoveNote(MoveQuality.BEST, 100.0)
                else -> MoveNote(MoveQuality.INACCURACY, 70.0)
            }
        }
        val record = record(moves, notes)
        val white = GameStats.skills(record, Side.WHITE)
        assertEquals(15, white[GameSkill.OPENING]?.moves)
        assertEquals(100.0, white[GameSkill.OPENING]!!.accuracy, 0.01)
        assertEquals(MoveQuality.BEST, white[GameSkill.OPENING]!!.quality)
        // Three quiet moves after move 15: strategy, and no tactics nor endgame.
        assertEquals(3, white[GameSkill.STRATEGY]?.moves)
        assertEquals(70.0, white[GameSkill.STRATEGY]!!.accuracy, 0.01)
        assertEquals(MoveQuality.INACCURACY, white[GameSkill.STRATEGY]!!.quality)
        assertNull(white[GameSkill.TACTICS])
        assertNull(white[GameSkill.ENDGAME])

        val black = GameStats.skills(record, Side.BLACK)
        assertEquals(50.0, black[GameSkill.OPENING]!!.accuracy, 0.01)
        assertEquals(MoveQuality.MISTAKE, black[GameSkill.OPENING]!!.quality)
    }

    @Test
    fun unjudgedMovesGiveNoMark() {
        val record = record(shuffle(36), emptyMap())
        assertTrue(GameStats.skills(record, Side.WHITE).values.all { it == null })
    }

    @Test
    fun forcingMovesAreTactics() {
        val position = Position.fromFen("r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3")
        val quiet = Move.fromUci("b1c3")
        // A quiet move with a quiet best move and no forcing reply.
        assertFalse(GameStats.isTactical(position, quiet, MoveNote(MoveQuality.GOOD, 95.0, best = Move.fromUci("f1b5"))))
        // Taking on e5 is a capture.
        assertTrue(GameStats.isTactical(position, Move.fromUci("f3e5"), MoveNote(MoveQuality.INACCURACY, 80.0)))
        // A quiet move where the capture was best.
        assertTrue(GameStats.isTactical(position, quiet, MoveNote(MoveQuality.MISTAKE, 60.0, best = Move.fromUci("f3e5"))))
        // A missed chance is tactics whatever the moves.
        assertTrue(GameStats.isTactical(position, quiet, MoveNote(MoveQuality.MISS, 60.0)))
    }

    @Test
    fun aReplyThatTakesMakesTheMoveTactical() {
        // 2.Ba6 is quiet, but it allows 2…bxa6.
        val position = Position.fromFen("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2")
        val note = MoveNote(MoveQuality.BLUNDER, 10.0, refutation = Move.fromUci("b7a6"))
        assertTrue(GameStats.isTactical(position, Move.fromUci("f1a6"), note))
    }

    @Test
    fun marksFollowTheAccuracy() {
        assertEquals(MoveQuality.BEST, SkillMark(90.0, 5).quality)
        assertEquals(MoveQuality.GOOD, SkillMark(75.0, 5).quality)
        assertEquals(MoveQuality.INACCURACY, SkillMark(60.0, 5).quality)
        assertEquals(MoveQuality.MISTAKE, SkillMark(40.0, 5).quality)
        assertEquals(MoveQuality.BLUNDER, SkillMark(39.9, 5).quality)
        assertNotNull(SkillMark(0.0, 3).quality)
    }
}
