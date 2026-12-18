package app.notchess.core

import kotlin.test.Test
import kotlin.test.assertEquals

class MaterialTest {
    @Test
    fun evenAtTheStart() {
        assertEquals(Material.EVEN, Material.of(Position.START))
    }

    @Test
    fun aLostQueenShowsNineForTheOpponent() {
        // White's queen is gone: Black is up a queen, +9.
        val material = Material.of(Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNB1KBNR w KQkq - 0 1"))
        assertEquals(listOf(PieceType.QUEEN), material.blackUp)
        assertEquals(emptyList(), material.whiteUp)
        assertEquals(9, material.lead(Side.BLACK))
        assertEquals(0, material.lead(Side.WHITE))
    }

    @Test
    fun onlyTheDifferenceCounts() {
        // White traded a rook for a knight and a pawn: Black is up the exchange less a pawn, +1.
        val material = Material.of(Position.fromFen("r1bqkbnr/ppppppp1/8/8/8/8/PPPPPPPP/1NBQKBNR w Kkq - 0 1"))
        assertEquals(listOf(PieceType.KNIGHT, PieceType.PAWN), material.whiteUp)
        assertEquals(listOf(PieceType.ROOK), material.blackUp)
        assertEquals(1, material.lead(Side.BLACK))
    }

    @Test
    fun aPromotedPawnCountsAsItsPiece() {
        // Two white queens (one promoted) and seven pawns against a bare king: +25.
        val material = Material.of(Position.fromFen("4k3/8/8/8/8/8/PPPPPPP1/Q2QK3 w - - 0 1"))
        assertEquals(listOf(PieceType.QUEEN, PieceType.QUEEN, PieceType.PAWN, PieceType.PAWN, PieceType.PAWN, PieceType.PAWN, PieceType.PAWN, PieceType.PAWN, PieceType.PAWN), material.whiteUp)
        assertEquals(25, material.lead(Side.WHITE))
    }
}
