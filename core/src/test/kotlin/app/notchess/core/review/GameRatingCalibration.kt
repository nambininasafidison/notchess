package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.UciEngine
import app.notchess.core.online.AnalysableGame
import app.notchess.core.online.AnalysisSettings
import app.notchess.core.online.GameAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import java.io.File
import java.util.Locale
import kotlin.test.Test

/**
 * Not a test: the analysis step of tools/calibrate_game_rating.py. Analyses the games it
 * played exactly as a report does (the same Stockfish, AnalysisSettings.REPORT) and writes
 * each side's accuracy and number of judged moves. Runs only when given the games:
 *
 *   gradle :core:test --tests '*GameRatingCalibration*' -DgameRating.games=rating-games.tsv \
 *     -DgameRating.out=rating-analysed.tsv [-DgameRating.workers=4]
 *
 * Games already in the output are skipped, so an interrupted run goes on where it stopped.
 */
class GameRatingCalibration {
    @Test
    fun analyseTheCalibrationGames() {
        val input = System.getProperty("gameRating.games")?.let(::File)
        assumeTrue("calibration only (tools/calibrate_game_rating.py)", input != null && input.exists())
        val output = File(System.getProperty("gameRating.out") ?: "${input!!.path}.analysed")
        val workers = System.getProperty("gameRating.workers")?.toIntOrNull() ?: 4
        val dir = File(System.getProperty("stockfish.dir") ?: "build/stockfish-host")
        val binary = File(dir, "stockfish")
        // The phone's hash; one thread each, the games side by side (the search is bound by depth).
        val engines = EngineFactory {
            UciEngine.start(listOf(binary.path), workingDir = dir, options = mapOf("Threads" to "1", "Hash" to "64"))
        }
        val done = if (output.exists()) output.readLines().map { it.substringBefore('\t') }.toSet() else emptySet()
        val games = input!!.readLines().filter { it.isNotBlank() }.map { it.split('\t') }
            .filter { it[0] !in done }
            .map { AnalysableGame(key = it[0], startFen = null, moves = it[4].split(' ').filter(String::isNotBlank).map(Move::fromUci), playerSide = Side.WHITE) }
        println("${games.size} games to analyse")
        val lock = Any()
        var analysed = 0
        runBlocking(Dispatchers.IO) {
            games.chunked(((games.size + workers - 1) / workers).coerceAtLeast(1)).map { shard ->
                async {
                    GameAnalyzer(engines, AnalysisSettings.REPORT).analyse(shard, onGame = { analysis ->
                        fun side(side: Side): Pair<String, Int> {
                            val judged = analysis.judgementsOf(side)
                            val accuracy = analysis.accuracyOf(side)?.let { String.format(Locale.ROOT, "%.2f", it) } ?: "-"
                            return accuracy to judged.size
                        }
                        val (whiteAccuracy, whiteMoves) = side(Side.WHITE)
                        val (blackAccuracy, blackMoves) = side(Side.BLACK)
                        synchronized(lock) {
                            output.appendText("${analysis.game.key}\t$whiteAccuracy\t$blackAccuracy\t$whiteMoves\t$blackMoves\n")
                            analysed++
                            if (analysed % 10 == 0) println("$analysed/${games.size}")
                        }
                    })
                }
            }.awaitAll()
        }
    }
}
