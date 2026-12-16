package app.chesscoach.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameTest {
    @Test
    fun foolsMate() {
        val game = Game.fromMoves("1. f3 e5 2. g4 Qh4#")
        assertEquals(GameResult(Outcome.BLACK_WINS, EndReason.CHECKMATE), game.result)
        assertFalse(game.play(Move.fromUci("e2e4")), "aucun coup après la fin")
    }

    @Test
    fun undoRestoresPosition() {
        val game = Game.fromMoves("e4 e5 Nf3")
        assertEquals("Nf3", game.lastMove?.san)
        game.undo()
        assertEquals("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2", game.position.toFen())
        assertEquals(2, game.moves.size)
    }

    @Test
    fun illegalMoveIsRefused() {
        val game = Game()
        assertFalse(game.play(Move.fromUci("e2e5")))
        assertFalse(game.playSan("Ke2"))
        assertTrue(game.moves.isEmpty())
    }

    @Test
    fun threefoldRepetition() {
        val game = Game.fromMoves("Nf3 Nf6 Ng1 Ng8 Nf3 Nf6 Ng1")
        assertNull(game.result)
        game.playSan("Ng8")
        assertEquals(GameResult(Outcome.DRAW, EndReason.THREEFOLD_REPETITION), game.result)
        game.undo()
        assertNull(game.result)
    }

    @Test
    fun fiftyMoveRule() {
        val game = Game(Position.fromFen("8/8/8/4k3/8/8/4R3/4K3 w - - 99 80"))
        assertNull(game.result)
        game.playSan("Ra2")
        assertEquals(EndReason.FIFTY_MOVES, game.result?.reason)
    }

    @Test
    fun stalemateAndInsufficientMaterial() {
        val stale = Game(Position.fromFen("7k/8/5Q2/6K1/8/8/8/8 w - - 0 1"))
        stale.playSan("Qf7")
        assertEquals(GameResult(Outcome.DRAW, EndReason.STALEMATE), stale.result)

        val bare = Game(Position.fromFen("8/8/8/4k3/8/8/3r4/4K3 w - - 0 1"))
        bare.playSan("Kxd2")
        assertEquals(EndReason.INSUFFICIENT_MATERIAL, bare.result?.reason)
    }

    @Test
    fun resignationAndScores() {
        val game = Game()
        game.resign(Side.WHITE)
        val result = game.result!!
        assertEquals(Outcome.BLACK_WINS, result.outcome)
        assertEquals(0.0, result.scoreFor(Side.WHITE))
        assertEquals(1.0, result.scoreFor(Side.BLACK))
    }

    @Test
    fun frenchSanOfPlayedMoves() {
        val game = Game.fromMoves("e4 e5 Nf3 Nc6 Bb5 a6 O-O")
        val french = game.moves.map { it.san(Notation.FRENCH) }
        assertEquals(listOf("e4", "e5", "Cf3", "Cc6", "Fb5", "a6", "O-O"), french)
    }

    @Test
    fun pgnExport() {
        val game = Game.fromMoves("e4 e5 Qh5 Nc6 Bc4 Nf6 Qxf7#")
        val pgn = game.toPgn(mapOf("White" to "Moi", "Black" to "Stockfish"))
        assertTrue(pgn.contains("[Result \"1-0\"]"))
        assertTrue(pgn.endsWith("1. e4 e5 2. Qh5 Nc6 3. Bc4 Nf6 4. Qxf7# 1-0"))
    }
}
