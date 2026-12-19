package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpeningBookTest {
    private val book = OpeningBook.standard

    private fun moves(uci: String) = uci.split(' ').map(Move::fromUci)

    @Test
    fun theShippedBookIsLoaded() {
        assertTrue(book.size > 5_000, "positions: ${book.size}")
        assertTrue(book.contains(Position.START.play(Move.fromUci("e2e4"))))
    }

    @Test
    fun followsAGameWhileItStaysInTheory() {
        // Italian Game, then a move no book line knows.
        val line = book.follow(Position.START, moves("e2e4 e7e5 g1f3 b8c6 f1c4 h7h5"))
        assertEquals(5, line.plies)
        val opening = assertNotNull(line.opening)
        assertEquals("C50", opening.eco)
        assertTrue(opening.name.startsWith("Italian Game"), opening.name)
    }

    @Test
    fun transpositionsAreRecognised() {
        // 1.Nf3 d5 2.d4 reaches the same position as 1.d4 d5 2.Nf3.
        val a = book.follow(Position.START, moves("g1f3 d7d5 d2d4"))
        val b = book.follow(Position.START, moves("d2d4 d7d5 g1f3"))
        assertEquals(3, a.plies)
        assertEquals(3, b.plies)
        assertEquals(a.opening, b.opening)
    }

    @Test
    fun anotherStartIsNotTheory() {
        val custom = Position.fromFen("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1")
        assertEquals(BookLine(0, null), book.follow(custom, moves("e2e4")))
        assertFalse(book.contains(custom))
    }

    @Test
    fun readsItsOwnFormat() {
        val small = OpeningBook(sequenceOf("# comment", "", "a b c\tA00\tName", "d e f"))
        assertEquals(2, small.size)
    }
}
