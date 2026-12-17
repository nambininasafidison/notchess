package app.notchess.core.online

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.pgn.Pgn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PgnTest {
    private val twoGames = """
        [Event "Rated Rapid game"]
        [Site "https://lichess.org/abcd1234"]
        [White "Alice"]
        [Black "Bob \"the rook\""]
        [Result "1-0"]
        [GameId "abcd1234"]

        1. e4 {[%clk 0:09:58]} e5 $1 2. Qh5!? (2. Nf3 Nc6 (2... d6) 3. Bb5) 2... Nc6 ; a comment
        3. Bc4 Nf6?? 4. Qxf7# 1-0

        [Event "Casual game"]
        [White "Bob"]
        [Black "Alice"]
        [Result "1/2-1/2"]

        1.d4 d5 2.c4 dxc4 3...e5 4. O-O-O 1/2-1/2
    """.trimIndent()

    @Test
    fun readsSeveralGamesWithCommentsVariationsAndNags() {
        val games = Pgn.parseAll(twoGames)
        assertEquals(2, games.size)
        val first = games[0]
        assertEquals("Alice", first["White"])
        assertEquals("Bob \"the rook\"", first["Black"])
        assertEquals("1-0", first.result)
        assertTrue(first.complete)
        assertEquals(listOf("e4", "e5", "Qh5", "Nc6", "Bc4", "Nf6", "Qxf7#"), first.sans)
        assertEquals(Move.fromUci("h5f7"), first.moves.last())
        assertTrue(first.toGame().position.isCheckmate)
    }

    @Test
    fun stopsAtAMoveItCannotRead() {
        val second = Pgn.parseAll(twoGames)[1]
        assertEquals("1/2-1/2", second.result)
        // "3...e5" is read as Black's move although it is White's turn: illegal.
        assertFalse(second.complete)
        assertEquals(4, second.moves.size)
    }

    @Test
    fun startsFromTheFenTag() {
        val pgn = """
            [SetUp "1"]
            [FEN "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1"]

            1. e4 Kd7 2. e5 *
        """.trimIndent()
        val game = Pgn.parseAll(pgn).single()
        assertEquals(Position.fromFen("4k3/8/8/8/8/8/4P3/4K3 w - - 0 1"), game.startPosition)
        assertEquals(3, game.moves.size)
        assertFalse(game.isFinished)
    }

    @Test
    fun readsGamesWithoutBlankLinesOrTags() {
        val games = Pgn.parseAll("1. e4 e5 0-1\n[White \"X\"]\n1. d4 1-0")
        assertEquals(2, games.size)
        assertEquals(2, games[0].moves.size)
        assertEquals("X", games[1]["White"])
        assertEquals("1-0", games[1].result)
    }

    @Test
    fun readsCastlingAndPromotion() {
        val pgn = "[FEN \"4k3/1P6/8/8/8/8/8/R3K2R w KQ - 0 1\"]\n\n1. O-O Kd7 2. b8=N+ Kc7 3. Rf7+ 1-0"
        val game = Pgn.parseAll(pgn).single()
        assertTrue(game.complete)
        assertEquals(listOf("e1g1", "e8d7", "b7b8n", "d7c7", "f1f7"), game.moves.map { it.uci })
    }
}
