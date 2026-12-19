package app.notchess.core.puzzle

import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.Side
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PuzzleTest {
    /** Back-rank mate: Black's king steps into the corner, Ra8 mates. */
    private val backRank = Puzzle.parse("br001,6k1/5ppp/8/8/8/8/5PPP/R5K1 b - - 0 1,g8h8 a1a8,600,mateIn1 backRankMate endgame oneMove")!!

    /** Knight fork: Nc7+ wins the rook on a8. */
    private val fork = Puzzle.parse("fk001,r3k3/7p/8/3N4/8/8/8/4K3 b - - 0 1,h7h6 d5c7 e8d7 c7a8,900,fork endgame short")!!

    /** Two rooks: the solution says Ra8, but Rb8 mates too. */
    private val twoMates = Puzzle.parse("tm001,6k1/5ppp/8/8/8/8/5PPP/RR4K1 b - - 0 1,g8h8 a1a8,500,mateIn1 backRankMate oneMove")!!

    @Test
    fun parsesAndValidates() {
        assertEquals(Side.WHITE, backRank.playerSide)
        assertEquals(1, backRank.playerMoveCount)
        assertEquals(2, fork.playerMoveCount)
        assertEquals(listOf("fork", "endgame", "short"), fork.themes)
        assertTrue(backRank.isValid() && fork.isValid() && twoMates.isValid())
        assertEquals(fork, Puzzle.parse(fork.encode()))
        assertNull(Puzzle.parse(Puzzle.HEADER))
        assertNull(Puzzle.parse("x,6k1/8/8/8/8/8/8/6K1 w - - 0 1,e2e4,1000,fork"), "a single move is not a puzzle")
        assertNull(Puzzle.parse("x,6k1/8/8/8/8/8/8/6K1 w - - 0 1,e2e4 e7e5,hard,fork"))
        assertFalse(Puzzle.parse("x,not a fen,e2e4 e7e5,1000,fork")!!.isValid(), "the FEN is checked lazily")
        val illegal = Puzzle.parse("bad,6k1/5ppp/8/8/8/8/5PPP/R5K1 b - - 0 1,g8h8 a1b3,600,mateIn1")!!
        assertFalse(illegal.isValid())
    }

    @Test
    fun solvingAFork() {
        val session = PuzzleSession(fork)
        assertEquals(Move.fromUci("h7h6"), session.lastMove)
        val first = session.play(Move.fromUci("d5c7"))
        assertEquals(PuzzleAnswer.Correct(Move.fromUci("d5c7"), Move.fromUci("e8d7")), first)
        assertNull(session.ratedScore)
        assertIs<PuzzleAnswer.Solved>(session.play(Move.fromUci("c7a8")))
        assertTrue(session.isSolved)
        assertEquals(1.0, session.ratedScore)
    }

    @Test
    fun aWrongMoveFailsButTheBoardStays() {
        val session = PuzzleSession(fork)
        val before = session.position
        val answer = session.play(Move.fromUci("d5f6"))
        assertEquals(PuzzleAnswer.Wrong(Move.fromUci("d5f6"), Move.fromUci("d5c7")), answer)
        assertEquals(before, session.position)
        assertEquals(0.0, session.ratedScore)
        session.play(Move.fromUci("d5c7"))
        session.play(Move.fromUci("c7a8"))
        assertTrue(session.isSolved)
        assertEquals(0.0, session.ratedScore, "a failed puzzle stays failed")
    }

    @Test
    fun anyMateIsAccepted() {
        val session = PuzzleSession(twoMates)
        assertIs<PuzzleAnswer.Solved>(session.play(Move.fromUci("b1b8")))
        assertEquals(1.0, session.ratedScore)
    }

    @Test
    fun hintsAndSolution() {
        val hinted = PuzzleSession(fork)
        assertEquals(fork.solution.first().from, hinted.hint())
        hinted.play(Move.fromUci("d5c7"))
        hinted.play(Move.fromUci("c7a8"))
        assertNull(hinted.ratedScore, "a hint makes the puzzle unrated")

        val shown = PuzzleSession(backRank)
        assertIs<PuzzleAnswer.Solved>(shown.showSolution())
        assertEquals(0.0, shown.ratedScore)
    }

    @Test
    fun libraryPicksCloseToTheTarget() {
        val puzzles = (0 until 40).map { i ->
            fork.copy(id = "p$i", rating = 500 + i * 50)
        }
        val library = PuzzleLibrary(puzzles.shuffled(Random(3)))
        assertEquals(500, library.puzzles.first().rating)
        repeat(20) {
            val picked = assertNotNull(library.pick(1200, random = Random(it)))
            assertTrue(kotlin.math.abs(picked.rating - 1200) <= 50, "picked ${picked.rating}")
        }
        val far = assertNotNull(library.pick(4000))
        assertTrue(far.rating >= 2400, "the hardest puzzles for a target above the pack: ${far.rating}")
        val excluded = library.pick(500, exclude = setOf("p0", "p1"), random = Random(1))
        assertEquals("p2", excluded?.id)
        assertNull(PuzzleLibrary(puzzles).pick(1000, theme = "pin"))
        assertEquals("fork", library.pick(1000, theme = "fork")?.themes?.first())
    }

    @Test
    fun themeLabels() {
        assertEquals("Fourchette", PuzzleThemes.label("fork", Language.FRENCH))
        assertEquals("Fork", PuzzleThemes.label("fork", Language.ENGLISH))
        for (language in Language.entries) assertNull(PuzzleThemes.label("short", language))
        assertEquals(listOf("Mat en 1", "Mat du couloir", "Finale"), PuzzleThemes.labels(backRank.themes, Language.FRENCH))
        assertEquals(listOf("Mate in 1", "Back-rank mate", "Endgame"), PuzzleThemes.labels(backRank.themes, Language.ENGLISH))
    }

    @Test
    fun everyThemeOfThePageHasItsNameAndDescription() {
        val all = PuzzleThemes.families.flatMap { it.themes }
        assertEquals(all.size, all.toSet().size, "a theme is in one family only")
        for (theme in all) for (language in Language.entries) {
            assertTrue(!PuzzleThemes.label(theme, language).isNullOrBlank(), "$theme has no name")
            assertTrue(!PuzzleThemes.description(theme, language).isNullOrBlank(), "$theme has no description")
        }
        val library = PuzzleLibrary(listOf(backRank))
        assertEquals(1, library.themeCounts["backRankMate"])
        assertNull(library.themeCounts["fork"])
    }

    @Test
    fun everyThemeHasBothNames() {
        val all = PuzzleThemes.motifs + PuzzleThemes.phases
        for (theme in all.keys) {
            for (language in Language.entries) {
                assertTrue(PuzzleThemes.label(theme, language).orEmpty().isNotBlank(), "$theme in $language")
            }
        }
        // Each language names every theme differently, so the filters never look alike.
        for (language in Language.entries) {
            val names = all.keys.map { PuzzleThemes.label(it, language) }
            assertEquals(names.size, names.toSet().size, "duplicate names in $language")
        }
        assertEquals("Clouage", PuzzleThemes.label("pin", Language.FRENCH))
        assertEquals("Pin", PuzzleThemes.label("pin", Language.ENGLISH))
        assertEquals("Skewer", PuzzleThemes.label("skewer", Language.ENGLISH))
        assertEquals("Rook endgame", PuzzleThemes.label("rookEndgame", Language.ENGLISH))
    }
}
