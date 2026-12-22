package app.notchess.core.online

import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnlineGameTest {
    private fun state(moves: String, white: Long = 600_000, black: Long = 600_000, status: GameStatus = GameStatus.STARTED, winner: Side? = null) =
        BoardState(moves.split(' ').filter { it.isNotBlank() }, white, black, status, winner)

    private fun full(moves: String = "", fen: String? = null) = GameFull(
        id = "g1",
        white = LichessPlayer("me", "Me", 1500, null),
        black = LichessPlayer("bob", "Bob", 1620, "FM"),
        rated = true,
        speed = "rapid",
        clockInitialMs = 600_000,
        clockIncrementMs = 0,
        initialFen = fen,
        state = state(moves),
    )

    @Test
    fun followsTheMovesAndTheTurn() {
        val game = OnlineGame(full("e2e4 e7e5"), me = Side.WHITE, stateAtMs = 0)
        assertEquals(2, game.moves.size)
        assertEquals("e5", game.moves.last().san)
        assertTrue(game.isMyTurn)
        assertEquals("Bob", game.opponent.name)
        assertEquals("Me", game.player.name)
        val next = game.update(state("e2e4 e7e5 g1f3"), atMs = 10)
        assertFalse(next.isMyTurn)
        assertEquals(Move.fromUci("g1f3"), next.lastMove)
    }

    @Test
    fun clocksRunOnlyAfterBothFirstMoves() {
        val opening = OnlineGame(full("e2e4"), me = Side.WHITE, stateAtMs = 1_000)
        assertNull(opening.runningClock)
        assertEquals(600_000, opening.remainingMs(Side.BLACK, 31_000))
        assertTrue(opening.canAbort)

        val game = OnlineGame(full(), Side.BLACK, state("e2e4 e7e5", white = 590_000, black = 580_000), stateAtMs = 1_000)
        assertEquals(Side.WHITE, game.runningClock)
        assertEquals(580_000, game.remainingMs(Side.WHITE, 11_000))
        assertEquals(580_000, game.remainingMs(Side.BLACK, 11_000))
        assertEquals(0, game.remainingMs(Side.WHITE, 10_000_000))
        assertFalse(game.canAbort)
    }

    @Test
    fun knowsTheResultAndTheDrawOffers() {
        val game = OnlineGame(full("e2e4 e7e5"), me = Side.BLACK, stateAtMs = 0)
        assertNull(game.myScore)
        val asked = game.update(state("e2e4 e7e5").copy(whiteAsksTakeback = true), 1)
        assertTrue(asked.takebackAskedByOpponent)
        assertFalse(asked.takebackAskedByMe)
        assertFalse(asked.canAskTakeback)
        assertTrue(game.canAskTakeback)
        assertFalse(OnlineGame(full("e2e4"), me = Side.BLACK, stateAtMs = 0).canAskTakeback)
        assertEquals(1.0, game.update(state("e2e4 e7e5", status = GameStatus.RESIGN, winner = Side.BLACK), 2).myScore)
        assertEquals(0.0, game.update(state("e2e4 e7e5", status = GameStatus.OUT_OF_TIME, winner = Side.WHITE), 2).myScore)
        assertEquals(0.5, game.update(state("e2e4 e7e5", status = GameStatus.DRAW), 2).myScore)
        assertNull(game.update(state("e2e4", status = GameStatus.ABORTED), 2).myScore)
        assertNull(game.update(state("e2e4 e7e5", status = GameStatus.RESIGN, winner = Side.BLACK), 2).runningClock)
    }

    @Test
    fun understandsCastlingAsKingTakesRook() {
        val position = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertEquals(Move.fromUci("e1g1"), OnlineGame.resolveUci(position, "e1g1"))
        assertEquals(Move.fromUci("e1g1"), OnlineGame.resolveUci(position, "e1h1"))
        assertEquals(Move.fromUci("e1c1"), OnlineGame.resolveUci(position, "e1a1"))
        assertNull(OnlineGame.resolveUci(position, "e1e3"))
        assertNull(OnlineGame.resolveUci(position, "zz"))
    }

    @Test
    fun becomesAGameToAnalyse() {
        val fen = "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1"
        val game = OnlineGame(full("e2e4 e8d7", fen), me = Side.WHITE, stateAtMs = 0)
        val analysable = game.toAnalysable()
        assertEquals("lichess:g1", analysable.key)
        assertEquals(fen, analysable.startFen)
        assertEquals(listOf("e2e4", "e8d7"), analysable.moves.map { it.uci })
        assertEquals(Side.WHITE, analysable.playerSide)
        assertEquals("Bob", analysable.opponent)
    }

    @Test
    fun knowsHowItEnded() {
        val started = OnlineGame(full("e2e4"), me = Side.WHITE, stateAtMs = 0)
        assertNull(started.result)
        val resigned = started.update(state("e2e4", status = GameStatus.RESIGN, winner = Side.WHITE), 0)
        assertEquals(GameResult(Outcome.WHITE_WINS, EndReason.RESIGNATION), resigned.result)
        val flagged = started.update(state("e2e4", status = GameStatus.OUT_OF_TIME, winner = Side.BLACK), 0)
        assertEquals(GameResult(Outcome.BLACK_WINS, EndReason.TIMEOUT), flagged.result)
        val played = resigned.toAnalysable()
        assertEquals(resigned.result, played.result)
        assertEquals("Me", played.white)
        assertEquals("Bob", played.black)
        assertEquals(1620, played.blackElo)
        assertEquals(TimeControl(10, 0), played.timeControl)
    }
}
