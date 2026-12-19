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
import app.notchess.core.online.BoardEvent
import app.notchess.core.online.DrawOffers
import app.notchess.core.online.GameImport
import app.notchess.core.online.LichessEvent
import app.notchess.core.online.LichessPlay
import app.notchess.core.online.OnlineGame
import app.notchess.core.online.OnlineOpponent
import app.notchess.core.online.PlayWay
import app.notchess.core.online.TimeControl
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.data.AccountsRepository
import app.notchess.data.GameHistoryRepository
import app.notchess.data.LichessClient
import app.notchess.data.NetError
import app.notchess.data.NetException
import app.notchess.data.SoundPlayer
import app.notchess.data.UrlOpener
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Online play on Lichess with the Board API: seeks an opponent, challenges a friend or the
 * Lichess AI, follows the game from its stream and sends the player's moves. What Lichess
 * keeps to itself (bullet, blitz against anyone) opens on Lichess, and the games played
 * there come back to the history. Once over, a game goes to the history, where its report
 * analyses it. No engine and no coach while the game goes on: fair play.
 */
class OnlineViewModel(
    private val lichess: LichessClient,
    private val accounts: AccountsRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Where finished games are kept for their reports; null to keep none. */
    private val history: GameHistoryRepository? = null,
    /** Opens Lichess itself, for the games its rules keep there. */
    private val browser: UrlOpener = UrlOpener.NONE,
) : ViewModel() {
    enum class Stage { LOBBY, SEEKING, CHALLENGING, CONNECTING, PLAYING }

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

    var opponent by mutableStateOf(accounts.opponent)
        private set

    /** The friend's Lichess username, as typed. */
    var friend by mutableStateOf(accounts.friend)
        private set

    var aiLevel by mutableStateOf(accounts.aiLevel)
        private set

    /** How the game chosen in the lobby is played, by Lichess's rules. */
    val way: PlayWay get() = LichessPlay.way(timeControl, opponent)

    /** Games played on Lichess itself just brought back to the history (shown once). */
    var broughtBack by mutableStateOf(0)
        private set

    var confirmingResign by mutableStateOf(false)
        private set

    var opponentGone by mutableStateOf(false)
        private set

    /** When the win (or a draw) can be claimed from the opponent who left; null while they are here. */
    var claimAtMs by mutableStateOf<Long?>(null)
        private set

    /** The player chose to wait for the opponent who left: the claim stays in the options. */
    var claimPostponed by mutableStateOf(false)
        private set

    /** The draw offers as they really stand ([DrawOffers]). */
    var drawOffers by mutableStateOf(DrawOffers())
        private set

    /** The opponent's takeback request was just answered (until Lichess sends the new state). */
    private var takebackAnswered by mutableStateOf(false)

    var orientation by mutableStateOf(Side.WHITE)
        private set

    /** The phone's clock, refreshed while a clock runs: the clocks count down from it. */
    var nowMs by mutableStateOf(clock())
        private set

    /** The finished game in the history, for its report. */
    var reportId by mutableStateOf<Long?>(null)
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

    val opponentOffersDraw: Boolean get() = game?.isOver == false && drawOffers.byOpponent

    val opponentAsksTakeback: Boolean get() = game?.takebackAskedByOpponent == true && !takebackAnswered

    /** Lichess would take a draw offer now (it ignores the others without a word). */
    val canOfferDraw: Boolean get() = game?.let { drawOffers.canOffer(it) } == true

    /** The opponent left long enough ago: the win, or a draw, can be claimed. */
    val canClaim: Boolean get() = game?.isOver == false && opponentGone && claimAtMs?.let { nowMs >= it } == true

    private var shown = false
    private var eventsJob: Job? = null
    private var seekJob: Job? = null
    private var challengeId: String? = null
    private var bringBackJob: Job? = null
    private var gameJob: Job? = null
    private var tickJob: Job? = null
    private var myColor: Side? = null
    private var heardMoves = 0
    private var pendingPly = -1

    // --- Screen ---

    /** The screen is shown and the account linked: listen to Lichess for games starting. */
    fun onShown() {
        shown = true
        if (accounts.isLichessLinked) openEvents()
        bringBack()
    }

    /** The app is back in front (from Lichess, maybe): the games played there come back. */
    fun onResumed() {
        if (shown) bringBack()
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

    fun selectOpponent(value: OnlineOpponent) {
        if (stage != Stage.LOBBY) return
        opponent = value
        message = null
    }

    fun editFriend(value: String) {
        if (stage != Stage.LOBBY) return
        friend = value.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(30)
        message = null
    }

    fun selectAiLevel(value: Int) {
        if (stage != Stage.LOBBY) return
        aiLevel = value.coerceIn(LichessPlay.AI_LEVELS)
    }

    /** Starts the game chosen in the lobby, the way Lichess allows it. */
    fun start() {
        when (way) {
            PlayWay.SEEK -> seek()
            PlayWay.CHALLENGE -> challenge()
            PlayWay.AI -> playAi()
            PlayWay.ON_LICHESS -> openOnLichess()
        }
    }

    fun clearBroughtBack() {
        broughtBack = 0
    }

    /** Looks for an opponent: the game starts when Lichess finds one. */
    fun seek() {
        if (stage != Stage.LOBBY || !accounts.isLichessLinked || LichessPlay.way(timeControl, OnlineOpponent.ANYONE) != PlayWay.SEEK) return
        message = null
        remember()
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
        challengeId?.let { id -> viewModelScope.launch { lichess.cancelChallenge(id) } }
        challengeId = null
        if (stage == Stage.SEEKING || stage == Stage.CHALLENGING) stage = Stage.LOBBY
    }

    /** Challenges the friend: the game starts if they accept. */
    private fun challenge() {
        if (stage != Stage.LOBBY || !accounts.isLichessLinked) return
        val name = friend.trim()
        message = when {
            !GameImport.isValidUsername(name) -> FRIEND_NAME
            name.equals(accounts.lichessUsername, ignoreCase = true) -> NOT_YOURSELF
            else -> null
        }
        if (message != null) return
        remember()
        stage = Stage.CHALLENGING
        openEvents()
        seekJob = viewModelScope.launch {
            try {
                val done = lichess.challenge(name, timeControl, rated) { challengeId = it }
                challengeId = null
                // Accepted: the game starts on the event stream.
                if (done == "accepted") delay(SEEK_GRACE_MS)
                if (stage == Stage.CHALLENGING) {
                    stage = Stage.LOBBY
                    message = if (done == "accepted") NetError.SERVER.text else DECLINED
                }
            } catch (e: NetException) {
                challengeId = null
                if (stage == Stage.CHALLENGING) {
                    stage = Stage.LOBBY
                    message = if (e.error == NetError.REFUSED) CHALLENGE_REFUSED else e.error.text
                }
            }
        }
    }

    /** A game against the Lichess AI, at once. */
    private fun playAi() {
        if (stage != Stage.LOBBY || !accounts.isLichessLinked) return
        message = null
        remember()
        stage = Stage.CONNECTING
        openEvents()
        seekJob = viewModelScope.launch {
            try {
                val id = lichess.challengeAi(timeControl, aiLevel)
                if (game?.id != id) join(id, null)
            } catch (e: NetException) {
                if (stage == Stage.CONNECTING) {
                    stage = Stage.LOBBY
                    message = e.error.text
                }
            }
        }
    }

    /** Lichess itself, for the games its rules keep there; they come back once played. */
    private fun openOnLichess() {
        if (stage != Stage.LOBBY) return
        remember()
        message = null
        val url = LichessPlay.webUrl(timeControl, opponent, friend)
        if (browser.open(url)) {
            accounts.lichessVisitAt = clock()
        } else {
            message = NO_BROWSER
        }
    }

    /** The lobby's choices, for next time. */
    private fun remember() {
        accounts.timeControl = timeControl
        accounts.rated = rated
        accounts.opponent = opponent
        accounts.aiLevel = aiLevel
        if (friend.isNotBlank()) accounts.friend = friend
    }

    /**
     * The games finished on Lichess since the player went there come back to the history,
     * unanalysed: the report analyses them when opened. Within [VISIT_WINDOW_MS] of the visit.
     */
    private fun bringBack() {
        val since = accounts.lichessVisitAt ?: return
        val h = history ?: return
        val username = accounts.lichessUsername ?: return
        if (!accounts.isLichessLinked || bringBackJob?.isActive == true) return
        if (clock() - since > VISIT_WINDOW_MS) {
            accounts.lichessVisitAt = null
            return
        }
        bringBackJob = viewModelScope.launch {
            val games = try {
                lichess.recentGames(username, since - VISIT_MARGIN_MS)
            } catch (e: NetException) {
                return@launch
            }
            var added = 0
            for (g in games.reversed()) {
                if (g.moves.isEmpty() || h.findExternal(g.key) != null || accounts.isImported(g.key)) continue
                val record = GameRecord.fromSite(g, GameKind.ONLINE, g.playedAt ?: clock()) ?: continue
                h.add(record)
                added++
            }
            if (added > 0) broughtBack += added
        }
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

    /** Lichess sends no new state for a declined offer: the offer is put away here. */
    fun declineDraw() {
        val before = drawOffers
        drawOffers = drawOffers.declined()
        act(onFailure = { drawOffers = before }) { lichess.draw(it, accept = false) }
    }

    fun askTakeback() {
        val g = game ?: return
        if (!g.canAskTakeback) return
        val plies = g.state.moves.size
        act {
            lichess.takeback(it, accept = true)
            // Lichess takes the request without a word even when the game does not allow takebacks.
            delay(TAKEBACK_ANSWER_MS)
            val now = game
            if (now != null && now.id == it && !now.isOver && !now.takebackAskedByMe && now.state.moves.size == plies) {
                message = TAKEBACK_REFUSED
            }
        }
    }

    fun cancelTakeback() = act { lichess.takeback(it, accept = false) }

    fun answerTakeback(accept: Boolean) {
        takebackAnswered = true
        act(onFailure = { takebackAnswered = false }) { lichess.takeback(it, accept) }
    }

    /** Ends the game the opponent left: a win ([victory]) or a draw. */
    fun claim(victory: Boolean) = act { lichess.claim(it, victory) }

    /** Waits for the opponent who left; the claim stays in the options. */
    fun postponeClaim() {
        claimPostponed = true
    }

    /** The finished game goes to the history (once), for its report. */
    private fun keep(g: OnlineGame) {
        val h = history ?: return
        val played = g.toAnalysable()
        if (played.moves.isEmpty()) return
        val known = h.findExternal(played.key)
        reportId = known?.id ?: GameRecord.fromSite(played, GameKind.ONLINE, clock())?.let { h.add(it).id }
    }

    /** Back to the lobby for another game. */
    fun newGame() {
        gameJob?.cancel()
        tickJob?.cancel()
        game = null
        pendingMove = null
        reportId = null
        message = null
        resetGameState()
        stage = Stage.LOBBY
        if (shown && accounts.isLichessLinked) openEvents()
    }

    private fun act(onFailure: () -> Unit = {}, block: suspend (String) -> Unit) {
        val g = game ?: return
        if (g.isOver) return
        message = null
        viewModelScope.launch {
            try {
                block(g.id)
            } catch (e: NetException) {
                onFailure()
                message = e.error.text
            }
        }
    }

    /** What belongs to one game only. */
    private fun resetGameState() {
        opponentGone = false
        claimAtMs = null
        claimPostponed = false
        drawOffers = DrawOffers()
        takebackAnswered = false
        confirmingResign = false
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
        myColor = color
        game = null
        pendingMove = null
        reportId = null
        resetGameState()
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
            is BoardEvent.OpponentGone -> {
                if (event.gone && !opponentGone) claimPostponed = false
                opponentGone = event.gone
                claimAtMs = if (event.gone) clock() + (event.claimWinInSeconds ?: 0) * 1000L else null
                nowMs = clock()
            }
            else -> Unit
        }
    }

    private fun show(next: OnlineGame) {
        val before = game
        drawOffers = drawOffers.next(before?.takeIf { it.id == next.id }, next)
        takebackAnswered = false
        game = next
        nowMs = clock()
        val moves = next.moves
        if (moves.size > heardMoves) {
            val last = moves.last()
            sounds.play(Sound.forMove(last.before, last.move))
        }
        heardMoves = moves.size
        if (pendingMove != null && (next.state.moves.size != pendingPly || next.isOver)) pendingMove = null
        if (next.state.moves.size > (before?.state?.moves?.size ?: 0)) {
            opponentGone = false
            claimAtMs = null
        }
        if (next.isOver && before?.isOver == false) {
            confirmingResign = false
            pendingMove = null
            if (next.myScore == 1.0) sounds.play(Sound.SUCCESS)
            keep(next)
        }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            // Until the game ends: no timer left running in the lobby.
            while (game?.isOver != true) {
                if (game?.runningClock != null || claimAtMs != null) nowMs = clock()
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
        bringBackJob?.cancel()
        seekJob?.cancel()
        gameJob?.cancel()
        tickJob?.cancel()
    }

    companion object {
        /** How long Lichess has to show a takeback request before the app says it was not passed on. */
        private const val TAKEBACK_ANSWER_MS = 4_000L
        private val TAKEBACK_REFUSED = LocalizedText(
            "Takebacks are not allowed in this game.",
            "Reprises non permises dans cette partie.",
        )

        private const val SEEK_GRACE_MS = 5_000L
        private const val TICK_MS = 100L
        /** How long after a visit to Lichess its games are looked for. */
        private const val VISIT_WINDOW_MS = 12 * 3_600_000L
        /** The game may have started a little before the app noted the visit. */
        private const val VISIT_MARGIN_MS = 5 * 60_000L
        val NO_OPPONENT = LocalizedText("No opponent found. Try again.", "Aucun adversaire trouvé. Réessaie.")
        val FRIEND_NAME = LocalizedText("Enter your friend's Lichess username.", "Saisis le nom d'utilisateur Lichess de ton ami.")
        val NOT_YOURSELF = LocalizedText("You can't challenge yourself.", "Tu ne peux pas te défier toi-même.")
        val DECLINED = LocalizedText("Your challenge was declined.", "Ton défi a été refusé.")
        val CHALLENGE_REFUSED = LocalizedText(
            "Lichess refused the challenge. Check the username, and that this player accepts challenges.",
            "Lichess a refusé le défi. Vérifie le nom, et que ce joueur accepte les défis.",
        )
        val NO_BROWSER = LocalizedText("Lichess couldn't be opened on this phone.", "Impossible d'ouvrir Lichess sur ce téléphone.")
    }
}
