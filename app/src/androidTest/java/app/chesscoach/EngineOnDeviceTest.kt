package app.chesscoach

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.chesscoach.core.Move
import app.chesscoach.core.Position
import app.chesscoach.core.coach.EngineSettings
import app.chesscoach.core.coach.Score
import app.chesscoach.core.engine.SearchLimits
import app.chesscoach.core.engine.SearchRequest
import app.chesscoach.platform.AndroidStockfish
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Le vrai Stockfish, livré dans l'APK, sur l'appareil. */
@RunWith(AndroidJUnit4::class)
class EngineOnDeviceTest {
    private val engines get() = AndroidStockfish(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun analysesWithSeveralLines() = runBlocking<Unit> {
        engines.start().use { engine ->
            val result = engine.search(
                SearchRequest(null, listOf("e2e4", "e7e5"), SearchLimits(depth = 12), EngineSettings.analysis(multiPv = 3)),
            )
            assertNotNull(result.bestMove)
            assertEquals(3, result.lines.size)
            assertTrue("profondeur ${result.depth}", result.depth >= 12)
        }
    }

    @Test
    fun findsMateInOne() = runBlocking<Unit> {
        engines.start().use { engine ->
            val result = engine.search(
                SearchRequest("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", emptyList(), SearchLimits(depth = 8), EngineSettings.analysis()),
            )
            assertEquals(Move.fromUci("d1d8"), result.bestMove)
            assertEquals(Score.Mate(1), result.score)
        }
    }

    @Test
    fun weakSettingsStillPlayLegalMoves() = runBlocking<Unit> {
        engines.start().use { engine ->
            for (elo in listOf(900, 1500, 2400)) {
                val settings = EngineSettings.forElo(elo)
                val result = engine.search(SearchRequest(null, emptyList(), settings.limits(), settings.options()))
                val move = result.bestMove
                assertNotNull("Elo $elo", move)
                assertTrue("Elo $elo : $move", Position.START.isLegal(move!!))
            }
        }
    }
}
