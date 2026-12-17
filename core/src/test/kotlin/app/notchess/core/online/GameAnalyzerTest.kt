package app.notchess.core.online

import app.notchess.core.Game
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.coach.MoveQuality
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.MaterialChessEngine
import app.notchess.core.engine.SearchRequest
import app.notchess.core.engine.SearchResult
import app.notchess.core.engine.StopSignal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameAnalyzerTest {
    private fun game(key: String, moves: String, side: Side) =
        AnalysableGame(key, null, Game.fromMoves(moves).moves.map { it.move }, side)

    /** White hangs the queen: 3.Qxe5+?? Nxe5. */
    private val hangingQueen = "e4 e5 Qh5 Nc6 Qxe5+ Nxe5"

    @Test
    fun theHungQueenBecomesAReview() = runBlocking {
        val engines = mutableListOf<MaterialChessEngine>()
        val analyzer = GameAnalyzer(EngineFactory { MaterialChessEngine().also(engines::add) })
        val progress = mutableListOf<AnalysisProgress>()
        val done = mutableListOf<String>()
        val results = analyzer.analyse(
            listOf(game("chesscom:1", hangingQueen, Side.WHITE)),
            onProgress = { progress += it },
            onGame = { done += it.game.key },
        )
        val analysis = results.single()
        assertEquals(listOf("chesscom:1"), done)
        assertEquals(3, analysis.judgements.size)
        val review = analysis.reviews.single()
        assertEquals(MoveQuality.BLUNDER, review.quality)
        assertEquals(Move.fromUci("h5e5"), review.played)
        assertEquals(Game.fromMoves("e4 e5 Qh5 Nc6").position.toFen(), review.fen)
        assertTrue(review.best != review.played)
        assertEquals(1, analysis.count(MoveQuality.BLUNDER))
        assertTrue(analysis.accuracy!! < 80.0)
        // One engine for the batch, closed at the end; the progress ends at 100 %.
        assertEquals(1, engines.size)
        assertTrue(engines.single().closed)
        assertEquals(1f, progress.last().fraction)
        assertTrue(progress.zipWithNext().all { (a, b) -> b.fraction >= a.fraction })
    }

    @Test
    fun theOpponentsMistakesAreNotReported() = runBlocking {
        val results = GameAnalyzer(EngineFactory { MaterialChessEngine() })
            .analyse(listOf(game("lichess:2", hangingQueen, Side.BLACK)))
        assertEquals(3, results.single().judgements.size)
        assertTrue(results.single().reviews.isEmpty())
    }

    @Test
    fun aMateEndsTheGameWithoutAnalysingAfterIt() = runBlocking {
        val results = GameAnalyzer(EngineFactory { MaterialChessEngine() })
            .analyse(listOf(game("lichess:3", "e4 e5 Qh5 Nc6 Bc4 Nf6 Qxf7#", Side.WHITE)))
        val last = results.single().judgements.last()
        assertEquals(MoveQuality.BEST, last.quality)
        assertTrue(results.single().reviews.isEmpty())
    }

    @Test
    fun severalGamesShareOneEngine() = runBlocking {
        var starts = 0
        val analyzer = GameAnalyzer(EngineFactory { starts++; MaterialChessEngine() })
        val results = analyzer.analyse(
            listOf(game("a", hangingQueen, Side.WHITE), game("b", "d4 d5", Side.WHITE), game("c", hangingQueen, Side.BLACK)),
        )
        assertEquals(listOf(1, 0, 0), results.map { it.reviews.size })
        assertEquals(1, starts)
        assertTrue(analyzer.analyse(emptyList()).isEmpty())
        assertEquals(1, starts)
    }

    @Test
    fun cancellingStopsTheEngineAndKeepsFinishedGames() = runBlocking {
        val blocked = CompletableDeferred<Unit>()
        val stuck = object : ChessEngine {
            var closed = false
            override val name = "stuck"
            override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult {
                if (request.moves.size >= 2) {
                    blocked.complete(Unit)
                    awaitCancellation()
                }
                return MaterialChessEngine().search(request, stop)
            }
            override suspend fun newGame() {}
            override fun close() {
                closed = true
            }
        }
        val finished = mutableListOf<String>()
        val job = launch {
            GameAnalyzer(EngineFactory { stuck }).analyse(
                listOf(game("short", "e4", Side.WHITE), game("long", hangingQueen, Side.WHITE)),
                onGame = { finished += it.game.key },
            )
        }
        blocked.await()
        job.cancelAndJoin()
        assertEquals(listOf("short"), finished)
        assertTrue(stuck.closed)
    }
}
