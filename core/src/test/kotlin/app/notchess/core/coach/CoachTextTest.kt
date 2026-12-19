package app.notchess.core.coach

import app.notchess.core.frenchSpacing
import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CoachTextTest {
    private fun judgement(
        played: String,
        quality: MoveQuality,
        best: String?,
        refutation: String? = null,
        scoreAfter: Score = Score.Centipawns(-200),
        winAfter: Double = 30.0,
    ) = MoveJudgement(
        played = Move.fromUci(played),
        quality = quality,
        winBefore = 50.0,
        winAfter = winAfter,
        bestMove = best?.let(Move::fromUci),
        refutation = refutation?.let(Move::fromUci),
        scoreAfter = scoreAfter,
    )

    /** The coach's sentence in [language], as plain text. */
    private fun say(fen: String, j: MoveJudgement, language: Language): String {
        val before = Position.fromFen(fen)
        return CoachText.explain(before, before.play(j.played), j, language).joinToString("") { it.text }
    }

    private fun both(fen: String, j: MoveJudgement) = say(fen, j, Language.ENGLISH) to say(fen, j, Language.FRENCH)

    @Test
    fun hangingQueen() {
        val j = judgement("d1d5", MoveQuality.BLUNDER, best = "e1e2", refutation = "e6d5")
        val (english, french) = both("4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1", j)
        assertEquals("The best move was Ke2. Now exd5 takes your queen.", english)
        assertEquals("Le meilleur coup était Re2. Maintenant exd5 prend ta dame.", french)
    }

    @Test
    fun missedCapture() {
        val j = judgement("e1e2", MoveQuality.MISTAKE, best = "c3d5")
        val (english, french) = both("4k3/8/8/3q4/8/2N5/8/4K3 w - - 0 1", j)
        assertEquals("You could take the queen on d5: Nxd5.", english)
        assertEquals("La dame d5 était à prendre : Cxd5.", french)
    }

    @Test
    fun missedMateAndMateThreat() {
        val missed = judgement("g1f1", MoveQuality.BLUNDER, best = "a1a8")
        val (english, french) = both("6k1/5ppp/8/8/8/8/8/R5K1 w - - 0 1", missed)
        assertEquals("You had mate: Ra8#.", english)
        assertEquals(frenchSpacing("Il y avait mat : Ta8#."), french)

        val threat = judgement("b1c3", MoveQuality.BLUNDER, best = "h2h3", refutation = "e8e1", scoreAfter = Score.Mate(-1), winAfter = 0.0)
        val (englishThreat, frenchThreat) = both("4r1k1/8/8/8/8/8/5PPP/1N4K1 w - - 0 1", threat)
        assertEquals("The best move was h3. Now Re1# is checkmate.", englishThreat)
        assertEquals("Le meilleur coup était h3. Maintenant Te1# fait mat.", frenchThreat)

        val longer = threat.copy(scoreAfter = Score.Mate(-3))
        assertTrue(say("4r1k1/8/8/8/8/8/5PPP/1N4K1 w - - 0 1", longer, Language.ENGLISH).endsWith("starts a mate in 3."))
        assertTrue(say("4r1k1/8/8/8/8/8/5PPP/1N4K1 w - - 0 1", longer, Language.FRENCH).endsWith("lance un mat en 3."))
    }

    @Test
    fun quietThreat() {
        val j = judgement("f2f3", MoveQuality.INACCURACY, best = "e2e4", refutation = "e7e5", scoreAfter = Score.Centipawns(-50))
        val (english, french) = both(Position.START_FEN, j)
        assertEquals("The best move was e4. Watch out for e5.", english)
        assertEquals("Le meilleur coup était e4. Attention à e5.", french)
    }

    @Test
    fun goodMoves() {
        val start = Position.START_FEN
        val good = judgement("d2d4", MoveQuality.GOOD, best = "g1f3", winAfter = 47.0)
        assertEquals("Good. Nf3 was a bit more precise." to "Bien. Cf3 était un peu plus précis.", both(start, good))
        val best = judgement("g1f3", MoveQuality.BEST, best = "g1f3", winAfter = 50.0)
        assertEquals("That's Stockfish's move." to "C'est le coup de Stockfish.", both(start, best))
        val excellent = judgement("d2d4", MoveQuality.EXCELLENT, best = "e2e4", winAfter = 49.8)
        assertEquals("As strong as e4, Stockfish's choice." to "Aussi fort que e4, le choix de Stockfish.", both(start, excellent))
        val almost = excellent.copy(winAfter = 49.0)
        assertEquals("Almost perfect: e4 was only slightly stronger." to frenchSpacing("Presque parfait : e4 était à peine plus fort."), both(start, almost))
    }

    @Test
    fun checkmateAndNothingToSay() {
        val mate = judgement("f7g7", MoveQuality.BEST, best = "f7g7", winAfter = 100.0)
        assertEquals("Checkmate!" to frenchSpacing("Échec et mat !"), both("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1", mate))
        val vague = judgement("f2f3", MoveQuality.MISTAKE, best = null)
        assertEquals("This move hurts your position." to "Ce coup abîme ta position.", both(Position.START_FEN, vague))
    }

    @Test
    fun movesFollowTheLanguageNotation() {
        val j = judgement("d1d5", MoveQuality.BLUNDER, best = "e1e2", refutation = "e6d5")
        val before = Position.fromFen("4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1")
        val english = CoachText.explain(before, before.play(j.played), j, Language.ENGLISH)
        assertEquals(listOf("Ke2"), english.filter { it.emphasis == Emphasis.GOOD }.map { it.text })
        assertEquals(listOf("exd5"), english.filter { it.emphasis == Emphasis.THREAT }.map { it.text })
        val french = CoachText.explain(before, before.play(j.played), j, Language.FRENCH)
        assertEquals(listOf("Re2"), french.filter { it.emphasis == Emphasis.GOOD }.map { it.text })
    }

    /** The coach's sentence on a move of [side], described by colour. */
    private fun sayAbout(fen: String, j: MoveJudgement, language: Language, side: Side): String {
        val before = Position.fromFen(fen)
        return CoachText.explain(before, before.play(j.played), j, language, about = side).joinToString("") { it.text }
    }

    @Test
    fun otherMovesAreDescribedByColour() {
        val hanging = "4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1"
        val blunder = judgement("d1d5", MoveQuality.BLUNDER, best = "e1e2", refutation = "e6d5")
        assertEquals("The best move was Ke2. Now exd5 takes the queen.", sayAbout(hanging, blunder, Language.ENGLISH, Side.WHITE))
        assertEquals("Le meilleur coup était Re2. Maintenant exd5 prend la dame.", sayAbout(hanging, blunder, Language.FRENCH, Side.WHITE))

        val capture = "4k3/8/8/3q4/8/2N5/8/4K3 w - - 0 1"
        val missed = judgement("e1e2", MoveQuality.MISS, best = "c3d5")
        assertEquals("Missed chance. White could take the queen on d5: Nxd5.", sayAbout(capture, missed, Language.ENGLISH, Side.WHITE))
        assertEquals("Occasion manquée. La dame d5 était à prendre : Cxd5.", sayAbout(capture, missed, Language.FRENCH, Side.WHITE))

        val vague = judgement("f2f3", MoveQuality.MISTAKE, best = null)
        assertEquals("This move hurts White's position.", sayAbout(Position.START_FEN, vague, Language.ENGLISH, Side.WHITE))
        assertEquals("Ce coup abîme la position des Blancs.", sayAbout(Position.START_FEN, vague, Language.FRENCH, Side.WHITE))

        val black = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1"
        val brilliant = judgement("e7e5", MoveQuality.BRILLIANT, best = "e7e5")
        assertTrue(sayAbout(black, brilliant, Language.ENGLISH, Side.BLACK).endsWith("Black gives up material, and Stockfish confirms it's the right call."))
        assertTrue(sayAbout(black, brilliant, Language.FRENCH, Side.BLACK).endsWith("Les Noirs donnent du matériel, et Stockfish confirme que c'est le bon choix."))
    }

    @Test
    fun newVerdicts() {
        val start = Position.START_FEN
        val great = judgement("e2e4", MoveQuality.GREAT, best = "e2e4", winAfter = 50.0)
        assertEquals(
            "Great move! Every other move was clearly weaker." to frenchSpacing("Coup remarquable ! Tous les autres coups étaient nettement moins bons."),
            both(start, great),
        )
        val book = judgement("e2e4", MoveQuality.BOOK, best = null, winAfter = 50.0)
        assertEquals("A known opening move." to "Un coup connu de la théorie des ouvertures.", both(start, book))
    }
}
