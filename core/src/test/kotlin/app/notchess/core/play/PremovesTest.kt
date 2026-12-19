package app.notchess.core.play

import app.notchess.core.Move
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PremovesTest {
    private fun sq(name: String) = Squares.parse(name)
    private fun m(uci: String) = Move.fromUci(uci)

    /** After 1.e4, Black to move: White queues moves. */
    private val afterE4 = Position.START.play(m("e2e4"))

    @Test
    fun targetsFollowThePiecesPatterns() {
        val knight = Premoves.targets(afterE4, sq("g1"), Side.WHITE, afterE4.castlingRights)
        assertEquals(setOf("e2", "f3", "h3").map(::sq).toSet(), knight)
        // A bishop's lines are not blocked yet: the opponent may still move.
        val bishop = Premoves.targets(afterE4, sq("f1"), Side.WHITE, afterE4.castlingRights)
        assertTrue(sq("b5") in bishop && sq("a6") in bishop && sq("h3") in bishop)
        // A pawn may premove a capture on an empty square.
        val pawn = Premoves.targets(afterE4, sq("d2"), Side.WHITE, afterE4.castlingRights)
        assertEquals(setOf("d3", "d4", "c3", "e3").map(::sq).toSet(), pawn)
        // Not the opponent's pieces.
        assertTrue(Premoves.targets(afterE4, sq("e7"), Side.WHITE, afterE4.castlingRights).isEmpty())
    }

    @Test
    fun theKingCanCastleWhileItHasTheRight() {
        val open = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1")
        val king = Premoves.targets(open, sq("e1"), Side.WHITE, open.castlingRights)
        assertTrue(sq("g1") in king && sq("c1") in king)
        val noRights = Premoves.targets(open, sq("e1"), Side.WHITE, open.castlingRights and 1.inv() and 2.inv())
        assertFalse(sq("g1") in noRights || sq("c1") in noRights)
    }

    @Test
    fun queuedMovesShowOnTheBoard() {
        val queue = listOf(m("g1f3"), m("f1c4"))
        val shown = Premoves.virtual(afterE4, Side.WHITE, queue)
        assertEquals(PieceType.KNIGHT, shown.pieceAt("f3")?.type)
        assertEquals(PieceType.BISHOP, shown.pieceAt("c4")?.type)
        assertNull(shown.pieceAt("g1"))
        assertEquals(PieceType.PAWN, shown.pieceAt("e7")?.type, "the opponent's pieces stay where they are")
    }

    @Test
    fun aPawnReachingTheLastRankBecomesAQueen() {
        val position = Position.fromFen("8/4P3/8/8/8/8/k7/4K3 b - - 0 1")
        assertEquals(PieceType.QUEEN, Premoves.move(position, sq("e7"), sq("e8")).promotion)
        assertNull(Premoves.move(position, sq("e1"), sq("e2")).promotion)
    }

    @Test
    fun theFirstMoveIsPlayedIfLegalElseTheQueueIsDropped() {
        val queue = listOf(m("g1f3"), m("f1c4"))
        // Black answered 1…e5: Nf3 is legal.
        val afterE5 = afterE4.play(m("e7e5"))
        val (played, rest) = Premoves.next(afterE5, Side.WHITE, queue)!!
        assertEquals(m("g1f3"), played)
        assertEquals(listOf(m("f1c4")), rest)
        // Not White's turn: nothing yet.
        assertNull(Premoves.next(afterE4, Side.WHITE, queue))
        // A blocked bishop: the whole queue goes.
        assertEquals(null, Premoves.next(Position.START.play(m("d2d3")).play(m("e7e6")), Side.WHITE, listOf(m("f1b5"))))
    }

    @Test
    fun modesAreRead() {
        assertEquals(PremoveMode.SINGLE, PremoveMode.fromKey(null))
        assertEquals(PremoveMode.MULTIPLE, PremoveMode.fromKey("multiple"))
        assertEquals(0, PremoveMode.OFF.limit)
    }
}
