package app.notchess.core.play

import app.notchess.core.EndReason
import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.MaterialChessEngine
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.engine.StopSignal
import app.notchess.core.online.Speed
import app.notchess.core.online.TimeControl
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChessClockTest {
    @Test
    fun eachSideSpendsItsOwnTimeAndGetsTheIncrement() {
        val clock = ChessClock(TimeControl(3, 2))
        assertNull(clock.running, "nobody's time runs before the first move")
        clock.press(Side.WHITE, now = 1_000)
        assertEquals(Side.BLACK, clock.running)
        assertEquals(180_000, clock.remaining(Side.WHITE, 5_000), "no increment for a move made with the clock stopped")
        assertEquals(176_000, clock.remaining(Side.BLACK, 5_000))
        clock.press(Side.BLACK, now = 5_000)
        assertEquals(178_000, clock.remaining(Side.BLACK, 9_000), "4 s spent, 2 s added")
        assertEquals(176_000, clock.remaining(Side.WHITE, 9_000))
        clock.stop(9_000)
        assertNull(clock.running)
        assertEquals(176_000, clock.remaining(Side.WHITE, 99_000), "a stopped clock keeps its times")
    }

    @Test
    fun theFlagFallsAtZero() {
        val clock = ChessClock(TimeControl(1, 0), whiteMs = 500, blackMs = 60_000)
        clock.start(Side.WHITE, 0)
        assertNull(clock.flagged(499))
        assertEquals(Side.WHITE, clock.flagged(500))
        assertEquals(0, clock.remaining(Side.WHITE, 10_000), "never below zero")
        val state = clock.state(200)
        assertEquals(300, state.whiteMs)
        assertEquals(100, state.remaining(Side.WHITE, 400))
        assertEquals(60_000, state.remaining(Side.BLACK, 400))
    }

    @Test
    fun theEngineNeverSpendsMuchOfItsTime() {
        val blitz = TimeControl(3, 2)
        assertEquals(180_000L / 40 + 1_500, ChessClock.engineBudget(180_000, blitz))
        assertTrue(ChessClock.engineBudget(2_000, TimeControl(1, 0)) <= 500, "a quarter of what is left at most")
        assertEquals(30, ChessClock.engineBudget(40, TimeControl(1, 0)), "always a little time to answer")
    }

    @Test
    fun presetsCoverEverySpeed() {
        for ((speed, controls) in TimeControl.PRESETS) {
            assertTrue(controls.isNotEmpty())
            assertTrue(controls.all { it.speed == speed }, "$speed: $controls")
        }
        assertEquals(Speed.entries.toSet(), TimeControl.PRESETS.keys)
        assertNull(TimeControl.parse("0+0"))
        assertEquals(TimeControl(1, 0), TimeControl.parse("1+0"))
    }

    private class Recording : ChessEngine {
        val inner = MaterialChessEngine()
        val requests = mutableListOf<SearchRequest>()
        override val name = "recording"
        override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult {
            requests += request
            return inner.search(request, stop)
        }
        override suspend fun newGame() {}
        override fun close() {}
    }

    private fun TestScope.clocked(config: GameConfig, engine: ChessEngine = MaterialChessEngine(), restore: SessionSnapshot? = null) =
        GameSession(
            EngineFactory { engine },
            config,
            this,
            random = Random(1),
            timing = SessionTiming(now = { testScheduler.currentTime }),
            restore = restore,
        )

    @Test
    fun stockfishSpendsItsOwnTimeAndThePlayerCanLoseOnTime() = runTest {
        val engine = Recording()
        val s = clocked(GameConfig(Side.WHITE, 1500, timeControl = TimeControl(1, 0)), engine)
        s.start()
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(60_000, s.state.value.clock!!.whiteMs, "the clock waits for the first move")
        s.play(Move.fromUci("e2e4"))
        advanceTimeBy(2_000)
        runCurrent()
        val state = s.state.value
        assertEquals(Phase.PLAYER_TURN, state.phase)
        val clock = state.clock!!
        assertEquals(Side.WHITE, clock.running)
        assertTrue(clock.blackMs in 59_000..59_999, "Stockfish paid for its move: ${clock.blackMs}")
        assertTrue(engine.requests.single().limits.moveTimeMs!! <= 1_500, "${engine.requests.single().limits}")
        // The player does not move: the flag falls.
        advanceUntilIdle()
        val over = s.state.value
        assertEquals(Phase.OVER, over.phase)
        assertEquals(EndReason.TIMEOUT, over.result?.reason)
        assertEquals(Outcome.BLACK_WINS, over.result?.outcome)
        assertEquals(0, over.clock!!.whiteMs)
    }

    @Test
    fun aFlagAgainstALoneKingIsADraw() = runTest {
        val s = clocked(GameConfig(Side.WHITE, 1500, startFen = "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1", timeControl = TimeControl(1, 0)))
        s.start()
        advanceTimeBy(100)
        s.play(Move.fromUci("e2e3"))
        advanceUntilIdle()
        assertEquals(EndReason.TIMEOUT, s.state.value.result?.reason)
        assertEquals(Outcome.DRAW, s.state.value.result?.outcome, "Black cannot mate with a lone king")
    }

    @Test
    fun theClockIsSavedWithTheGame() = runTest {
        val config = GameConfig(Side.WHITE, 1500, timeControl = TimeControl(3, 2))
        val s = clocked(config)
        s.start()
        advanceTimeBy(100)
        s.play(Move.fromUci("e2e4"))
        advanceTimeBy(3_000)
        runCurrent()
        val saved = s.snapshot()
        s.close()
        val decoded = assertNotNull(SessionSnapshot.decode(saved.encode()))
        assertEquals(config, decoded.config)
        assertEquals(saved.clock!!.whiteMs, decoded.clock!!.whiteMs)
        assertEquals(saved.clock!!.blackMs, decoded.clock!!.blackMs)
        val resumed = clocked(decoded.config, restore = decoded)
        resumed.start()
        runCurrent()
        assertEquals(saved.clock!!.whiteMs, resumed.state.value.clock!!.remaining(Side.WHITE, testScheduler.currentTime))
        resumed.close()
    }
}
