package app.notchess.core.explorer

import app.notchess.core.EndReason
import app.notchess.core.Game
import app.notchess.core.GameResult
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExplorerTest {
    private fun san(moves: String): List<Move> = Game.fromMoves(moves).moves.map { it.move }

    // The shape of the masters database's answer (Lichess API documentation).
    private val answer = """
        {"white":1927,"draws":5215,"black":1469,
         "moves":[
           {"uci":"c6d5","san":"cxd5","averageRating":2412,"white":1927,"draws":5215,"black":1468,"game":null,"opening":null},
           {"uci":"g8f6","san":"Nf6","averageRating":2515,"white":0,"draws":0,"black":1,
            "game":{"id":"1EErB5jc","winner":"black","black":{"name":"B","rating":2515},"white":{"name":"W","rating":2509},"year":2006,"month":"2006-01"},
            "opening":{"eco":"D06","name":"Queen's Gambit Declined: Marshall Defense, Tan Gambit"}},
           {"uci":"a1a8","san":"Ra8","averageRating":0,"white":1,"draws":0,"black":0,"game":null,"opening":null}],
         "topGames":[],
         "opening":{"eco":"D10","name":"Slav Defense: Exchange Variation"}}
    """.trimIndent()

    @Test
    fun readsTheMastersDatabase() {
        val position = Game.fromMoves("d4 d5 c4 c6 cxd5").position
        val stats = MastersExplorer.parse(answer, position)!!
        assertEquals(Results(1927, 5215, 1469), stats.results)
        assertEquals(8611L, stats.results.total)
        // The illegal move is left out; the legal ones keep their order.
        assertEquals(listOf("c6d5", "g8f6"), stats.moves.map { it.move.uci })
        assertEquals(2412, stats.moves.first().averageRating)
        assertEquals("D10", stats.opening?.eco)
        assertNull(MastersExplorer.parse("not json", position))
        assertTrue(MastersExplorer.url(position).startsWith("https://explorer.lichess.org/masters?fen="))
    }

    @Test
    fun castlingWrittenAsTheKingTakingItsRookIsUnderstood() {
        val position = Game.fromMoves("e4 e5 Nf3 Nc6 Bc4 Bc5").position
        val stats = MastersExplorer.parse("""{"white":1,"draws":0,"black":0,"moves":[{"uci":"e1h1","san":"O-O","white":1,"draws":0,"black":0}]}""", position)!!
        assertEquals("e1g1", stats.moves.single().move.uci)
    }

    @Test
    fun percentsAddUpToAHundred() {
        val (w, d, b) = Results(1927, 5215, 1469).percents()
        assertEquals(100, w + d + b)
        assertEquals(22, w)
        assertEquals(Triple(0, 0, 0), Results().percents())
        assertEquals(0.75, Results(white = 1, draws = 1).scoreOf(Side.WHITE))
        assertEquals(0.25, Results(white = 1, draws = 1).scoreOf(Side.BLACK))
    }

    @Test
    fun thePlayersGamesThroughAPosition() {
        fun game(moves: String, outcome: Outcome, at: Long, kind: GameKind = GameKind.STOCKFISH) =
            GameRecord(at, Side.WHITE, 1500, GameResult(outcome, EndReason.RESIGNATION), san(moves), kind = kind)
        val own = OwnGames(
            listOf(
                game("e4 e5 Nf3 Nc6", Outcome.WHITE_WINS, 1),
                game("e4 e5 Nf3 d6", Outcome.BLACK_WINS, 2),
                // Another move order to the same position.
                game("Nf3 e5 e4 Nc6", Outcome.DRAW, 3),
                game("d4 d5", Outcome.WHITE_WINS, 4),
                game("e4 e5", Outcome.WHITE_WINS, 5, GameKind.FREE_BOARD),
            ),
        )
        val afterNf3 = Game.fromMoves("e4 e5 Nf3").position
        val stats = own.stats(afterNf3)
        assertEquals(Results(1, 1, 1), stats.results)
        assertEquals(listOf("b8c6", "d7d6"), stats.moves.map { it.move.uci })
        assertEquals(Results(white = 1, draws = 1), stats.moves.first().results)
        assertEquals(4L, own.stats(Position.START).results.total)
        assertTrue(own.stats(Game.fromMoves("a4").position).isEmpty)
        assertEquals(4, own.gamesWith(Side.WHITE).size)
    }
}
