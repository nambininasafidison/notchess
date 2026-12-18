package app.notchess.ui.lesson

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
import app.notchess.core.course.History
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonAnswer
import app.notchess.core.course.LessonSession
import app.notchess.core.course.LessonStep
import app.notchess.core.course.PlayOutEngine
import app.notchess.core.course.PlayOutReason
import app.notchess.core.course.RepertoireJudge
import app.notchess.core.course.Stage
import app.notchess.core.course.StepPhase
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.data.ProfileRepository
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/** What the lesson screen shows: a copy of the session's state, plus the moves being animated. */
data class LessonUi(
    val index: Int,
    val count: Int,
    val step: LessonStep,
    val phase: StepPhase,
    val position: Position,
    val lastMove: Move?,
    /** Side the board lets move, null while nothing is expected (animation, engine…). */
    val movableSide: Side?,
    val orientation: Side,
    val mistakes: Int,
    val stepMistakes: Int,
    val rejectedMove: Move?,
    /** The repertoire move, after a sound move off the line. */
    val repertoireMove: Move?,
    val stars: Set<Int>,
    val movesLeft: Int,
    /** Find the move: the player's moves of the line already found. */
    val found: Int,
    val outcome: PlayOutReason?,
    val isLastStep: Boolean,
)

/** The engine of a play-out or of a repertoire check. */
enum class EngineStatus { IDLE, STARTING, READY, ERROR }

/** A short message after a refused move. */
enum class LessonNotice { NO_CHECKS }

/**
 * Plays one lesson (or an authored practice stage) step by step: the board, the coach's
 * replies, the engine of the play-outs, the sounds; completes the stage at the end.
 */
class LessonViewModel(
    private val engines: EngineFactory,
    private val profiles: ProfileRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    stage: Stage,
    lesson: Lesson?,
    private val random: Random = Random.Default,
) : ViewModel() {
    var stage by mutableStateOf(stage)
        private set

    /** The lesson's content; null if this build has none for the stage. */
    var lesson by mutableStateOf(lesson)
        private set

    var ui by mutableStateOf<LessonUi?>(null)
        private set

    /** Square of the piece to move, after a hint. */
    var hintSquare by mutableStateOf<Int?>(null)
        private set

    var notice by mutableStateOf<LessonNotice?>(null)
        private set

    var engineStatus by mutableStateOf(EngineStatus.IDLE)
        private set

    /** Why the engine failed, in every language. */
    var engineError by mutableStateOf<LocalizedText?>(null)
        private set

    /** The whole lesson is done and the stage completed. */
    var finished by mutableStateOf(false)
        private set

    private var session: LessonSession? = null

    /** An animation or the engine is running: the board waits. */
    private var busy = false
    private var job: Job? = null
    private var engine: ChessEngine? = null
    private val engineLock = Mutex()

    init {
        start()
    }

    /** Opens [newStage] (from the start), unless it is the lesson already in progress. */
    fun open(newStage: Stage, newLesson: Lesson?) {
        if (newStage.id == stage.id && !finished && session != null) return
        stage = newStage
        lesson = newLesson
        start()
    }

    private fun start() {
        job?.cancel()
        busy = false
        finished = false
        hintSquare = null
        notice = null
        session = lesson?.let(::LessonSession)
        publish()
        prepareStep()
    }

    fun play(move: Move) {
        val s = session ?: return
        if (busy) return
        val before = s.position
        notice = null
        when (val answer = s.play(move)) {
            is LessonAnswer.Right -> {
                hintSquare = null
                sounds.play(Sound.CORRECT)
                animateReply(before.play(move), move, answer.reply)
            }
            is LessonAnswer.Solved -> {
                hintSquare = null
                sounds.play(Sound.CORRECT)
                publish()
            }
            is LessonAnswer.Wrong -> {
                sounds.play(Sound.WRONG)
                publish()
            }
            is LessonAnswer.OffBook -> {
                publish()
                judgeOffBook(s, before, answer.move)
            }
            is LessonAnswer.Refused -> {
                sounds.play(Sound.WRONG)
                notice = LessonNotice.NO_CHECKS
                publish()
            }
            is LessonAnswer.Collected -> {
                sounds.play(if (answer.star) Sound.CORRECT else Sound.forMove(before, move))
                publish()
            }
            is LessonAnswer.Failed -> {
                sounds.play(Sound.WRONG)
                publish()
            }
            is LessonAnswer.Played -> {
                sounds.play(Sound.forMove(before, move))
                publish()
                if (s.phase == StepPhase.ENGINE) engineTurn(s)
            }
            LessonAnswer.Ignored -> publish()
        }
    }

    /** Continue: the next step, or the end of the lesson. */
    fun next() {
        val s = session ?: return
        if (busy) return
        hintSquare = null
        notice = null
        if (s.next()) {
            publish()
            prepareStep()
        } else if (s.isFinished) {
            finish()
        }
    }

    fun retry() {
        val s = session ?: return
        if (busy) return
        hintSquare = null
        notice = null
        s.retry()
        publish()
        prepareStep()
    }

    fun hint() {
        val s = session ?: return
        if (busy) return
        hintSquare = s.hint()
    }

    /** Plays the move to find for the player (after a few misses). */
    fun showSolution() {
        val s = session ?: return
        if (busy) return
        val before = s.position
        hintSquare = null
        notice = null
        when (val answer = s.showSolution()) {
            is LessonAnswer.Right -> {
                sounds.play(Sound.forMove(before, answer.move))
                animateReply(before.play(answer.move), answer.move, answer.reply)
            }
            is LessonAnswer.Solved -> {
                sounds.play(Sound.forMove(before, answer.move))
                publish()
            }
            else -> Unit
        }
    }

    /** Play-out: give up (then Retry). */
    fun resign() {
        val s = session ?: return
        job?.cancel()
        busy = false
        s.resign()
        publish()
    }

    fun retryEngine() {
        engineError = null
        engineStatus = EngineStatus.IDLE
        val s = session ?: return
        prepareStep()
        if (s.phase == StepPhase.ENGINE) engineTurn(s)
    }

    // --- Flow ---

    /** Play-outs start the engine as soon as the step opens. */
    private fun prepareStep() {
        val s = session ?: return
        if (s.step is LessonStep.PlayOut && engine == null) {
            viewModelScope.launch { runCatching { ensureEngine() } }
        }
    }

    private fun animateReply(afterMove: Position, move: Move, reply: Move) {
        busy = true
        publish(shownPosition = afterMove, shownLastMove = move)
        job = viewModelScope.launch {
            delay(REPLY_DELAY_MS)
            sounds.play(Sound.forMove(afterMove, reply))
            busy = false
            publish()
        }
    }

    private fun judgeOffBook(s: LessonSession, before: Position, move: Move) {
        busy = true
        job = viewModelScope.launch {
            val sound = try {
                RepertoireJudge.isSound(ensureEngine(), before, move)
            } catch (e: CancellationException) {
                throw e
            } catch (e: EngineException) {
                false
            }
            busy = false
            s.resolveOffBook(sound)
            if (!sound) sounds.play(Sound.WRONG)
            publish()
        }
    }

    private fun engineTurn(s: LessonSession) {
        val game = s.playOut ?: return
        busy = true
        publish()
        job = viewModelScope.launch {
            val started = System.nanoTime()
            try {
                val e = ensureEngine()
                val move = PlayOutEngine.reply(e, game.step.fen, game.game.uciMoves(), game.step.engineElo, random)
                val elapsed = (System.nanoTime() - started) / 1_000_000
                if (elapsed < MIN_REPLY_MS) delay(MIN_REPLY_MS - elapsed)
                busy = false
                if (move == null) {
                    publish()
                    return@launch
                }
                val before = s.position
                when (s.playEngine(move)) {
                    is LessonAnswer.Failed -> sounds.play(Sound.WRONG)
                    is LessonAnswer.Solved -> sounds.play(Sound.CORRECT)
                    else -> sounds.play(Sound.forMove(before, move))
                }
                publish()
            } catch (e: CancellationException) {
                throw e
            } catch (e: EngineException) {
                busy = false
                engineStatus = EngineStatus.ERROR
                engineError = e.text
                publish()
            }
        }
    }

    private suspend fun ensureEngine(): ChessEngine = engineLock.withLock {
        engine?.let { return@withLock it }
        engineStatus = EngineStatus.STARTING
        publish()
        try {
            val e = engines.start()
            e.newGame()
            engine = e
            engineStatus = EngineStatus.READY
            publish()
            e
        } catch (e: EngineException) {
            engineStatus = EngineStatus.ERROR
            engineError = e.text
            publish()
            throw e
        }
    }

    private fun finish() {
        if (finished) return
        finished = true
        if (History.isChapter(stage.id)) profiles.completeChapter(stage.id) else profiles.completeStage(stage)
        sounds.play(Sound.SUCCESS)
        closeEngine()
    }

    private fun closeEngine() {
        engine?.close()
        engine = null
        engineStatus = EngineStatus.IDLE
    }

    private fun publish(shownPosition: Position? = null, shownLastMove: Move? = null) {
        val s = session ?: run {
            ui = null
            return
        }
        val step = s.step
        val repertoire = if (s.phase == StepPhase.OFF_BOOK) s.expected else null
        val waiting = busy || engineStatus == EngineStatus.STARTING
        ui = LessonUi(
            index = s.index,
            count = s.steps.size,
            step = step,
            phase = s.phase,
            position = shownPosition ?: s.position,
            lastMove = if (shownPosition != null) shownLastMove else s.lastMove,
            movableSide = if (waiting) null else s.movableSide,
            orientation = s.playerSide,
            mistakes = s.mistakes,
            stepMistakes = s.stepMistakes,
            rejectedMove = s.rejectedMove,
            repertoireMove = repertoire,
            stars = s.stars,
            found = s.ply / 2,
            movesLeft = if (step is LessonStep.PlayOut) s.playOut?.movesLeft ?: 0 else s.movesLeft,
            outcome = s.playOut?.outcome,
            isLastStep = s.index == s.steps.lastIndex,
        )
    }

    override fun onCleared() {
        job?.cancel()
        closeEngine()
    }

    companion object {
        const val REPLY_DELAY_MS = 450L
        const val MIN_REPLY_MS = 500L
    }
}
