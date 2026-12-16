package app.chesscoach.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SanTest {
    private fun san(fen: String, uci: String, notation: Notation = Notation.ENGLISH) =
        Position.fromFen(fen).toSan(Move.fromUci(uci), notation)

    @Test
    fun basicMoves() {
        assertEquals("e4", Position.START.toSan(Move.fromUci("e2e4")))
        assertEquals("Nf3", Position.START.toSan(Move.fromUci("g1f3")))
        assertEquals("Cf3", Position.START.toSan(Move.fromUci("g1f3"), Notation.FRENCH))
    }

    @Test
    fun frenchLetters() {
        val fen = "r3k3/2N2ppp/8/8/8/8/5PPP/6K1 w - - 0 1"
        assertEquals("Cxa8", san(fen, "c7a8", Notation.FRENCH))
        assertEquals("Ce6", san(fen, "c7e6", Notation.FRENCH))
        assertEquals("Rf1", san("4k3/8/8/8/8/8/8/6K1 w - - 0 1", "g1f1", Notation.FRENCH))
        assertEquals("Td1+", san("3k4/8/8/8/8/8/8/R3K3 w - - 0 1", "a1d1", Notation.FRENCH))
        assertEquals("e8=D", san("8/4P3/8/8/8/8/k7/4K3 w - - 0 1", "e7e8q", Notation.FRENCH))
    }

    @Test
    fun disambiguation() {
        // Deux cavaliers peuvent aller en d2 : on précise la colonne.
        assertEquals("Nbd2", san("4k3/8/8/8/8/5N2/8/1N2K3 w - - 0 1", "b1d2"))
        // Deux tours sur la même colonne : on précise la rangée.
        assertEquals("R1a3", san("4k3/R7/8/8/8/8/8/R3K3 w - - 0 1", "a1a3"))
        // Trois dames : colonne et rangée.
        assertEquals("Qh4e1", san("2k5/8/8/8/4Q2Q/8/8/K6Q w - - 0 1", "h4e1"))
    }

    @Test
    fun capturesChecksMatesAndCastling() {
        assertEquals("exd6", san("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1", "e5d6"))
        assertEquals("Qxf7#", san("r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4", "h5f7"))
        assertEquals("O-O", san("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1", "e1g1"))
        assertEquals("O-O-O", san("r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1", "e8c8"))
    }

    @Test
    fun parseEnglishAndFrench() {
        val start = Position.START
        assertEquals(Move.fromUci("e2e4"), start.parseSan("e4"))
        assertEquals(Move.fromUci("g1f3"), start.parseSan("Nf3"))
        assertEquals(Move.fromUci("g1f3"), start.parseSan("Cf3", Notation.FRENCH))
        assertEquals(Move.fromUci("g1f3"), start.parseSan("Ng1-f3!?"))
        assertNull(start.parseSan("Nd2"))
        assertNull(start.parseSan("e5"))

        val castle = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        assertEquals(Move.fromUci("e1g1"), castle.parseSan("O-O"))
        assertEquals(Move.fromUci("e1c1"), castle.parseSan("0-0-0"))

        val promo = Position.fromFen("3r4/4P3/8/8/8/8/k7/4K3 w - - 0 1")
        assertEquals(Move.fromUci("e7d8n"), promo.parseSan("exd8=N"))
        assertEquals(Move.fromUci("e7e8q"), promo.parseSan("e8Q"))
        assertEquals(Move.fromUci("e7e8q"), promo.parseSan("e8"))
        assertEquals(Move.fromUci("e7e8r"), promo.parseSan("e8=T", Notation.FRENCH))
    }

    @Test
    fun sanRoundTripOnEveryLegalMove() {
        val fens = listOf(
            Position.START_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1",
            "2k5/8/8/8/4Q2Q/8/8/K6Q w - - 0 1",
        )
        for (fen in fens) {
            val pos = Position.fromFen(fen)
            for (move in pos.legalMoves) {
                for (notation in Notation.entries) {
                    val text = pos.toSan(move, notation)
                    assertEquals(move, pos.parseSan(text, notation), "$fen : $text")
                }
            }
        }
    }
}
