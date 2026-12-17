package app.notchess.core.engine

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.Score
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class UciEngineTest {
    private val engines = mutableListOf<UciEngine>()

    private fun fakeCommand(): List<String> {
        val java = File(System.getProperty("java.home"), "bin/java").path
        return listOf(java, "-cp", System.getProperty("java.class.path"), FakeUciMain::class.java.name)
    }

    private suspend fun startFake(): UciEngine =
        UciEngine.start(fakeCommand(), options = mapOf("Threads" to "1")).also { engines += it }

    @AfterTest
    fun closeAll() = engines.forEach { it.close() }

    @Test
    fun handshakeAndSearch() = runBlocking<Unit> {
        val engine = startFake()
        assertEquals("FakeFish 1", engine.name)
        val fen = "4k3/8/4p3/3p4/8/8/8/3QK3 w - - 0 1"
        val result = engine.search(SearchRequest(fen, emptyList(), SearchLimits(depth = 12), EngineSettings.analysis(3)))
        assertEquals(3, result.lines.size)
        assertEquals(listOf(1, 2, 3), result.lines.map { it.rank })
        assertEquals(12, result.depth)
        val best = assertNotNull(result.bestMove)
        assertTrue(Position.fromFen(fen).isLegal(best))
        assertTrue(best != Move.fromUci("d1d5"), "the fake engine does not hang its queen")
        // Back to a single line.
        val single = engine.search(SearchRequest(fen, emptyList(), SearchLimits(depth = 12), EngineSettings.analysis(1)))
        assertEquals(1, single.lines.size)
    }

    @Test
    fun stopSignalEndsALongSearch() = runBlocking<Unit> {
        val engine = startFake()
        val stop = StopSignal()
        val started = System.currentTimeMillis()
        launch {
            delay(300)
            stop.request()
        }
        val result = engine.search(SearchRequest(null, listOf("e2e4"), SearchLimits(moveTimeMs = 60_000)), stop)
        assertTrue(System.currentTimeMillis() - started < 10_000)
        assertNotNull(result.bestMove)
        assertTrue(stop.isRequested)
    }

    @Test
    fun cancellingASearchKeepsTheEngineInSync() = runBlocking<Unit> {
        val engine = startFake()
        val job = launch { engine.search(SearchRequest(null, emptyList(), SearchLimits(moveTimeMs = 60_000))) }
        delay(300)
        job.cancel()
        job.join()
        val next = engine.search(SearchRequest(null, listOf("e2e4", "e7e5"), SearchLimits(depth = 5)))
        assertTrue(Position.START.play(Move.fromUci("e2e4")).play(Move.fromUci("e7e5")).isLegal(next.bestMove!!))
    }

    @Test
    fun mateIsReported() = runBlocking<Unit> {
        val engine = startFake()
        val result = engine.search(SearchRequest("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1", emptyList(), SearchLimits(depth = 3)))
        assertEquals(Score.Mate(1), result.score)
        // Already mated position: no move.
        val mated = engine.search(SearchRequest("7k/6Q1/6K1/8/8/8/8/8 b - - 1 1", emptyList(), SearchLimits(depth = 3)))
        assertEquals(null, mated.bestMove)
        assertTrue(mated.lines.isEmpty())
    }

    @Test
    fun crashBecomesAnEngineException() = runBlocking<Unit> {
        val engine = startFake()
        val error = assertFailsWith<EngineException> {
            engine.search(SearchRequest(null, listOf("a2a3", "a7a6", "a3a4"), SearchLimits(depth = 3)))
        }
        assertTrue("arrêté" in error.text.french, error.text.french)
        assertTrue("stopped" in error.text.english, error.text.english)
        assertEquals(error.text.english, error.message)
        assertFailsWith<EngineException> { engine.search(SearchRequest(null, emptyList(), SearchLimits(depth = 1))) }
    }

    @Test
    fun missingBinaryIsReported() = runBlocking<Unit> {
        val error = assertFailsWith<EngineException> { UciEngine.start(listOf("/does/not/exist/stockfish")) }
        assertTrue("lancer" in error.text.french, error.text.french)
        assertTrue("launch" in error.text.english, error.text.english)
    }
}
