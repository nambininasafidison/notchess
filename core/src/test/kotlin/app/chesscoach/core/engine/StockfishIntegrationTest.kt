package app.chesscoach.core.engine

import app.chesscoach.core.Move
import app.chesscoach.core.Position
import app.chesscoach.core.Side
import app.chesscoach.core.coach.EngineSettings
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.coach.Score
import app.chesscoach.core.play.GameConfig
import app.chesscoach.core.play.GameSession
import app.chesscoach.core.play.Phase
import app.chesscoach.core.play.SessionTiming
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import kotlin.random.Random
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests avec le vrai Stockfish, compilé par `tools/build-stockfish.sh --host`.
 * Ignorés si le binaire et son réseau ne sont pas là, sauf avec REQUIRE_STOCKFISH=1 (CI).
 */
class StockfishIntegrationTest {
    private val dir = File(System.getProperty("stockfish.dir") ?: "build/stockfish-host")
    private val binary = File(dir, "stockfish")

    @BeforeTest
    fun requireStockfish() {
        val ready = binary.canExecute() && dir.listFiles().orEmpty().any { it.name.endsWith(".nnue") }
        if (System.getenv("REQUIRE_STOCKFISH") == "1") {
            assertTrue(ready, "Stockfish ou son réseau manque dans $dir")
        }
        assumeTrue("Stockfish non compilé (tools/build-stockfish.sh --host)", ready)
    }

    private val factory = EngineFactory {
        UciEngine.start(listOf(binary.path), workingDir = dir, options = mapOf("Threads" to "2", "Hash" to "32"))
    }

    @Test
    fun findsGoodMovesAndMates() = runBlocking<Unit> {
        factory.start().use { engine ->
            assertTrue(engine.name.startsWith("Stockfish"), engine.name)
            val opening = engine.search(SearchRequest(null, emptyList(), SearchLimits(depth = 14), EngineSettings.analysis(3)))
            assertEquals(3, opening.lines.size)
            assertTrue(opening.depth >= 14)
            val cp = (opening.score as Score.Centipawns).value
            assertTrue(cp in -80..120, "position initiale équilibrée : $cp")
            assertTrue(Position.START.isLegal(opening.bestMove!!))

            val mate = engine.search(SearchRequest("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1", emptyList(), SearchLimits(depth = 10)))
            assertEquals(Score.Mate(1), mate.score)
            assertTrue(mate.bestMove in listOf(Move.fromUci("f7g7"), Move.fromUci("f7f8")))

            // Une dame en prise : Stockfish la prend.
            val hanging = engine.search(
                SearchRequest(null, listOf("e2e4", "e7e5", "d1h5", "b8c6", "h5e5"), SearchLimits(depth = 12)),
            )
            assertEquals(Move.fromUci("c6e5"), hanging.bestMove)
        }
    }

    @Test
    fun limitedStrengthAndSampling() = runBlocking<Unit> {
        factory.start().use { engine ->
            for (elo in listOf(300, 900, 1500, 2400)) {
                val settings = EngineSettings.forElo(elo)
                val result = engine.search(SearchRequest(null, listOf("e2e4"), settings.limits(), settings.options()))
                assertNotNull(result.bestMove, "Elo $elo")
                if (!settings.limitStrength) assertEquals(settings.multiPv, result.lines.size, "Elo $elo")
            }
        }
    }

    @Test
    fun missingNetworkIsExplained() = runBlocking<Unit> {
        val lonely = Files.createTempDirectory("sf-sans-reseau").toFile()
        val copy = File(lonely, "stockfish")
        binary.copyTo(copy)
        copy.setExecutable(true)
        val error = assertFailsWith<EngineException> { UciEngine.start(listOf(copy.path), workingDir = lonely) }
        assertTrue("réseau" in error.message!!, error.message)
        lonely.deleteRecursively()
    }

    /** Une vraie partie : un joueur qui joue au hasard contre l'adversaire adaptatif. */
    @Test
    fun aCoachedGameAgainstStockfish() = runBlocking<Unit> {
        val single = Dispatchers.Default.limitedParallelism(1)
        val scope = CoroutineScope(SupervisorJob() + single)
        val random = Random(7)
        val session = GameSession(
            factory,
            GameConfig(Side.WHITE, opponentElo = 1000),
            scope,
            random = Random(3),
            timing = SessionTiming(preDepth = 10, preTimeMs = 400, minDepth = 8, afterDepth = 10, afterTimeMs = 300, verifyDepth = 12, verifyTimeMs = 600, minReplyMs = 0),
        )
        try {
            withContext(single) { session.start() }
            var playerMoves = 0
            while (playerMoves < 12) {
                val state = withTimeout(60_000) {
                    session.state.first { it.phase in setOf(Phase.PLAYER_TURN, Phase.FEEDBACK, Phase.OVER, Phase.ENGINE_ERROR) }
                }
                when (state.phase) {
                    Phase.ENGINE_ERROR -> error("panne du moteur : ${state.error}")
                    Phase.OVER -> break
                    Phase.FEEDBACK -> {
                        val feedback = assertNotNull(state.feedback)
                        assertTrue(feedback.quality.isError)
                        assertTrue(feedback.explanation.isNotEmpty())
                        withContext(single) { session.continueGame() }
                        withTimeout(60_000) { session.state.first { it.phase != Phase.FEEDBACK } }
                    }
                    else -> {
                        val legal = state.position.legalMoves
                        val move = legal[random.nextInt(legal.size)]
                        withContext(single) { session.play(move) }
                        playerMoves++
                        withTimeout(60_000) { session.state.first { it.phase != Phase.PLAYER_TURN || it.moves.size > state.moves.size } }
                    }
                }
            }
            val state = session.state.value
            assertTrue(state.judged.isNotEmpty())
            assertTrue(state.judged.values.any { it.quality >= MoveQuality.INACCURACY }, "jouer au hasard fait des erreurs")
            assertTrue(state.evaluation != null)
        } finally {
            withContext(single) { session.close() }
            scope.cancel()
        }
    }
}
