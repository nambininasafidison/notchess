package app.notchess.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.course.Curriculum
import app.notchess.core.engine.EngineFactory
import app.notchess.core.play.GameConfig
import app.notchess.core.play.GameSession
import app.notchess.core.play.GameSummary
import app.notchess.core.play.Phase
import app.notchess.core.play.ReviewItem
import app.notchess.core.play.SessionListener
import app.notchess.core.play.SessionSnapshot
import app.notchess.core.play.SessionState
import app.notchess.data.EloChange
import app.notchess.data.GameHistoryRepository
import app.notchess.data.ProfileRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.report.GameRecorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A game against Stockfish: connects the coach's [GameSession] to the screen and the
 * profile (game saving, reviews, Elo). Resumes the game in progress if there is one.
 * Every move of either side makes its board sound; a win plays the success chime.
 * With a [boss], the game is that boss's challenge: its strength, White for the player,
 * nothing saved to resume; a win completes the boss stage.
 */
class GameViewModel(
    private val engines: EngineFactory,
    private val profiles: ProfileRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    /** Where finished games are saved for their report; null to keep none. */
    private val history: GameHistoryRepository? = null,
    boss: BossChallenge? = null,
) : ViewModel() {
    /** The boss being challenged, null for a normal game. */
    var boss by mutableStateOf(boss)
        private set

    /** The boss was beaten in this game. */
    var bossBeaten by mutableStateOf(false)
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

    /** Mistakes of this game sent to reviews, retried moves included. */
    var reviewsThisGame by mutableStateOf(0)
        private set
    private val reviewed = HashSet<String>()

    /** Id of the finished game in the history, for its report. */
    var reportId by mutableStateOf<Long?>(null)
        private set
    private val recorder = GameRecorder()

    /** The resign prompt is waiting for confirmation. */
    var confirmingResign by mutableStateOf(false)
        private set

    private val listener = object : SessionListener {
        override fun onReview(item: ReviewItem) {
            if (reviewed.add("${item.fen}|${item.played.uci}")) reviewsThisGame++
            profiles.addReview(item)
            recorder.onReview(item)
        }

        override fun onProgress(snapshot: SessionSnapshot) {
            if (boss == null) profiles.saveGame(snapshot)
        }

        override fun onFinished(summary: GameSummary) {
            eloChange = profiles.recordGame(summary)
            val challenge = boss
            if (challenge == null) {
                profiles.saveGame(null)
            } else if (summary.playerScore == 1.0) {
                Curriculum.stage(challenge.stageId)?.let(profiles::completeStage)
                bossBeaten = true
            }
            if (summary.playerScore == 1.0) sounds.play(Sound.SUCCESS)
            saveToHistory(summary)
        }
    }

    init {
        open()
    }

    /** When the screen opens: a new game if the previous one is over, or another boss (or none) is asked for. */
    fun ensureGame(boss: BossChallenge? = null) {
        if (boss != this.boss) {
            this.boss = boss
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
        val challenge = boss
        // A boss game is never resumed nor saved: the game in progress, if any, waits.
        val saved = if (challenge == null) profiles.savedGame else null
        val config = challenge?.let { GameConfig(playerSide = Side.WHITE, opponentElo = it.elo, coachEnabled = profiles.coachEnabled) }
            ?: saved?.config
            ?: GameConfig(
                playerSide = profiles.nextSide(),
                opponentElo = profiles.profile.rating.nextOpponent,
                coachEnabled = profiles.coachEnabled,
            )
        bossBeaten = false
        playerElo = profiles.profile.elo
        eloChange = null
        reportId = null
        reviewsThisGame = 0
        reviewed.clear()
        confirmingResign = false
        orientation = config.playerSide
        val s = GameSession(engines, config, viewModelScope, listener, restore = saved)
        if (saved == null && challenge == null) profiles.saveGame(s.snapshot())
        session = s
        state = s.state.value
        recorder.reset(s.state.value)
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
        recorder.observe(next)
        state = next
    }

    /** The finished game goes to the history, with what the coach knew of each move. */
    private fun saveToHistory(summary: GameSummary) {
        val h = history ?: return
        val final = session?.state?.value ?: return
        // A game resigned before any move has nothing to report.
        if (final.moves.isEmpty()) return
        recorder.observe(final)
        reportId = h.add(recorder.record(final, summary, profiles.now(), profiles.profile.reviews)).id
    }

    override fun onCleared() {
        session?.close()
    }
}
