package app.chesscoach.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PositionTest {
    @Test
    fun fenRoundTrip() {
        val fens = listOf(
            Position.START_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3",
            "8/8/8/8/8/8/8/K6k b - - 42 99",
        )
        for (fen in fens) assertEquals(fen, Position.fromFen(fen).toFen())
    }

    @Test
    fun shortFenGetsDefaultCounters() {
        assertEquals("8/8/8/8/8/8/8/K6k w - - 0 1", Position.fromFen("8/8/8/8/8/8/8/K6k w - -").toFen())
    }

    @Test
    fun invalidFenIsRejected() {
        assertFailsWith<IllegalArgumentException> { Position.fromFen("8/8/8 w - -") }
        assertFailsWith<IllegalArgumentException> { Position.fromFen("8/8/8/8/8/8/8/8 w - - 0 1") }
        assertFailsWith<IllegalArgumentException> { Position.fromFen("rnbqkbnr/pppppppp/9/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1") }
    }

    @Test
    fun enPassantSquareOnlyWhenCapturePossible() {
        val afterE4 = Position.START.playUci("e2e4")!!
        assertEquals(-1, afterE4.enPassantSquare)
        val pos = Position.fromFen("rnbqkbnr/pppppppp/8/4P3/8/8/PPPP1PPP/RNBQKBNR b KQkq - 0 2")
        val afterD5 = pos.playUci("d7d5")!!
        assertEquals(Squares.parse("d6"), afterD5.enPassantSquare)
        assertTrue(afterD5.isLegal(Move.fromUci("e5d6")))
        val captured = afterD5.play(Move.fromUci("e5d6"))
        assertNull(captured.pieceAt("d5"))
    }

    @Test
    fun castlingMovesTheRookAndClearsRights() {
        val pos = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val castled = pos.play(Move.fromUci("e1g1"))
        assertEquals(Piece.of(PieceType.ROOK, Side.WHITE), castled.pieceAt("f1"))
        assertNull(castled.pieceAt("h1"))
        assertEquals("r3k2r/8/8/8/8/8/8/R4RK1 b kq - 1 1", castled.toFen())
        val rookTaken = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1").play(Move.fromUci("a1a8"))
        assertEquals("R3k2r/8/8/8/8/8/8/4K2R b Kk - 0 1", rookTaken.toFen())
    }

    @Test
    fun cannotCastleThroughCheck() {
        val pos = Position.fromFen("4k3/8/8/8/8/8/5r2/R3K2R w KQ - 0 1")
        assertFalse(pos.isLegal(Move.fromUci("e1g1")))
        assertTrue(pos.isLegal(Move.fromUci("e1c1")))
    }

    @Test
    fun promotion() {
        val pos = Position.fromFen("8/4P3/8/8/8/8/k7/4K3 w - - 0 1")
        assertTrue(pos.needsPromotion(Squares.parse("e7"), Squares.parse("e8")))
        assertEquals(4, pos.legalMovesFrom(Squares.parse("e7")).size)
        val queened = pos.play(Move.fromUci("e7e8q"))
        assertEquals(Piece.of(PieceType.QUEEN, Side.WHITE), queened.pieceAt("e8"))
    }

    @Test
    fun checkmateAndStalemate() {
        val mate = Position.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3")
        assertTrue(mate.inCheck)
        assertTrue(mate.isCheckmate)
        val stalemate = Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertTrue(stalemate.isStalemate)
        assertFalse(stalemate.isCheckmate)
    }

    @Test
    fun insufficientMaterial() {
        assertTrue(Position.fromFen("8/8/8/4k3/8/8/8/4K3 w - - 0 1").hasInsufficientMaterial)
        assertTrue(Position.fromFen("8/8/8/4k3/8/8/8/4KN2 w - - 0 1").hasInsufficientMaterial)
        assertFalse(Position.fromFen("8/8/8/4k3/8/8/8/2B1KB2 w - - 0 1").hasInsufficientMaterial)
        assertTrue(Position.fromFen("8/8/8/4k3/2b5/8/8/4KB2 w - - 0 1").hasInsufficientMaterial)
        assertFalse(Position.fromFen("8/8/8/4k3/8/8/8/4KNN1 w - - 0 1").hasInsufficientMaterial)
        assertFalse(Position.fromFen("8/8/8/4k3/8/8/4P3/4K3 w - - 0 1").hasInsufficientMaterial)
    }
}
