package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.online.AnalysisSettings
import app.notchess.core.online.GameAnalyzer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/**
 * Analyses the games played in the app for their reports, once each and only once they
 * are over: the whole game in one pass with the engine ([GameAnalyzer]). The result
 * goes into the history, the mistakes to the reviews and the accuracy to the profile.
 * The analysis goes on when the game screen is left. Screens observe [progress] and
 * [failed] (Compose state).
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
                    history.update(current.withAnalysis(analysis))
                    analysis.reviews.forEach(profiles::addReview)
                    analysis.accuracy?.let(profiles::recordAccuracy)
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
