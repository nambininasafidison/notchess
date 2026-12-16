package app.chesscoach.core.play

import app.chesscoach.core.EndReason
import app.chesscoach.core.Move
import app.chesscoach.core.Side
import app.chesscoach.core.coach.Emphasis
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.engine.EngineException
import app.chesscoach.core.engine.EngineFactory
import app.chesscoach.core.engine.MaterialChessEngine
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
    /** Dame blanche d1 ; d5 est défendu par e6 : Dxd5 laisse la dame. */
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
        assertEquals("Dxd5", feedback.san)
        assertEquals("exd5", feedback.refutationSan)
        assertTrue(feedback.explanation.any { it.emphasis == Emphasis.THREAT && it.text == "exd5" })
        assertTrue(feedback.explanation.joinToString("") { it.text }.contains("prend ta dame"))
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
        assertEquals(Phase.PLAYER_TURN, after.phase, "Stockfish a répondu, c'est de nouveau à toi")
        assertEquals(2, after.moves.size)
        assertTrue(after.judged[0]!!.quality.ordinal <= MoveQuality.GOOD.ordinal)
        assertTrue(after.feedback!!.stale)

        s.resign()
        advanceUntilIdle()
        val summary = recorder.finished.single()
        assertEquals(0.0, summary.playerScore)
        assertFalse(summary.rated, "rejouer un coup est une aide")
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
        assertEquals("Échec et mat !", state.feedback?.explanation?.single()?.text)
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
        assertFalse(state.canUndo, "rien à reprendre avant ton premier coup")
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
        assertEquals(1, s.state.value.aids, "un seul indice compté par position")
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
        val s = GameSession(EngineFactory { throw EngineException("Stockfish introuvable") }, GameConfig(Side.WHITE, 800), this)
        s.start()
        advanceUntilIdle()
        assertEquals(Phase.ENGINE_ERROR, s.state.value.phase)
        assertEquals("Stockfish introuvable", s.state.value.error)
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
        assertEquals(MoveQuality.BLUNDER, state.judged[0]?.quality, "le coup est quand même jugé")
        assertEquals(1, recorder.reviews.size, "et l'erreur part en révision")
    }

    @Test
    fun snapshotDecodeRejectsGarbage() {
        assertNull(SessionSnapshot.decode(""))
        assertNull(SessionSnapshot.decode("autre-format\nside=w"))
        assertNull(SessionSnapshot.decode("partie-v1\nside=w"))
    }
}
