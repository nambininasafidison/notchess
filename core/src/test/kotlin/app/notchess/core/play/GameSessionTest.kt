package app.notchess.core.play

import app.notchess.core.frenchSpacing
import app.notchess.core.EndReason
import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.coach.Emphasis
import app.notchess.core.coach.Score
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.PvLine
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.engine.StopSignal
import app.notchess.core.coach.MoveQuality
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.MaterialChessEngine
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameSessionTest {
    /** White queen on d1; d5 is defended by e6: Qxd5 hangs the queen. */
    private val queenTrap = "4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1"

    private class Recorder : SessionListener {
        val reviews = mutableListOf<ReviewItem>()
        val finished = mutableListOf<GameSummary>()
        var lastSnapshot: SessionSnapshot? = null
        override fun onReview(item: ReviewItem) {
            reviews += item
        }
        override fun onProgress(snapshot: SessionSnapshot) {
            lastSnapshot = snapshot
        }
        override fun onFinished(summary: GameSummary) {
            finished += summary
        }
    }

    private fun TestScope.session(
        config: GameConfig,
        recorder: Recorder = Recorder(),
        engine: MaterialChessEngine = MaterialChessEngine(),
        restore: SessionSnapshot? = null,
    ) = GameSession(EngineFactory { engine }, config, this, recorder, Random(1), restore = restore)

    /**
     * Engine with two opinions: the material engine for quick searches and, at
     * double-check depths, a deep opinion on the position after the move ([deepAfter],
     * from Black's point of view) when given.
     */
    private class SecondOpinion(private val deepAfter: Score?) : ChessEngine {
        private val inner = MaterialChessEngine()
        val depths = mutableListOf<Int?>()
        override val name = "Second opinion"
        override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult {
            depths += request.limits.depth
            val quick = inner.search(request, stop)
            val deep = (request.limits.depth ?: 0) >= SessionTiming().verifyDepth
            val blackToMove = request.moves.size % 2 == 1
            if (!deep) return quick
            return if (deepAfter != null && blackToMove) {
                SearchResult(quick.bestMove, listOf(PvLine(1, 22, deepAfter, listOfNotNull(quick.bestMove))))
            } else {
                SearchResult(quick.bestMove, quick.lines.map { it.copy(depth = 22) })
            }
        }
        override suspend fun newGame() {}
        override fun close() {}
    }

    @Test
    fun aBlunderIsRecheckedDeeperBeforeBeingAnnounced() = runTest {
        val engine = SecondOpinion(deepAfter = null)
        val recorder = Recorder()
        val s = GameSession(EngineFactory { engine }, GameConfig(Side.WHITE, 1500, startFen = queenTrap), this, recorder, Random(1))
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("d1d5"))
        advanceUntilIdle()
        assertEquals(MoveQuality.BLUNDER, s.state.value.feedback?.quality)
        assertEquals(Phase.FEEDBACK, s.state.value.phase)
        // The analysis made while thinking is already deep enough; the position after is rechecked.
        assertEquals(listOf<Int?>(30, 16, SessionTiming().verifyDepth), engine.depths.toList())
        assertEquals(1, recorder.reviews.size)
    }

    @Test
    fun aFalseAlarmIsNotAnnounced() = runTest {
        // The quick analysis sees the queen lost; the deep one says White keeps +7.
        val engine = SecondOpinion(deepAfter = Score.Centipawns(-700))
        val recorder = Recorder()
        val s = GameSession(EngineFactory { engine }, GameConfig(Side.WHITE, 1500, startFen = queenTrap), this, recorder, Random(1))
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("d1d5"))
        advanceUntilIdle()
        val quality = s.state.value.judged[0]?.quality
        assertTrue(quality != null && !quality.isError, "no mistake after the double-check: $quality")
        assertTrue(recorder.reviews.isEmpty(), "no review for a false alarm")
    }

    @Test
    fun aGoodMoveNeedsNoDoubleCheck() = runTest {
        val engine = SecondOpinion(deepAfter = null)
        val s = GameSession(EngineFactory { engine }, GameConfig(Side.WHITE, 1500, startFen = queenTrap), this, Recorder(), Random(1))
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("e1e2"))
        advanceUntilIdle()
        assertTrue(engine.depths.none { it == SessionTiming().verifyDepth }, "no needless deep search: ${engine.depths}")
    }

    @Test
    fun blunderPausesTheGameAndCanBeReplayed() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500, startFen = queenTrap), recorder)
        s.start()
        advanceUntilIdle()
        assertEquals(Phase.PLAYER_TURN, s.state.value.phase)

        s.play(Move.fromUci("d1d5"))
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.FEEDBACK, state.phase)
        val feedback = assertNotNull(state.feedback)
        assertEquals(MoveQuality.BLUNDER, feedback.quality)
        assertTrue(feedback.pausing)
        assertEquals("Dxd5", feedback.san(Language.FRENCH))
        assertEquals("Qxd5", feedback.san(Language.ENGLISH))
        assertEquals("exd5", feedback.refutationSan(Language.FRENCH))
        assertEquals(Move.fromUci("e6d5"), feedback.refutation)
        val french = feedback.explanation(Language.FRENCH)
        assertTrue(french.any { it.emphasis == Emphasis.THREAT && it.text == "exd5" })
        assertTrue(french.joinToString("") { it.text }.contains("prend ta dame"))
        // The same feedback follows a change of language.
        assertTrue(feedback.explanation(Language.ENGLISH).joinToString("") { it.text }.contains("takes your queen"))
        assertEquals(1, recorder.reviews.size)
        assertEquals(queenTrap, recorder.reviews.single().fen)
        assertEquals(Move.fromUci("d1d5"), recorder.reviews.single().played)
        assertEquals(MoveQuality.BLUNDER, state.judged[0]?.quality)

        s.retry()
        advanceUntilIdle()
        val back = s.state.value
        assertEquals(Phase.PLAYER_TURN, back.phase)
        assertTrue(back.moves.isEmpty())
        assertNull(back.feedback)
        assertEquals(1, back.aids)
        assertTrue(back.judged.isEmpty())

        s.play(Move.fromUci("d1d2"))
        advanceUntilIdle()
        val after = s.state.value
        assertEquals(Phase.PLAYER_TURN, after.phase, "Stockfish replied, it is the player's turn again")
        assertEquals(2, after.moves.size)
        assertTrue(after.judged[0]!!.quality.ordinal <= MoveQuality.GOOD.ordinal)
        assertTrue(after.feedback!!.stale)

        s.resign()
        advanceUntilIdle()
        val summary = recorder.finished.single()
        assertEquals(0.0, summary.playerScore)
        assertFalse(summary.rated, "retrying a move counts as help")
        assertEquals(EndReason.RESIGNATION, summary.result.reason)
    }

    @Test
    fun continueLetsTheOpponentPunish() = runTest {
        val s = session(GameConfig(Side.WHITE, 1500, startFen = queenTrap))
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("d1d5"))
        advanceUntilIdle()
        s.continueGame()
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.PLAYER_TURN, state.phase)
        assertEquals(Move.fromUci("e6d5"), state.lastMove)
        assertEquals(0, state.aids)
    }

    @Test
    fun mateEndsARatedWin() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500, startFen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1"), recorder)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("f7g7"))
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.OVER, state.phase)
        assertEquals(MoveQuality.BEST, state.judged[0]?.quality)
        assertEquals(frenchSpacing("Échec et mat !"), state.feedback?.explanation(Language.FRENCH)?.single()?.text)
        assertEquals("Checkmate!", state.feedback?.explanation(Language.ENGLISH)?.single()?.text)
        val summary = recorder.finished.single()
        assertEquals(1.0, summary.playerScore)
        assertTrue(summary.rated)
        assertEquals(100.0, summary.accuracy!!, 0.5)
    }

    @Test
    fun blackPlayerWaitsForStockfishFirst() = runTest {
        val s = session(GameConfig(Side.BLACK, 400))
        s.start()
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.PLAYER_TURN, state.phase)
        assertEquals(1, state.moves.size)
        assertEquals(Side.WHITE, state.moves.single().side)
        assertFalse(state.canUndo, "nothing to take back before the first move")
    }

    @Test
    fun undoTakesBackAFullMove() = runTest {
        val s = session(GameConfig(Side.WHITE, 1500))
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("e2e4"))
        advanceUntilIdle()
        assertEquals(2, s.state.value.moves.size)
        assertTrue(s.state.value.canUndo)
        s.undo()
        advanceUntilIdle()
        assertTrue(s.state.value.moves.isEmpty())
        assertEquals(1, s.state.value.aids)
    }

    @Test
    fun hintShowsThePieceThenTheMove() = runTest {
        val s = session(GameConfig(Side.WHITE, 1500, startFen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1"))
        s.start()
        advanceUntilIdle()
        s.hint()
        advanceUntilIdle()
        val first = assertNotNull(s.state.value.hint)
        assertNull(first.move)
        s.hint()
        advanceUntilIdle()
        val second = assertNotNull(s.state.value.hint)
        assertEquals(first.from, second.move!!.from)
        assertEquals(1, s.state.value.aids, "only one hint counted per position")
    }

    @Test
    fun snapshotRoundTripRestoresTheGame() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500), recorder)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("e2e4"))
        advanceUntilIdle()
        val saved = assertNotNull(recorder.lastSnapshot)
        val decoded = assertNotNull(SessionSnapshot.decode(saved.encode()))
        assertEquals(saved, decoded.copy(judged = decoded.judged.mapValues { (_, j) -> j.copy(accuracy = saved.judged.getValue(0).accuracy) }))

        val restored = session(decoded.config, restore = decoded)
        restored.start()
        advanceUntilIdle()
        assertEquals(2, restored.state.value.moves.size)
        assertEquals(Phase.PLAYER_TURN, restored.state.value.phase)
        assertEquals(decoded.judged.keys, restored.state.value.judged.keys)
    }

    @Test
    fun brokenEngineShowsAnError() = runTest {
        val missing = LocalizedText("Stockfish not found", "Stockfish introuvable")
        val s = GameSession(EngineFactory { throw EngineException(missing) }, GameConfig(Side.WHITE, 800), this)
        s.start()
        advanceUntilIdle()
        assertEquals(Phase.ENGINE_ERROR, s.state.value.phase)
        assertEquals("Stockfish introuvable", s.state.value.error?.get(Language.FRENCH))
        assertEquals("Stockfish not found", s.state.value.error?.get(Language.ENGLISH))
    }

    @Test
    fun coachOffDoesNotPause() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500, coachEnabled = false, startFen = queenTrap), recorder)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("d1d5"))
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.PLAYER_TURN, state.phase)
        assertNull(state.feedback)
        assertEquals(MoveQuality.BLUNDER, state.judged[0]?.quality, "the move is judged anyway")
        assertEquals(1, recorder.reviews.size, "and the mistake goes to reviews")
    }

    @Test
    fun snapshotDecodeRejectsGarbage() {
        assertNull(SessionSnapshot.decode(""))
        assertNull(SessionSnapshot.decode("other-format\nside=w"))
        assertNull(SessionSnapshot.decode("partie-v1\nside=w"))
    }
}
