package app.notchess.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.coach.EngineLadder
import app.notchess.core.course.BossMatch
import app.notchess.core.course.Curriculum
import app.notchess.core.engine.EngineFactory
import app.notchess.core.play.GameConfig
import app.notchess.core.play.GameSession
import app.notchess.core.play.GameSetup
import app.notchess.core.play.GameSummary
import app.notchess.core.play.Phase
import app.notchess.core.play.PremoveMode
import app.notchess.core.play.Premoves
import app.notchess.core.play.SessionListener
import app.notchess.core.play.SessionSnapshot
import app.notchess.core.play.SessionState
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.data.EloChange
import app.notchess.data.GameHistoryRepository
import app.notchess.data.ProfileRepository
import app.notchess.data.ReportAnalysis
import app.notchess.data.SettingsRepository
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A game against Stockfish: connects the [GameSession] to the screen and the profile
 * (game saving, Elo). Resumes the game in progress if there is one. Once the game is
 * over it goes to the history and the coach analyses it as a whole ([ReportAnalysis]):
 * the accuracy and the mistakes to review come from that analysis.
 * Every move of either side makes its board sound; a win plays the success chime.
 * With a [stageGame], the game is a journey stage's: its strength, nothing saved to resume;
 * a win clears a game stage, a boss match is played out game by game (see [StageGameOutcome]).
 * Otherwise the game follows the setup chosen in the Play tab ([SettingsRepository.gameSetup]):
 * its clock, the player's colour, Stockfish's strength. While Stockfish thinks, the player
 * may queue moves ([premoves]) as the premove setting allows.
 */
class GameViewModel(
    private val engines: EngineFactory,
    private val profiles: ProfileRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    /** Where finished games are saved for their report; null to keep none. */
    private val history: GameHistoryRepository? = null,
    /** Analyses the finished game for its report; null to leave it unanalysed. */
    private val reports: ReportAnalysis? = null,
    stageGame: StageGame? = null,
    /** The game setup and the premove setting; null: the defaults (no clock, no premoves). */
    private val settings: SettingsRepository? = null,
) : ViewModel() {
    /** The journey stage being played, null for a normal game. */
    var stageGame by mutableStateOf(stageGame)
        private set

    /** What the finished game did for [stageGame]. */
    var outcome by mutableStateOf<StageGameOutcome?>(null)
        private set

    /** The boss match this game belongs to, as it was before the game; null for another game. */
    var match by mutableStateOf<BossMatch?>(null)
        private set

    private var session: GameSession? = null
    private var collector: Job? = null

    /** Number of moves already heard: a longer list means a new move to sound. */
    private var heardMoves = 0

    var state by mutableStateOf<SessionState?>(null)
        private set

    /** The player's Elo at the start of the game. */
    var playerElo by mutableStateOf(profiles.profile.elo)
        private set

    var eloChange by mutableStateOf<EloChange?>(null)
        private set

    var orientation by mutableStateOf(Side.WHITE)
        private set

    /** Id of the finished game in the history, for its report. */
    var reportId by mutableStateOf<Long?>(null)
        private set

    /** The finished game as the history keeps it: analysed once [analysisProgress] is done. */
    val report: GameRecord? get() = reportId?.let { history?.get(it) }

    /** How far the analysis of the finished game is (0 to 1), null when it is not running. */
    val analysisProgress: Float? get() = reportId?.let { reports?.progress?.get(it) }

    /** The analysis of the finished game stopped on an engine failure. */
    val analysisFailed: Boolean get() = reportId?.let { reports?.failed?.contains(it) } == true

    /** The resign prompt is waiting for confirmation. */
    var confirmingResign by mutableStateOf(false)
        private set

    /** Moves queued while Stockfish thinks, played in turn the moment they are legal. */
    var premoves by mutableStateOf<List<Move>>(emptyList())
        private set

    /** How many moves may be queued (see [PremoveMode]). */
    val premoveMode: PremoveMode get() = settings?.premoveMode ?: PremoveMode.OFF

    private val listener = object : SessionListener {
        override fun onProgress(snapshot: SessionSnapshot) {
            save(snapshot)
        }

        override fun onFinished(summary: GameSummary) {
            eloChange = profiles.recordGame(summary)
            val challenge = stageGame
            val stage = challenge?.let { Curriculum.stage(it.stageId) }
            val won = summary.playerScore == 1.0
            save(null)
            when {
                challenge == null || stage == null -> Unit
                challenge.isBoss -> outcome = StageGameOutcome(won, profiles.recordBossGame(stage, summary.playerScore))
                else -> {
                    if (won) profiles.completeStage(stage)
                    outcome = StageGameOutcome(won, null)
                }
            }
            if (summary.playerScore == 1.0) sounds.play(Sound.SUCCESS)
            saveToHistory(summary)
        }
    }

    init {
        open()
    }

    /** When the screen opens: a new game if the previous one is over, or another stage (or none) is asked for. */
    fun ensureGame(stageGame: StageGame? = null) {
        if (stageGame != this.stageGame) {
            this.stageGame = stageGame
            newGame()
        } else if (state?.phase == Phase.OVER) {
            newGame()
        }
    }

    fun newGame() {
        session?.close()
        open()
    }

    fun play(move: Move) = session?.play(move)

    /** Queues [move] for when the turn comes: with a single premove, it takes the place of the one queued. */
    fun premove(move: Move) {
        val limit = premoveMode.limit
        premoves = when {
            limit <= 0 -> emptyList()
            limit == 1 -> listOf(move)
            premoves.size < limit -> premoves + move
            else -> premoves
        }
    }

    fun cancelPremoves() {
        premoves = emptyList()
    }

    fun undo() {
        confirmingResign = false
        premoves = emptyList()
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

    /** Calls off a game the player has not started: it is neither rated nor kept. True if it did. */
    fun abort(): Boolean {
        if (session?.abort() != true) return false
        premoves = emptyList()
        save(null)
        return true
    }

    /** Keeps the game in progress, to resume it if the app is closed; null once it is over. */
    private fun save(snapshot: SessionSnapshot?) {
        val challenge = stageGame
        if (challenge == null) profiles.saveGame(snapshot) else profiles.saveStageGame(challenge.stageId, snapshot)
    }

    fun retryEngine() = session?.retryEngine()

    /** Tries the analysis of the finished game again. */
    fun retryAnalysis() {
        reportId?.let { reports?.analyse(it) }
    }

    private fun open() {
        val challenge = stageGame
        // A journey game is kept apart: the other game in progress, if any, waits.
        val saved = if (challenge == null) profiles.savedGame else profiles.savedStageGame(challenge.stageId)
        match = challenge?.takeIf { it.isBoss }?.let { profiles.bossMatch(it.stageId) }
        val setup = settings?.gameSetup ?: GameSetup()
        val config = saved?.config
            ?: challenge?.let { GameConfig(playerSide = match?.nextSide ?: profiles.takeSide(), opponentElo = it.elo) }
            ?: GameConfig(
                playerSide = setup.side.pick(profiles.nextSide()),
                opponentElo = EngineLadder.playable(setup.level ?: profiles.profile.rating.nextOpponent),
                timeControl = setup.clock,
            )
        outcome = null
        premoves = emptyList()
        playerElo = profiles.profile.elo
        eloChange = null
        reportId = null
        confirmingResign = false
        orientation = config.playerSide
        val s = GameSession(engines, config, viewModelScope, listener, restore = saved)
        if (saved == null && challenge == null) profiles.saveGame(s.snapshot())
        session = s
        state = s.state.value
        // A restored game starts silent: only the moves played from now on are heard.
        heardMoves = s.state.value.moves.size
        collector?.cancel()
        collector = viewModelScope.launch { s.state.collect { show(it) } }
        s.start()
    }

    private fun show(next: SessionState) {
        val moves = next.moves
        if (moves.size > heardMoves) {
            val last = moves.last()
            sounds.play(Sound.forMove(last.before, last.move))
        }
        heardMoves = moves.size
        state = next
        playPremove(next)
    }

    /** The turn has come: the first queued move is played if it is legal, else the queue is dropped. */
    private fun playPremove(next: SessionState) {
        if (premoves.isEmpty()) return
        if (next.phase == Phase.OVER) {
            premoves = emptyList()
            return
        }
        if (!next.isPlayerTurn) return
        val step = Premoves.next(next.position, next.config.playerSide, premoves)
        premoves = step?.second ?: emptyList()
        step?.first?.let { session?.play(it) }
    }

    /** The finished game goes to the history, then the coach analyses it as a whole. */
    private fun saveToHistory(summary: GameSummary) {
        val h = history ?: return
        val final = session?.state?.value ?: return
        // A game resigned before any move has nothing to report.
        if (final.moves.isEmpty()) return
        val side = final.config.playerSide
        val record = GameRecord(
            finishedAt = profiles.now(),
            playerSide = side,
            opponentElo = final.config.opponentElo,
            result = summary.result,
            moves = final.moves.map { it.move },
            startFen = final.config.startFen,
            accuracy = null,
            rated = summary.rated,
            analysed = false,
            kind = if (stageGame != null) GameKind.JOURNEY else GameKind.STOCKFISH,
            whiteElo = if (side == Side.WHITE) playerElo else final.config.opponentElo,
            blackElo = if (side == Side.BLACK) playerElo else final.config.opponentElo,
            timeControl = final.config.timeControl,
            stageId = stageGame?.stageId,
        )
        val id = h.add(record).id
        reportId = id
        reports?.analyse(id)
    }

    override fun onCleared() {
        session?.close()
    }
}
