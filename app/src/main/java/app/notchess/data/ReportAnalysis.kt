package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.online.AnalysisSettings
import app.notchess.core.online.GameAnalyzer
import app.notchess.core.review.GameKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/**
 * Analyses the games of the history for their reports: the whole game in one pass with the
 * engine ([GameAnalyzer]), when its report is asked for (a game against Stockfish as soon as
 * it is over), unless its analysis is still in the history's cache. The result goes into
 * the history; the first analysis of a game also gives its mistakes to the reviews and its
 * accuracy to the profile (never twice, never for the free board, where nobody is the player).
 * The analysis goes on when the screen is left. Screens observe [progress] and [failed]
 * (Compose state).
 */
class ReportAnalysis(
    private val engines: EngineFactory,
    private val history: GameHistoryRepository,
    private val profiles: ProfileRepository,
    private val scope: CoroutineScope = MainScope(),
    private val settings: AnalysisSettings = AnalysisSettings.REPORT,
) {
    /** The analyses running, by game id: how far they are, from 0 to 1. */
    var progress by mutableStateOf<Map<Long, Float>>(emptyMap())
        private set

    /** Games whose analysis stopped on an engine failure: their report offers to try again. */
    var failed by mutableStateOf<Set<Long>>(emptySet())
        private set

    private val jobs = HashMap<Long, Job>()

    /** Starts the analysis of game [id], unless it is done, running or no longer kept. */
    fun analyse(id: Long) {
        val record = history.get(id) ?: return
        if (record.analysed || jobs[id]?.isActive == true) return
        failed = failed - id
        progress = progress + (id to 0f)
        jobs[id] = scope.launch {
            try {
                val analysis = GameAnalyzer(engines, settings)
                    .analyse(listOf(record.toAnalysable()), onProgress = { progress = progress + (id to it.fraction) })
                    .single()
                // The game counts once: its reviews and its accuracy go with the first analysis.
                val current = history.get(id)
                if (current != null && !current.analysed) {
                    history.update(current.withAnalysis(analysis, now = profiles.now()).copy(counted = true))
                    if (!current.counted && current.kind != GameKind.FREE_BOARD) {
                        analysis.reviews.forEach(profiles::addReview)
                        analysis.accuracy?.let(profiles::recordAccuracy)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: EngineException) {
                failed = failed + id
            } finally {
                progress = progress - id
                jobs.remove(id)
            }
        }
    }
}
