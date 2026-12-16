package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.uci.Uci
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UciTest {
    @Test
    fun parseInfoLine() {
        val info = Uci.parseInfo(
            "info depth 18 seldepth 25 multipv 2 score cp -35 nodes 123456 nps 900000 hashfull 12 tbhits 0 time 140 pv e7e5 g1f3 b8c6",
        )!!
        assertEquals(18, info.depth)
        assertEquals(2, info.multiPv)
        assertEquals(Score.Centipawns(-35), info.score)
        assertEquals(123456L, info.nodes)
        assertEquals(listOf("e7e5", "g1f3", "b8c6"), info.pv.map { it.uci })
    }

    @Test
    fun parseMateAndBounds() {
        val mate = Uci.parseInfo("info depth 30 score mate -3 pv h7h6")!!
        assertEquals(Score.Mate(-3), mate.score)
        val bound = Uci.parseInfo("info depth 12 score cp 50 lowerbound nodes 10")!!
        assertTrue(bound.isBound)
        assertEquals(10L, bound.nodes)
        assertNull(Uci.parseInfo("bestmove e2e4"))
        assertNull(Uci.parseInfo("info string NNUE evaluation using nn.nnue")!!.score)
    }

    @Test
    fun parseBestMove() {
        val best = Uci.parseBestMove("bestmove e7e8q ponder d8e8")!!
        assertEquals(Move.fromUci("e7e8q"), best.move)
        assertEquals(Move.fromUci("d8e8"), best.ponder)
        assertNull(Uci.parseBestMove("bestmove (none)")!!.move)
    }

    @Test
    fun positionCommand() {
        assertEquals("position startpos", Uci.positionCommand(null, emptyList()))
        assertEquals("position startpos moves e2e4 e7e5", Uci.positionCommand(null, listOf("e2e4", "e7e5")))
        assertEquals("position fen 8/8/8/8/8/8/8/K6k w - - 0 1", Uci.positionCommand("8/8/8/8/8/8/8/K6k w - - 0 1", emptyList()))
    }
}
