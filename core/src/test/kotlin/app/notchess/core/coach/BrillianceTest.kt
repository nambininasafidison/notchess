package app.notchess.core.coach

import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrillianceTest {
    private fun position(vararg uci: String): Position = uci.fold(Position.START) { p, m -> p.playUci(m)!! }

    private fun moves(vararg uci: String): List<Move> = uci.map(Move::fromUci)

    /** Légal's mate: 5.Nxe5! gives up the queen, 5…Bxd1 6.Bxf7+ Ke7 7.Nd5#. */
    private val legal = position("e2e4", "e7e5", "g1f3", "d7d6", "f1c4", "c8g4", "b1c3", "g7g6")
    private val legalSacrifice = Move.fromUci("f3e5")
    private val legalReply = moves("g4d1", "c4f7", "e8e7", "c3d5")

    private fun judgement(
        played: Move,
        quality: MoveQuality = MoveQuality.BEST,
        winBefore: Double = 60.0,
        winAfter: Double = 100.0,
    ) = MoveJudgement(played, quality, winBefore, winAfter, played, null, Score.Mate(2))

    @Test
    fun materialAlongALine() {
        assertEquals(7, Brilliance.materialLoss(legal, listOf(legalSacrifice) + legalReply))
        // Plain trade: 1.e4 d5 2.exd5 Qxd5 3.Nc3 Qa5.
        assertEquals(0, Brilliance.materialLoss(position("e2e4", "d7d5"), moves("e4d5", "d8d5", "b1c3", "d5a5")))
        // King's Gambit: only a pawn.
        assertEquals(1, Brilliance.materialLoss(position("e2e4", "e7e5"), moves("f2f4", "e5f4", "g1f3", "g7g5")))
        assertEquals(0, Brilliance.materialLoss(Position.START, emptyList()))
    }

    @Test
    fun aSacrificeThatWasAChoiceIsBrilliant() {
        val quiet = moves("h2h3", "g4f3", "d1f3", "g8f6")
        assertTrue(Brilliance.isBrilliant(legal, judgement(legalSacrifice), Score.Centipawns(80), legalReply, listOf(quiet)))
        // With no other known line, the sacrifice counts too.
        assertTrue(Brilliance.isBrilliant(legal, judgement(legalSacrifice), Score.Centipawns(80), legalReply, emptyList()))
        // A sacrifice that leads to mate counts even if already winning.
        assertTrue(Brilliance.isBrilliant(legal, judgement(legalSacrifice, winBefore = 100.0), Score.Mate(3), legalReply, listOf(quiet)))
    }

    @Test
    fun notBrilliant() {
        val quiet = moves("h2h3", "g4f3", "d1f3", "g8f6")
        // Not the best move.
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice, MoveQuality.GOOD), Score.Centipawns(80), legalReply, listOf(quiet)))
        // Already won without the sacrifice.
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice, winBefore = 95.0), Score.Centipawns(600), legalReply, listOf(quiet)))
        // Bad position afterwards.
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice, winAfter = 30.0), Score.Centipawns(80), legalReply, listOf(quiet)))
        // The loss was forced: the engine's other move also lost a piece (6.Bxf7+ Kxf7).
        val alsoLoses = moves("c4f7", "e8f7", "d2d3", "g8f6")
        assertEquals(2, Brilliance.materialLoss(legal, alsoLoses))
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice), Score.Centipawns(80), legalReply, listOf(alsoLoses)))
        // A trade is not a sacrifice.
        val trade = position("e2e4", "d7d5")
        assertFalse(
            Brilliance.isBrilliant(trade, judgement(Move.fromUci("e4d5"), winBefore = 55.0, winAfter = 55.0), Score.Centipawns(30), moves("d8d5", "b1c3", "d5a5"), emptyList()),
        )
        // Nor is a pawn gambit.
        val gambit = position("e2e4", "e7e5")
        assertFalse(
            Brilliance.isBrilliant(gambit, judgement(Move.fromUci("f2f4"), winBefore = 55.0, winAfter = 53.0), Score.Centipawns(30), moves("e5f4", "g1f3", "g7g5"), emptyList()),
        )
    }

    @Test
    fun coachSaysIt() {
        val brilliant = judgement(legalSacrifice).copy(quality = MoveQuality.BRILLIANT)
        val french = CoachText.explain(legal, legal.play(legalSacrifice), brilliant, Language.FRENCH)
        assertTrue(french.joinToString("") { it.text }.contains("brillant"))
        val english = CoachText.explain(legal, legal.play(legalSacrifice), brilliant, Language.ENGLISH)
        assertTrue(english.joinToString("") { it.text }.contains("Brilliant sacrifice"))
    }
}
