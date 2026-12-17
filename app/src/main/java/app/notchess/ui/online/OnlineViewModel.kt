package app.notchess.ui.online

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.engine.EngineException
import app.notchess.core.online.BoardEvent
import app.notchess.core.online.LichessEvent
import app.notchess.core.online.OnlineGame
import app.notchess.core.online.TimeControl
import app.notchess.data.AccountsRepository
import app.notchess.data.ImportService
import app.notchess.data.ImportSummary
import app.notchess.data.LichessClient
import app.notchess.data.NetError
import app.notchess.data.NetException
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Online play on Lichess with the Board API: seeks an opponent, follows the game from its
 * stream, sends the player's moves, and lets them analyse the game once it is over.
 * No engine and no coach while the game goes on: fair play.
 */
class OnlineViewModel(
    private val lichess: LichessClient,
    private val accounts: AccountsRepository,
    private val imports: ImportService,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    enum class Stage { LOBBY, SEEKING, CONNECTING, PLAYING }

    var stage by mutableStateOf(Stage.LOBBY)
        private set

    var game by mutableStateOf<OnlineGame?>(null)
        private set

    /** The player's move, shown at once, until Lichess confirms it. */
    var pendingMove by mutableStateOf<Move?>(null)
        private set

    /** What went wrong last (no connection, refused move…), until the next action. */
    var message by mutableStateOf<LocalizedText?>(null)
        private set

    var timeControl by mutableStateOf(accounts.timeControl)
        private set

    var rated by mutableStateOf(accounts.rated)
        private set

    var confirmingResign by mutableStateOf(false)
        private set

    var opponentGone by mutableStateOf(false)
        private set

    var orientation by mutableStateOf(Side.WHITE)
        private set

    /** The phone's clock, refreshed while a clock runs: the clocks count down from it. */
    var nowMs by mutableStateOf(clock())
        private set

    var analysing by mutableStateOf(false)
        private set

    var analysisProgress by mutableStateOf(0f)
        private set

    /** The game's analysis, once done. */
    var analysis by mutableStateOf<ImportSummary?>(null)
        private set

    /** The position shown: the game's, with the player's move not yet confirmed. */
    val position: Position?
        get() {
            val g = game ?: return null
            val move = pendingMove ?: return g.position
            return if (g.position.isLegal(move)) g.position.play(move) else g.position
        }

    val lastMove: Move? get() = pendingMove ?: game?.lastMove

    val canMove: Boolean get() = stage == Stage.PLAYING && game?.isMyTurn == true && pendingMove == null

    private var shown = false
    private var eventsJob: Job? = null
    private var seekJob: Job? = null
    private var gameJob: Job? = null
    private var tickJob: Job? = null
    private var analysisJob: Job? = null
    private var myColor: Side? = null
    private var heardMoves = 0
    private var pendingPly = -1

    // --- Screen ---

    /** The screen is shown and the account linked: listen to Lichess for games starting. */
    fun onShown() {
        shown = true
        if (accounts.isLichessLinked) openEvents()
    }

    /** The screen is left: no more seeking; a game in progress keeps its stream. */
    fun onHidden() {
        shown = false
        cancelSeek()
        eventsJob?.cancel()
        eventsJob = null
    }

    // --- Lobby ---

    fun selectTimeControl(value: TimeControl) {
        if (stage != Stage.LOBBY) return
        timeControl = value
    }

    fun selectRated(value: Boolean) {
        if (stage != Stage.LOBBY) return
        rated = value
    }

    /** Looks for an opponent: the game starts when Lichess finds one. */
    fun seek() {
        if (stage != Stage.LOBBY || !accounts.isLichessLinked) return
        message = null
        accounts.timeControl = timeControl
        accounts.rated = rated
        stage = Stage.SEEKING
        openEvents()
        seekJob = viewModelScope.launch {
            try {
                lichess.seek(timeControl, rated)
                // Lichess ended the seek: a game was found (it starts on the event stream), or nobody came.
                delay(SEEK_GRACE_MS)
                if (stage == Stage.SEEKING) {
                    stage = Stage.LOBBY
                    message = NO_OPPONENT
                }
            } catch (e: NetException) {
                if (stage == Stage.SEEKING) {
                    stage = Stage.LOBBY
                    message = e.error.text
                }
            }
        }
    }

    fun cancelSeek() {
        seekJob?.cancel()
        seekJob = null
        if (stage == Stage.SEEKING) stage = Stage.LOBBY
    }

    // --- Game ---

    fun play(move: Move) {
        val g = game ?: return
        if (!canMove || !g.position.isLegal(move)) return
        confirmingResign = false
        message = null
        pendingMove = move
        pendingPly = g.state.moves.size
        sounds.play(Sound.forMove(g.position, move))
        heardMoves = g.moves.size + 1
        viewModelScope.launch {
            try {
                lichess.move(g.id, move.uci)
            } catch (e: NetException) {
                // Refused or lost: the move goes back.
                if (pendingMove == move && game?.state?.moves?.size == pendingPly) {
                    pendingMove = null
                    heardMoves = game?.moves?.size ?: 0
                    message = e.error.text
                }
            }
        }
    }

    fun flip() {
        orientation = orientation.opposite
    }

    fun askResign() {
        if (game?.isOver == false) confirmingResign = true
    }

    fun cancelResign() {
        confirmingResign = false
    }

    fun resign() {
        confirmingResign = false
        act { lichess.resign(it) }
    }

    fun abort() = act { lichess.abort(it) }

    /** Offers a draw, or accepts the opponent's offer. */
    fun offerDraw() = act { lichess.draw(it, accept = true) }

    fun declineDraw() = act { lichess.draw(it, accept = false) }

    /** After the game: the coach analyses it, and the mistakes go to the reviews. */
    fun analyse() {
        val g = game ?: return
        if (!g.isOver || analysing || analysis != null) return
        analysing = true
        analysisProgress = 0f
        message = null
        analysisJob = viewModelScope.launch {
            try {
                analysis = imports.analyse(listOf(g.toAnalysable()), onProgress = { analysisProgress = it.fraction })
            } catch (e: EngineException) {
                message = e.text
            } finally {
                analysing = false
            }
        }
    }

    /** Back to the lobby for another game. */
    fun newGame() {
        gameJob?.cancel()
        analysisJob?.cancel()
        tickJob?.cancel()
        game = null
        pendingMove = null
        analysis = null
        analysing = false
        message = null
        opponentGone = false
        confirmingResign = false
        stage = Stage.LOBBY
        if (shown && accounts.isLichessLinked) openEvents()
    }

    private fun act(block: suspend (String) -> Unit) {
        val g = game ?: return
        if (g.isOver) return
        message = null
        viewModelScope.launch {
            try {
                block(g.id)
            } catch (e: NetException) {
                message = e.error.text
            }
        }
    }

    // --- Streams ---

    private fun openEvents() {
        if (eventsJob?.isActive == true) return
        eventsJob = viewModelScope.launch {
            var failures = 0
            while (shown && accounts.isLichessLinked) {
                try {
                    lichess.events().collect { event ->
                        failures = 0
                        onEvent(event)
                    }
                } catch (e: NetException) {
                    if (e.error == NetError.EXPIRED) {
                        expired()
                        return@launch
                    }
                    failures++
                    if (stage == Stage.SEEKING || stage == Stage.LOBBY) {
                        cancelSeek()
                        message = e.error.text
                    }
                }
                // The stream ended or failed: open it again, a little later each time.
                delay(retryDelay(failures))
            }
        }
    }

    private fun onEvent(event: LichessEvent) {
        if (event !is LichessEvent.GameStart || !event.boardCompatible) return
        val current = game
        val busy = current != null && !current.isOver
        if (current?.id == event.gameId || busy || stage == Stage.CONNECTING) return
        join(event.gameId, event.color)
    }

    private fun join(gameId: String, color: Side?) {
        seekJob?.cancel()
        seekJob = null
        gameJob?.cancel()
        analysisJob?.cancel()
        myColor = color
        game = null
        pendingMove = null
        analysis = null
        analysing = false
        opponentGone = false
        confirmingResign = false
        message = null
        stage = Stage.CONNECTING
        gameJob = viewModelScope.launch {
            var failures = 0
            while (true) {
                try {
                    lichess.game(gameId).collect { event ->
                        failures = 0
                        onBoardEvent(event)
                    }
                } catch (e: NetException) {
                    if (e.error == NetError.EXPIRED) {
                        expired()
                        return@launch
                    }
                    failures++
                    message = e.error.text
                }
                if (game?.isOver == true) break
                delay(retryDelay(failures))
            }
        }
        startTicking()
    }

    private fun onBoardEvent(event: BoardEvent) {
        when (event) {
            is BoardEvent.Full -> {
                val side = myColor ?: event.game.sideOf(accounts.lichessUsername) ?: Side.WHITE
                val first = game?.id != event.game.id
                val next = OnlineGame(event.game, side, stateAtMs = clock())
                if (first) {
                    orientation = side
                    heardMoves = next.moves.size
                }
                message = null
                show(next)
                stage = Stage.PLAYING
            }
            is BoardEvent.State -> game?.let { show(it.update(event.state, clock())) }
            is BoardEvent.OpponentGone -> opponentGone = event.gone
            else -> Unit
        }
    }

    private fun show(next: OnlineGame) {
        val before = game
        game = next
        nowMs = clock()
        val moves = next.moves
        if (moves.size > heardMoves) {
            val last = moves.last()
            sounds.play(Sound.forMove(last.before, last.move))
        }
        heardMoves = moves.size
        if (pendingMove != null && (next.state.moves.size != pendingPly || next.isOver)) pendingMove = null
        if (next.state.moves.size > (before?.state?.moves?.size ?: 0)) opponentGone = false
        if (next.isOver && before?.isOver == false) {
            confirmingResign = false
            pendingMove = null
            if (next.myScore == 1.0) sounds.play(Sound.SUCCESS)
        }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            // Until the game ends: no timer left running in the lobby.
            while (game?.isOver != true) {
                if (game?.runningClock != null) nowMs = clock()
                delay(TICK_MS)
            }
            nowMs = clock()
        }
    }

    /** The token no longer works: the account must be linked again. */
    private fun expired() {
        cancelSeek()
        message = NetError.EXPIRED.text
        if (game?.isOver != false) stage = Stage.LOBBY
    }

    private fun retryDelay(failures: Int): Long = (1_000L shl failures.coerceIn(0, 4)).coerceAtMost(15_000L)

    override fun onCleared() {
        eventsJob?.cancel()
        seekJob?.cancel()
        gameJob?.cancel()
        tickJob?.cancel()
        analysisJob?.cancel()
    }

    companion object {
        private const val SEEK_GRACE_MS = 5_000L
        private const val TICK_MS = 100L
        val NO_OPPONENT = LocalizedText("No opponent found. Try again.", "Aucun adversaire trouvé. Réessaie.")
    }
}
