package app.chesscoach.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.chesscoach.core.Move
import app.chesscoach.core.Side
import app.chesscoach.core.coach.AdaptiveOpponent
import app.chesscoach.core.engine.EngineFactory
import app.chesscoach.core.play.GameConfig
import app.chesscoach.core.play.GameSession
import app.chesscoach.core.play.GameSummary
import app.chesscoach.core.play.Phase
import app.chesscoach.core.play.ReviewItem
import app.chesscoach.core.play.SessionListener
import app.chesscoach.core.play.SessionSnapshot
import app.chesscoach.core.play.SessionState
import app.chesscoach.data.EloChange
import app.chesscoach.data.ProfileRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Une partie contre Stockfish : relie la [GameSession] du coach à l'écran et au profil
 * (sauvegarde de la partie, révisions, Elo). Reprend la partie en cours s'il y en a une.
 */
class GameViewModel(
    private val engines: EngineFactory,
    private val profiles: ProfileRepository,
) : ViewModel() {
    private var session: GameSession? = null
    private var collector: Job? = null

    var state by mutableStateOf<SessionState?>(null)
        private set

    /** Elo du joueur au début de la partie. */
    var playerElo by mutableStateOf(profiles.profile.elo)
        private set

    var eloChange by mutableStateOf<EloChange?>(null)
        private set

    var orientation by mutableStateOf(Side.WHITE)
        private set

    /** Erreurs de cette partie envoyées en révision, y compris les coups rejoués. */
    var reviewsThisGame by mutableStateOf(0)
        private set
    private val reviewed = HashSet<String>()

    /** « Abandonner ? » attend une confirmation. */
    var confirmingResign by mutableStateOf(false)
        private set

    private val listener = object : SessionListener {
        override fun onReview(item: ReviewItem) {
            if (reviewed.add("${item.fen}|${item.played.uci}")) reviewsThisGame++
            profiles.addReview(item)
        }

        override fun onProgress(snapshot: SessionSnapshot) = profiles.saveGame(snapshot)

        override fun onFinished(summary: GameSummary) {
            eloChange = profiles.recordGame(summary)
            profiles.saveGame(null)
        }
    }

    init {
        open()
    }

    /** À l'ouverture de l'écran : une nouvelle partie si la précédente est finie. */
    fun ensureGame() {
        if (state?.phase == Phase.OVER) newGame()
    }

    fun newGame() {
        session?.close()
        open()
    }

    fun play(move: Move) = session?.play(move)

    fun continueGame() = session?.continueGame()

    fun retry() = session?.retry()

    fun undo() {
        confirmingResign = false
        session?.undo()
    }

    fun hint() {
        confirmingResign = false
        session?.hint()
    }

    fun flip() {
        orientation = orientation.opposite
    }

    fun askResign() {
        confirmingResign = true
    }

    fun cancelResign() {
        confirmingResign = false
    }

    fun resign() {
        confirmingResign = false
        session?.resign()
    }

    fun setCoachEnabled(enabled: Boolean) {
        profiles.coachEnabled = enabled
        session?.setCoachEnabled(enabled)
    }

    fun retryEngine() = session?.retryEngine()

    private fun open() {
        val saved = profiles.savedGame
        val config = saved?.config ?: GameConfig(
            playerSide = profiles.nextSide(),
            opponentElo = AdaptiveOpponent.targetElo(profiles.profile.elo),
            coachEnabled = profiles.coachEnabled,
        )
        playerElo = profiles.profile.elo
        eloChange = null
        reviewsThisGame = 0
        reviewed.clear()
        confirmingResign = false
        orientation = config.playerSide
        val s = GameSession(engines, config, viewModelScope, listener, restore = saved)
        if (saved == null) profiles.saveGame(s.snapshot())
        session = s
        state = s.state.value
        collector?.cancel()
        collector = viewModelScope.launch { s.state.collect { state = it } }
        s.start()
    }

    override fun onCleared() {
        session?.close()
    }
}
