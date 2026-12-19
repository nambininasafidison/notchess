package app.notchess.core.review

import app.notchess.core.Position
import app.notchess.core.coach.Score
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.MaterialChessEngine
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PositionExplorerTest {
    @Test
    fun evaluatesFromWhitesPointOfViewWithOneEngine() = runBlocking {
        var started = 0
        PositionExplorer(EngineFactory { started++; MaterialChessEngine() }).use { explorer ->
            // Black to move can take a free queen: good for Black, so bad for White.
            val queenHangs = Position.fromFen("4k3/8/8/3q4/8/8/3Q4/7K b - - 0 1")
            val black = explorer.evaluate(queenHangs)
            assertEquals("d5d2", black.best?.uci)
            assertTrue(black.whiteWin < 50.0, "White's chances: ${black.whiteWin}")
            // White to move takes the queen instead.
            val white = explorer.evaluate(Position.fromFen("4k3/8/8/3q4/8/8/3Q4/7K w - - 0 1"))
            assertEquals("d2d5", white.best?.uci)
            assertTrue(white.whiteWin > 50.0)
            assertEquals(1, started, "one engine for the whole report")
        }
    }

    @Test
    fun knowsFinishedPositionsWithoutTheEngine() = runBlocking {
        PositionExplorer(EngineFactory { error("no engine needed") }).use { explorer ->
            // Fool's mate: White is mated.
            val mated = explorer.evaluate(Position.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3"))
            assertTrue(mated.over)
            assertEquals(Score.Mate(-1), mated.score)
            assertEquals(0.0, mated.whiteWin)
            assertEquals(null, mated.best)
            // Stalemate and bare kings: a draw.
            val stalemate = explorer.evaluate(Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"))
            assertTrue(stalemate.over)
            assertEquals(50.0, stalemate.whiteWin)
            val bare = explorer.evaluate(Position.fromFen("8/8/4k3/8/8/4K3/8/8 w - - 0 1"))
            assertTrue(bare.over)
        }
    }

    @Test
    fun suggestsSeveralLinesBestFirst() = runBlocking {
        PositionExplorer(EngineFactory { MaterialChessEngine() }).use { explorer ->
            val position = Position.fromFen("4k3/8/8/3q4/8/8/3Q4/7K w - - 0 1")
            val three = explorer.evaluate(position, lines = 3)
            assertEquals(3, three.lines.size)
            assertEquals("d2d5", three.lines.first().move?.uci)
            assertEquals(three.best, three.lines.first().move)
            assertEquals(3, three.lines.map { it.move }.toSet().size, "three different moves")
            // One line by default.
            assertEquals(1, explorer.evaluate(position).lines.size)
        }
    }
}
