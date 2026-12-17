package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.Position
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrillianceTest {
    private fun position(vararg uci: String): Position = uci.fold(Position.START) { p, m -> p.playUci(m)!! }

    private fun moves(vararg uci: String): List<Move> = uci.map(Move::fromUci)

    /** Le mat de Légal : 5.Cxe5 ! laisse la dame, 5…Fxd1 6.Fxf7+ Re7 7.Cd5#. */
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
        // Simple échange : 1.e4 d5 2.exd5 Dxd5 3.Cc3 Da5.
        assertEquals(0, Brilliance.materialLoss(position("e2e4", "d7d5"), moves("e4d5", "d8d5", "b1c3", "d5a5")))
        // Gambit du roi : un pion seulement.
        assertEquals(1, Brilliance.materialLoss(position("e2e4", "e7e5"), moves("f2f4", "e5f4", "g1f3", "g7g5")))
        assertEquals(0, Brilliance.materialLoss(Position.START, emptyList()))
    }

    @Test
    fun aSacrificeThatWasAChoiceIsBrilliant() {
        val quiet = moves("h2h3", "g4f3", "d1f3", "g8f6")
        assertTrue(Brilliance.isBrilliant(legal, judgement(legalSacrifice), Score.Centipawns(80), legalReply, listOf(quiet)))
        // Sans autre variante connue, le sacrifice compte aussi.
        assertTrue(Brilliance.isBrilliant(legal, judgement(legalSacrifice), Score.Centipawns(80), legalReply, emptyList()))
        // Un sacrifice qui mène au mat compte même si l'on gagnait déjà.
        assertTrue(Brilliance.isBrilliant(legal, judgement(legalSacrifice, winBefore = 100.0), Score.Mate(3), legalReply, listOf(quiet)))
    }

    @Test
    fun notBrilliant() {
        val quiet = moves("h2h3", "g4f3", "d1f3", "g8f6")
        // Pas le meilleur coup.
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice, MoveQuality.GOOD), Score.Centipawns(80), legalReply, listOf(quiet)))
        // Déjà gagné sans le sacrifice.
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice, winBefore = 95.0), Score.Centipawns(600), legalReply, listOf(quiet)))
        // Mauvaise position ensuite.
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice, winAfter = 30.0), Score.Centipawns(80), legalReply, listOf(quiet)))
        // La perte était forcée : l'autre coup du moteur perdait aussi une pièce (6.Fxf7+ Rxf7).
        val alsoLoses = moves("c4f7", "e8f7", "d2d3", "g8f6")
        assertEquals(2, Brilliance.materialLoss(legal, alsoLoses))
        assertFalse(Brilliance.isBrilliant(legal, judgement(legalSacrifice), Score.Centipawns(80), legalReply, listOf(alsoLoses)))
        // Un échange n'est pas un sacrifice.
        val trade = position("e2e4", "d7d5")
        assertFalse(
            Brilliance.isBrilliant(trade, judgement(Move.fromUci("e4d5"), winBefore = 55.0, winAfter = 55.0), Score.Centipawns(30), moves("d8d5", "b1c3", "d5a5"), emptyList()),
        )
        // Un gambit de pion non plus.
        val gambit = position("e2e4", "e7e5")
        assertFalse(
            Brilliance.isBrilliant(gambit, judgement(Move.fromUci("f2f4"), winBefore = 55.0, winAfter = 53.0), Score.Centipawns(30), moves("e5f4", "g1f3", "g7g5"), emptyList()),
        )
    }

    @Test
    fun coachSaysIt() {
        val text = CoachText.explain(legal, legal.play(legalSacrifice), judgement(legalSacrifice).copy(quality = MoveQuality.BRILLIANT))
        assertTrue(text.joinToString("") { it.text }.contains("brillant"))
    }
}
