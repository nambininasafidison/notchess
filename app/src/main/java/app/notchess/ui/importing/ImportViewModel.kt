package app.notchess.ui.importing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.LocalizedText
import app.notchess.core.audio.Sound
import app.notchess.core.engine.EngineException
import app.notchess.core.online.AnalysisProgress
import app.notchess.core.online.GameSource
import app.notchess.data.AccountsRepository
import app.notchess.data.ImportException
import app.notchess.data.ImportService
import app.notchess.data.ImportSummary
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Import of the player's recent games: fetches them, analyses them on the phone with a
 * progress and a stop, and sends the mistakes to the reviews.
 */
class ImportViewModel(
    private val imports: ImportService,
    private val accounts: AccountsRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
) : ViewModel() {
    enum class Stage { IDLE, FETCHING, ANALYSING, DONE, ERROR }

    var source by mutableStateOf(
        if (accounts.chessComUsername.isNotBlank() && accounts.lichessImportName.isBlank()) GameSource.CHESS_COM else GameSource.LICHESS,
    )
        private set

    var username by mutableStateOf(nameFor(source))
        private set

    var stage by mutableStateOf(Stage.IDLE)
        private set

    var progress by mutableStateOf<AnalysisProgress?>(null)
        private set

    /** Games analysed so far and the mistakes they gave. */
    var summary by mutableStateOf(ImportSummary())
        private set

    /** Recent games found, already imported ones included. */
    var found by mutableStateOf(0)
        private set

    /** The player stopped the analysis: the games already done are kept. */
    var stopped by mutableStateOf(false)
        private set

    var error by mutableStateOf<LocalizedText?>(null)
        private set

    val busy: Boolean get() = stage == Stage.FETCHING || stage == Stage.ANALYSING

    private var job: Job? = null

    /** The screen opens again: a finished import makes way for a new one. */
    fun onShown() {
        if (stage == Stage.DONE || stage == Stage.ERROR) stage = Stage.IDLE
        if (!busy && username.isBlank()) username = nameFor(source)
    }

    fun selectSource(value: GameSource) {
        if (busy) return
        source = value
        username = nameFor(value)
        error = null
        if (stage != Stage.IDLE) stage = Stage.IDLE
    }

    fun editUsername(value: String) {
        if (busy) return
        username = value
        error = null
        if (stage == Stage.ERROR) stage = Stage.IDLE
    }

    fun start() {
        if (busy) return
        error = null
        stopped = false
        summary = ImportSummary()
        progress = null
        found = 0
        stage = Stage.FETCHING
        job = viewModelScope.launch {
            try {
                val fetched = imports.fetchNewGames(source, username)
                found = fetched.found
                if (fetched.games.isEmpty()) {
                    stage = Stage.DONE
                    return@launch
                }
                progress = AnalysisProgress(0, fetched.games.size, 0, 1)
                stage = Stage.ANALYSING
                imports.analyse(fetched.games, onProgress = { progress = it }, onGame = { summary += it })
                stage = Stage.DONE
                sounds.play(Sound.SUCCESS)
            } catch (e: ImportException) {
                error = e.text
                stage = Stage.ERROR
            } catch (e: EngineException) {
                error = e.text
                stage = if (summary.games > 0) Stage.DONE else Stage.ERROR
            }
        }
    }

    /** Stops the analysis; the games already analysed keep their reviews. */
    fun stop() {
        if (!busy) return
        job?.cancel()
        job = null
        if (stage == Stage.FETCHING) {
            stage = Stage.IDLE
        } else {
            stopped = true
            stage = Stage.DONE
        }
    }

    private fun nameFor(source: GameSource): String = when (source) {
        GameSource.CHESS_COM -> accounts.chessComUsername
        GameSource.LICHESS -> accounts.lichessImportName
    }

    override fun onCleared() {
        job?.cancel()
    }
}
