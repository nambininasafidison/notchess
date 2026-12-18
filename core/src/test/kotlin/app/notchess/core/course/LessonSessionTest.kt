package app.notchess.core.course

import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.engine.MaterialChessEngine
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Sample steps of every kind, for the tests (the real content lives in lessons/). */
object SampleLessons {
    private fun t(text: String) = LocalizedText(text, text)

    val show = LessonStep.Show("7k/8/8/8/8/8/R7/1R4K1 w - - 0 1", t("Two rooks"), arrows = listOf("b1b7"), highlights = listOf("h8"))

    /** Ladder mate in 2: 1.Rb7 Kg8 2.Ra8# (or 1.Ra7). */
    val ladder = LessonStep.FindMove(
        fen = "7k/8/8/8/8/8/R7/1R4K1 w - - 0 1",
        prompt = t("Mate in 2"),
        line = listOf("b1b7", "h8g8", "a2a8"),
        explanation = t("The ladder"),
        hint = t("Cut the king off"),
        alsoAccepted = listOf("a2a7"),
    )

    /** Rook takes two stars; Ra8 would give check. */
    val collect = LessonStep.Collect("7k/8/8/8/8/8/8/R6K w - - 0 1", t("Take the stars"), listOf("a5", "e5"), maxMoves = 3)

    val repertoire = LessonStep.FindMove(
        fen = Position.START.toFen(),
        prompt = t("Your opening"),
        line = listOf("e2e4", "e7e5", "g1f3"),
        explanation = t("The center, then a knight"),
        repertoire = true,
    )

    /** Mate in 2 against the engine: 1.Kb6+ Kb8 2.Qh8#. */
    val mate = LessonStep.PlayOut("k7/8/2K5/8/8/8/8/7Q w - - 0 1", t("Mate him"), PlayGoal.MATE, engineElo = 1500, maxMoves = 3)

    val lesson = Lesson("w01-01", listOf(show, ladder, collect, repertoire, mate))
}

class LessonSessionTest {
    private fun m(uci: String) = Move.fromUci(uci)

    @Test
    fun showThenContinue() {
        val s = LessonSession(SampleLessons.lesson)
        assertEquals(StepPhase.WATCH, s.phase)
        assertNull(s.movableSide)
        assertIs<LessonAnswer.Ignored>(s.play(m("b1b7")))
        assertTrue(s.next())
        assertEquals(1, s.index)
        assertEquals(StepPhase.PLAY, s.phase)
        assertEquals(Side.WHITE, s.movableSide)
    }

    @Test
    fun findTheMoveWithAReplyAWrongMoveAndARetry() {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.ladder)))
        // A wrong move: not played, counted, the hint shows.
        val start = s.position
        assertIs<LessonAnswer.Wrong>(s.play(m("g1f2")))
        assertEquals(StepPhase.WRONG, s.phase)
        assertEquals(start, s.position)
        assertEquals(1, s.mistakes)
        assertEquals(m("g1f2"), s.rejectedMove)
        s.retry()
        assertEquals(StepPhase.PLAY, s.phase)
        assertEquals(Squares.parse("b1"), s.hint())
        // The right move: the opponent's reply comes at once.
        val right = s.play(m("b1b7"))
        assertEquals(LessonAnswer.Right(m("b1b7"), m("h8g8")), right)
        assertEquals(m("h8g8"), s.lastMove)
        assertEquals(StepPhase.PLAY, s.phase)
        assertIs<LessonAnswer.Solved>(s.play(m("a2a8")))
        assertEquals(StepPhase.DONE, s.phase)
        assertTrue(s.position.isCheckmate)
        assertTrue(s.isFinished)
        assertFalse(s.next())
        assertEquals(1, s.mistakes)
    }

    @Test
    fun alsoAcceptedFirstMoveEndsTheStep() {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.ladder)))
        assertIs<LessonAnswer.Solved>(s.play(m("a2a7")))
        assertEquals(StepPhase.DONE, s.phase)
        assertEquals(0, s.mistakes)
    }

    @Test
    fun anyMateIsAcceptedAtTheLastMove() {
        val step = SampleLessons.ladder.copy(fen = "7k/1Q6/6K1/8/8/8/8/8 w - - 0 1", line = listOf("b7b8"), alsoAccepted = emptyList())
        // Qb8# is the line; Qh7# is a mate too.
        val s = LessonSession(Lesson("x", listOf(step)))
        assertIs<LessonAnswer.Solved>(s.play(m("b7h7")))
        assertTrue(s.position.isCheckmate)
    }

    @Test
    fun theSolutionCanBeShownAndCountsAsOneMistake() {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.ladder)))
        assertIs<LessonAnswer.Right>(s.showSolution())
        assertEquals(1, s.mistakes)
        assertIs<LessonAnswer.Solved>(s.showSolution())
        assertEquals(1, s.mistakes, "a single mistake for the step")
        assertEquals(StepPhase.DONE, s.phase)
    }

    @Test
    fun collectTakesStarsRefusesChecksAndFailsOutOfMoves() {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.collect)))
        assertEquals(setOf(Squares.parse("a5"), Squares.parse("e5")), s.stars)
        assertEquals(3, s.movesLeft)
        // Ra8 gives check: refused, nothing changes.
        assertIs<LessonAnswer.Refused>(s.play(m("a1a8")))
        assertEquals(3, s.movesLeft)
        assertEquals(Side.WHITE, s.position.sideToMove)
        // The other side never moves: it is White's turn again after each move.
        assertEquals(LessonAnswer.Collected(m("a1a5"), star = true), s.play(m("a1a5")))
        assertEquals(Side.WHITE, s.position.sideToMove)
        assertEquals(2, s.movesLeft)
        assertEquals(LessonAnswer.Collected(m("a5a4"), star = false), s.play(m("a5a4")))
        assertIs<LessonAnswer.Failed>(s.play(m("a4b4")))
        assertEquals(StepPhase.FAILED, s.phase)
        assertEquals(1, s.mistakes)
        s.retry()
        assertEquals(StepPhase.PLAY, s.phase)
        assertEquals(3, s.movesLeft)
        assertEquals(2, s.stars.size)
        s.play(m("a1a5"))
        assertIs<LessonAnswer.Solved>(s.play(m("a5e5")))
        assertEquals(StepPhase.DONE, s.phase)
    }

    @Test
    fun aSoundMoveOffTheRepertoireIsNotAMistake() {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.repertoire)))
        assertEquals(LessonAnswer.OffBook(m("d2d4"), m("e2e4")), s.play(m("d2d4")))
        assertEquals(StepPhase.CHECKING, s.phase)
        assertNull(s.movableSide)
        s.resolveOffBook(sound = true)
        assertEquals(StepPhase.OFF_BOOK, s.phase)
        assertEquals(0, s.mistakes)
        assertEquals(Position.START, s.position)
        // An unsound one is a mistake.
        s.play(m("g2g4"))
        s.resolveOffBook(sound = false)
        assertEquals(StepPhase.WRONG, s.phase)
        assertEquals(1, s.mistakes)
        assertIs<LessonAnswer.Right>(s.play(m("e2e4")))
        assertIs<LessonAnswer.Solved>(s.play(m("g1f3")))
    }

    @Test
    fun repertoireJudgeUsesTheEngine() = runBlocking {
        val engine = MaterialChessEngine()
        assertTrue(RepertoireJudge.isSound(engine, Position.START, m("d2d4")))
        val scandinavian = Position.fromFen("rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2")
        assertTrue(RepertoireJudge.isSound(engine, scandinavian, m("b1c3")))
        assertFalse(RepertoireJudge.isSound(engine, scandinavian, m("d1g4")), "the queen hangs")
    }

    @Test
    fun playOutAgainstTheEngineToMate() = runBlocking {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.mate)))
        val game = assertNotNull(s.playOut)
        assertEquals(StepPhase.PLAY, s.phase)
        assertIs<LessonAnswer.Played>(s.play(m("c6b6")))
        assertEquals(StepPhase.ENGINE, s.phase)
        assertNull(s.movableSide)
        val reply = PlayOutEngine.reply(MaterialChessEngine(), SampleLessons.mate.fen, game.game.uciMoves(), 1500)
        assertEquals(m("a8b8"), reply, "the only move")
        assertIs<LessonAnswer.Played>(s.playEngine(reply!!))
        assertEquals(StepPhase.PLAY, s.phase)
        assertEquals(2, game.movesLeft)
        assertIs<LessonAnswer.Solved>(s.play(m("h1h8")))
        assertEquals(PlayOutReason.MATE_GIVEN, game.outcome)
    }

    @Test
    fun playOutCanBeResignedAndRetried() {
        val s = LessonSession(Lesson("x", listOf(SampleLessons.mate)))
        s.play(m("c6b6"))
        s.resign()
        assertEquals(StepPhase.FAILED, s.phase)
        assertEquals(PlayOutReason.RESIGNED, s.playOut?.outcome)
        s.retry()
        assertEquals(StepPhase.PLAY, s.phase)
        assertEquals(Position.fromFen(SampleLessons.mate.fen), s.position)
        assertEquals(0, s.playOut?.playerMoves)
    }

    @Test
    fun aWholeLesson() {
        val s = LessonSession(SampleLessons.lesson)
        s.next()
        s.play(m("b1b7")); s.play(m("a2a8"))
        assertTrue(s.next())
        s.play(m("a1a5")); s.play(m("a5e5"))
        assertTrue(s.next())
        s.play(m("e2e4")); s.play(m("g1f3"))
        assertTrue(s.next())
        s.play(m("c6b6")); s.playEngine(m("a8b8")); s.play(m("h1h8"))
        assertTrue(s.isFinished)
        assertFalse(s.next())
        assertEquals(0, s.mistakes)
    }
}

class PlayOutGameTest {
    private fun m(uci: String) = Move.fromUci(uci)
    private fun t(text: String) = LocalizedText(text, text)
    private fun game(fen: String, goal: PlayGoal, maxMoves: Int = 50) = PlayOutGame(LessonStep.PlayOut(fen, t("go"), goal, maxMoves = maxMoves))

    @Test
    fun mateOutOfMovesAndDraws() {
        val g = game("k7/8/2K5/8/8/8/8/7Q w - - 0 1", PlayGoal.MATE, maxMoves = 1)
        assertEquals(PlayOutReason.OUT_OF_MOVES, g.play(m("c6b6")))
        val stalemate = game("k7/8/1Q6/8/8/8/8/K7 w - - 0 1", PlayGoal.MATE)
        assertEquals(PlayOutReason.DRAWN, stalemate.play(m("a1a2")), "a waiting move stalemates")
    }

    @Test
    fun promoteAndKeepThePiece() {
        val kept = game("8/1P6/8/8/8/8/8/K6k w - - 0 1", PlayGoal.PROMOTE)
        assertNull(kept.play(m("b7b8q")), "the promotion has to survive the reply")
        assertEquals(PlayOutReason.PROMOTED, kept.play(m("h1g2")))

        val lost = game("8/Pk6/8/8/8/8/8/K7 w - - 0 1", PlayGoal.PROMOTE)
        assertNull(lost.play(m("a7a8q")))
        assertEquals(PlayOutReason.PIECE_LOST, lost.play(m("b7a8")))

        val noPawns = game("8/8/8/8/8/8/Pk6/7K w - - 0 1", PlayGoal.PROMOTE)
        assertNull(noPawns.play(m("h1h2")))
        assertEquals(PlayOutReason.NO_PAWNS, noPawns.play(m("b2a2")))
    }

    @Test
    fun holdTheDraw() {
        val bare = game("8/8/8/8/8/8/r7/K6k w - - 0 1", PlayGoal.DRAW)
        assertEquals(PlayOutReason.HELD, bare.play(m("a1a2")), "insufficient material")

        val survive = game("4k3/8/8/8/8/8/r7/4K3 w - - 0 1", PlayGoal.DRAW, maxMoves = 2)
        assertNull(survive.play(m("e1f1")))
        assertNull(survive.play(m("e8e7")))
        assertNull(survive.play(m("f1g1")))
        assertEquals(PlayOutReason.HELD, survive.play(m("e7e6")))

        val mated = game("k7/8/8/8/8/1r6/r7/7K w - - 0 1", PlayGoal.DRAW)
        assertNull(mated.play(m("h1g1")))
        assertEquals(PlayOutReason.MATED, mated.play(m("b3b1")))

        val queened = game("k7/8/8/8/8/8/1p6/7K w - - 0 1", PlayGoal.DRAW)
        assertNull(queened.play(m("h1g2")))
        assertNull(queened.play(m("b2b1q")))
        assertEquals(PlayOutReason.OPPONENT_PROMOTED, queened.play(m("g2f3")))

        val taken = game("k7/8/8/8/8/8/1p6/4R2K w - - 0 1", PlayGoal.DRAW)
        assertNull(taken.play(m("h1g2")))
        assertNull(taken.play(m("b2b1q")))
        assertNull(taken.play(m("e1b1")), "the new queen is taken at once")
    }

    @Test
    fun theEngineAlwaysPlaysALegalMove() = runBlocking {
        val engine = MaterialChessEngine()
        val fen = "4k3/8/8/8/8/8/r7/4K3 w - - 0 1"
        repeat(5) {
            val move = PlayOutEngine.reply(engine, fen, listOf("e1f1"), elo = 400)
            assertNotNull(move)
            assertTrue(Position.fromFen(fen).playUci("e1f1")!!.isLegal(move))
        }
        assertNull(PlayOutEngine.reply(engine, "k7/1Q6/1K6/8/8/8/8/8 b - - 0 1", emptyList(), 1500), "mated: no move")
    }
}

class DrillTest {
    @Test
    fun aMistakeToReplay() {
        val drill = assertNotNull(MistakeDrill.of("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1", Move.fromUci("a1a8")))
        assertEquals(Side.WHITE, drill.playerSide)
        assertEquals(Squares.parse("a1"), drill.hint())
        assertIs<app.notchess.core.puzzle.PuzzleAnswer.Wrong>(drill.play(Move.fromUci("g1f1")))
        assertTrue(drill.failed)
        assertFalse(drill.isSolved)
        assertIs<app.notchess.core.puzzle.PuzzleAnswer.Solved>(drill.play(Move.fromUci("a1a8")))
        assertTrue(drill.isSolved)
        assertNull(MistakeDrill.of("not a fen", Move.fromUci("a1a8")))
        assertNull(MistakeDrill.of("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1", Move.fromUci("a1h8")), "illegal move")
    }

    @Test
    fun scoreCountsSolvedPositionsOnly() {
        var score = DrillScore(goal = 3)
        score = score.onSolved(firstTry = true).onReplaced().onSolved(firstTry = false)
        assertFalse(score.isComplete)
        score = score.onSolved(firstTry = true)
        assertTrue(score.isComplete)
        assertEquals(2, score.clean)
        assertEquals(1, score.replaced)
    }

    @Test
    fun practiceCountsFirstTriesOnly() {
        var score = DrillScore(goal = 2, rule = DrillRule.FIRST_TRY)
        score = score.onSolved(firstTry = false).onReplaced().onSolved(firstTry = true)
        assertEquals(1, score.counted)
        assertFalse(score.isComplete)
        score = score.onSolved(firstTry = true)
        assertTrue(score.isComplete && score.isPassed)
    }

    @Test
    fun aTestIsPassedWithItsMark() {
        val test = Curriculum.drillScore(Curriculum.stage("w01-14")!!)
        assertEquals(DrillRule.TEST, test.rule)
        assertEquals(Curriculum.MASTERY_POSITIONS, test.goal)
        // 7 right, 3 wrong (one shown): passed after the 10th.
        var score = (1..7).fold(test) { s, _ -> s.onSolved(firstTry = true) }
        score = score.onSolved(firstTry = false).onSolved(firstTry = false)
        assertFalse(score.isComplete)
        score = score.onReplaced()
        assertTrue(score.isComplete && score.isPassed)
        // A fourth miss ends the test at once: the mark is out of reach.
        val failed = (1..4).fold(test) { s, _ -> s.onSolved(firstTry = false) }
        assertTrue(failed.isComplete)
        assertFalse(failed.isPassed)
        assertEquals(DrillRule.FIRST_TRY, Curriculum.drillScore(Curriculum.stage("w01-05")!!).rule)
        assertEquals(DrillRule.SOLVED, Curriculum.drillScore(Curriculum.stage("w01-11")!!).rule, "the review")
    }
}
