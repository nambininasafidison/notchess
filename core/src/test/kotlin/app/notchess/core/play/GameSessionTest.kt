package app.notchess.core.play

import app.notchess.core.EndReason
import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.MaterialChessEngine
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.engine.StopSignal
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class GameSessionTest {
    /** White queen on d1; d5 is defended by e6: Qxd5 hangs the queen. */
    private val queenTrap = "4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1"

    private class Recorder : SessionListener {
        val finished = mutableListOf<GameSummary>()
        var lastSnapshot: SessionSnapshot? = null
        override fun onProgress(snapshot: SessionSnapshot) {
            lastSnapshot = snapshot
        }
        override fun onFinished(summary: GameSummary) {
            finished += summary
        }
    }

    /** The material engine, with every search it was asked for. */
    private class Counting : ChessEngine {
        val inner = MaterialChessEngine()
        val requests = mutableListOf<SearchRequest>()
        var closed = false
        override val name = "Counting"
        override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult {
            requests += request
            return inner.search(request, stop)
        }
        override suspend fun newGame() {}
        override fun close() {
            closed = true
        }
    }

    private fun TestScope.session(
        config: GameConfig,
        recorder: Recorder = Recorder(),
        engine: ChessEngine = MaterialChessEngine(),
        restore: SessionSnapshot? = null,
    ) = GameSession(EngineFactory { engine }, config, this, recorder, Random(1), restore = restore)

    @Test
    fun theOpponentRepliesWithoutAnalysingThePlayersMove() = runTest {
        val engine = Counting()
        val s = session(GameConfig(Side.WHITE, 1500, startFen = queenTrap), engine = engine)
        s.start()
        advanceUntilIdle()
        assertEquals(Phase.PLAYER_TURN, s.state.value.phase)
        assertTrue(engine.requests.isEmpty(), "nothing is searched while the player thinks")

        s.play(Move.fromUci("d1d5"))
        assertEquals(Phase.OPPONENT_TURN, s.state.value.phase, "Stockfish answers at once: no coach in between")
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.PLAYER_TURN, state.phase)
        assertEquals(Move.fromUci("e6d5"), state.lastMove, "Stockfish punishes the blunder")
        assertEquals(1, engine.requests.size, "only Stockfish's own move was searched: ${engine.requests}")
        assertEquals(0, state.aids)
    }

    @Test
    fun mateEndsARatedWinAndFreesTheEngine() = runTest {
        val recorder = Recorder()
        val engine = Counting()
        val s = session(GameConfig(Side.WHITE, 1500, startFen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1"), recorder, engine)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("f7g7"))
        advanceUntilIdle()
        assertEquals(Phase.OVER, s.state.value.phase)
        val summary = recorder.finished.single()
        assertEquals(1.0, summary.playerScore)
        assertTrue(summary.rated)
        assertEquals(EndReason.CHECKMATE, summary.result.reason)
        assertTrue(engine.requests.isEmpty())
        assertTrue(engine.closed, "the game is over: its engine is closed")
    }

    @Test
    fun resigningEndsAnUnratedLossAfterHelp() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500), recorder)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("e2e4"))
        advanceUntilIdle()
        s.undo()
        advanceUntilIdle()
        s.resign()
        advanceUntilIdle()
        val summary = recorder.finished.single()
        assertEquals(0.0, summary.playerScore)
        assertFalse(summary.rated, "taking a move back counts as help")
        assertEquals(1, summary.aids)
        assertEquals(EndReason.RESIGNATION, summary.result.reason)
        assertEquals(Phase.OVER, s.state.value.phase)
    }

    @Test
    fun aGameLeftBeforeTheFirstMoveIsCalledOff() = runTest {
        for (side in Side.entries) {
            val recorder = Recorder()
            val engine = Counting()
            val s = session(GameConfig(side, 1500), recorder, engine)
            s.start()
            advanceUntilIdle()
            assertTrue(s.state.value.canAbort, "$side has not moved yet")
            assertTrue(s.abort())
            advanceUntilIdle()
            assertEquals(Phase.OVER, s.state.value.phase)
            assertEquals(null, s.state.value.summary)
            assertTrue(recorder.finished.isEmpty(), "no result, nothing to rate")
        }
    }

    @Test
    fun aGameStartedIsResignedNotCalledOff() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500), recorder)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("e2e4"))
        advanceUntilIdle()
        assertFalse(s.state.value.canAbort)
        assertFalse(s.abort())
        s.resign()
        advanceUntilIdle()
        assertTrue(recorder.finished.single().rated)
    }

    @Test
    fun aLossWithoutAMoveIsNeverRated() = runTest {
        val recorder = Recorder()
        val s = session(GameConfig(Side.WHITE, 1500), recorder)
        s.start()
        advanceUntilIdle()
        s.resign()
        advanceUntilIdle()
        assertFalse(recorder.finished.single().rated)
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
        assertEquals(Phase.PLAYER_TURN, s.state.value.phase)
    }

    @Test
    fun undoWhileStockfishThinksTakesBackTheMoveJustPlayed() = runTest {
        val release = CompletableDeferred<Unit>()
        val slow = object : ChessEngine {
            val inner = MaterialChessEngine()
            override val name = "Slow"
            override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult {
                release.await()
                return inner.search(request, stop)
            }
            override suspend fun newGame() {}
            override fun close() {}
        }
        val s = session(GameConfig(Side.WHITE, 1500), engine = slow)
        s.start()
        advanceUntilIdle()
        s.play(Move.fromUci("e2e4"))
        runCurrent()
        assertEquals(Phase.OPPONENT_TURN, s.state.value.phase)
        assertTrue(s.state.value.canUndo)
        s.undo()
        release.complete(Unit)
        advanceUntilIdle()
        val state = s.state.value
        assertEquals(Phase.PLAYER_TURN, state.phase)
        assertTrue(state.moves.isEmpty(), "the cancelled reply is not played: ${state.moves}")
        assertEquals(1, state.aids)
    }

    @Test
    fun hintShowsThePieceThenTheMove() = runTest {
        val engine = Counting()
        val s = session(GameConfig(Side.WHITE, 1500, startFen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1"), engine = engine)
        s.start()
        advanceUntilIdle()
        s.hint()
        advanceUntilIdle()
        val first = assertNotNull(s.state.value.hint)
        assertNull(first.move)
        assertFalse(s.state.value.hintPending)
        s.hint()
        advanceUntilIdle()
        val second = assertNotNull(s.state.value.hint)
        assertEquals(first.from, second.move!!.from)
        assertEquals(1, s.state.value.aids, "only one hint counted per position")
        assertEquals(1, engine.requests.size, "the second press reuses the first search")
        assertEquals(SessionTiming().hintDepth, engine.requests.single().limits.depth)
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
        assertEquals(saved, decoded)

        val restored = session(decoded.config, restore = decoded)
        restored.start()
        advanceUntilIdle()
        assertEquals(2, restored.state.value.moves.size)
        assertEquals(Phase.PLAYER_TURN, restored.state.value.phase)
    }

    @Test
    fun aSaveFromBeforeTheChangeStillResumes() {
        val old = "partie-v1\nside=b\nelo=1350\ncoach=1\nmoves=e2e4 e7e5 g1f3\naids=1\njudged=1:BEST:100.00"
        val decoded = assertNotNull(SessionSnapshot.decode(old))
        assertEquals(GameConfig(Side.BLACK, 1350), decoded.config)
        assertEquals(listOf("e2e4", "e7e5", "g1f3"), decoded.moves)
        assertEquals(1, decoded.aids)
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
    fun snapshotDecodeRejectsGarbage() {
        assertNull(SessionSnapshot.decode(""))
        assertNull(SessionSnapshot.decode("other-format\nside=w"))
        assertNull(SessionSnapshot.decode("partie-v1\nside=w"))
    }
}
