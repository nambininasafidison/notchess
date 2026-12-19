package app.notchess.ui.puzzles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.audio.Sound
import app.notchess.core.coach.MoveQuality
import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleAnswer
import app.notchess.core.puzzle.PuzzleSession
import app.notchess.data.EloChange
import app.notchess.data.ProfileRepository
import app.notchess.data.PuzzleRepository
import app.notchess.data.PuzzleRun
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the player is in the current puzzle. */
enum class PuzzleStage {
    /** The pack is loading. */
    LOADING,

    /** The app was built without the puzzle pack. */
    UNAVAILABLE,

    /** The player has to find the next move. */
    SOLVING,

    /** The opponent is answering a right move. */
    REPLYING,

    /** Wrong move: try again or see the solution. */
    WRONG,

    /** Puzzle over. */
    SOLVED,

    /** The run is over (survival, rush): its score is shown. */
    OVER,
}

/**
 * A tactics session: rated puzzles one after the other, a notch above the player's level, or
 * a [PuzzleRun] whose puzzles start easy and get harder.
 */
class PuzzleViewModel(
    private val puzzles: PuzzleRepository,
    private val profiles: ProfileRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
) : ViewModel() {
    var stage by mutableStateOf(PuzzleStage.LOADING)
        private set
    var puzzle by mutableStateOf<Puzzle?>(null)
        private set
    var position by mutableStateOf(Position.START)
        private set
    var lastMove by mutableStateOf<Move?>(null)
        private set

    /** The moves on the board so far, from the opponent's setup move: the player can look back at them. */
    var moves by mutableStateOf<List<PlayedMove>>(emptyList())
        private set

    /** The wrong move just played, shown in red. */
    var wrongMove by mutableStateOf<Move?>(null)
        private set

    /** Square of the piece to move, after a hint. */
    var hintSquare by mutableStateOf<Int?>(null)
        private set

    /** Right moves found in this puzzle, for the green checks. */
    var found by mutableStateOf(0)
        private set
    var ratingChange by mutableStateOf<EloChange?>(null)
        private set
    var failed by mutableStateOf(false)
        private set

    /** The player asked for the solution (as opposed to finding it after a miss). */
    var solutionShown by mutableStateOf(false)
        private set

    /** The theme trained ("by theme"), null for rated puzzles and runs, which take every theme. */
    var theme by mutableStateOf<String?>(null)
        private set

    /** The run being played, null for rated puzzles. */
    var run by mutableStateOf<PuzzleRun?>(null)
        private set

    /** Puzzles solved in this run. */
    var runScore by mutableStateOf(0)
        private set

    /** Survival: puzzles that can still be skipped in this run. */
    var skipsLeft by mutableStateOf(0)
        private set

    /** Against the clock: the time left, in milliseconds. */
    var timeLeftMs by mutableStateOf(0L)
        private set

    /** The run just ended on a new best score. */
    var newBest by mutableStateOf(false)
        private set

    /** The move to find when a survival run ended. */
    var missedMove by mutableStateOf<Move?>(null)
        private set

    private var runLength = 0
    private val runPuzzles = HashSet<String>()
    private var clock: Job? = null

    private var session: PuzzleSession? = null
    private var recorded = false

    /** Positions of this puzzle already sent to the reviews. */
    private val reviewed = HashSet<String>()
    private var job: Job? = null

    init {
        puzzles.seedFrom(profiles.profile.elo)
        next()
    }

    /** Starts [newRun] from its first, easy puzzle; null goes back to rated puzzles (every theme). */
    fun start(newRun: PuzzleRun?) {
        clock?.cancel()
        clock = null
        val wasOther = run != null || theme != null
        run = newRun
        theme = null
        missedMove = null
        newBest = false
        if (newRun == null) {
            if (wasOther || puzzle == null) next()
            return
        }
        runScore = 0
        runLength = 0
        runPuzzles.clear()
        skipsLeft = if (newRun == PuzzleRun.SURVIVAL) SURVIVAL_SKIPS else 0
        timeLeftMs = if (newRun == PuzzleRun.RUSH) RUSH_MS else 0L
        next()
    }

    /** Leaves the run or the theme being trained, if any, for rated puzzles. */
    fun leaveRun() {
        if (run != null || theme != null) start(null)
    }

    /** Trains [newTheme] alone: rated puzzles of that theme, one after the other. */
    fun startTheme(newTheme: String) {
        if (run != null) start(null)
        if (newTheme == theme && puzzle != null) return
        theme = newTheme
        next()
    }

    fun next() {
        puzzle?.let { puzzles.markSeen(it, solved = stage == PuzzleStage.SOLVED) }
        job?.cancel()
        val current = run
        job = viewModelScope.launch {
            stage = PuzzleStage.LOADING
            val picked = if (current == null) puzzles.next(theme) else puzzles.nextAt(runTarget(current), runPuzzles)
            if (picked == null) {
                stage = PuzzleStage.UNAVAILABLE
                return@launch
            }
            if (current != null) {
                runPuzzles += picked.id
                runLength++
            }
            open(picked)
            // The clock starts with the first puzzle on the board.
            if (current == PuzzleRun.RUSH && clock == null) startClock()
        }
    }

    /** How hard the next puzzle of [run] is: easy at first, then a little harder each time. */
    private fun runTarget(run: PuzzleRun): Int = when (run) {
        PuzzleRun.SURVIVAL -> SURVIVAL_START + SURVIVAL_STEP * runLength
        PuzzleRun.RUSH -> RUSH_START + RUSH_STEP * runLength
    }

    private fun startClock() {
        clock = viewModelScope.launch {
            while (timeLeftMs > 0) {
                delay(CLOCK_TICK_MS)
                timeLeftMs = (timeLeftMs - CLOCK_TICK_MS).coerceAtLeast(0)
            }
            endRun()
        }
    }

    private fun endRun() {
        val current = run ?: return
        if (stage == PuzzleStage.OVER) return
        clock?.cancel()
        job?.cancel()
        hintSquare = null
        newBest = puzzles.recordRun(current, runScore)
        stage = PuzzleStage.OVER
    }

    /** Survival: on to another puzzle without losing the run, a set number of times. */
    fun skip() {
        if (run != PuzzleRun.SURVIVAL || skipsLeft == 0 || stage != PuzzleStage.SOLVING) return
        skipsLeft--
        next()
    }

    private suspend fun open(picked: Puzzle) {
        val s = PuzzleSession(picked)
        session = s
        puzzle = picked
        recorded = false
        reviewed.clear()
        failed = false
        solutionShown = false
        found = 0
        ratingChange = null
        wrongMove = null
        hintSquare = null
        // The opponent's setup move is shown being played.
        position = picked.setup
        lastMove = null
        moves = emptyList()
        stage = PuzzleStage.REPLYING
        delay(SETUP_DELAY_MS)
        position = s.position
        lastMove = s.lastMove
        moves = listOf(played(picked.setup, picked.setupMove))
        sounds.play(Sound.forMove(picked.setup, picked.setupMove))
        stage = PuzzleStage.SOLVING
    }

    fun play(move: Move) {
        val s = session ?: return
        // In a run, a wrong move is not tried again.
        if (stage != PuzzleStage.SOLVING && !(stage == PuzzleStage.WRONG && run == null)) return
        val before = s.position
        wrongMove = null
        when (val answer = s.play(move)) {
            is PuzzleAnswer.Wrong -> {
                sounds.play(Sound.WRONG)
                wrongMove = answer.move
                fail(before, answer.move, answer.expected)
                when (run) {
                    null -> stage = PuzzleStage.WRONG
                    PuzzleRun.SURVIVAL -> {
                        missedMove = answer.expected
                        endRun()
                    }
                    PuzzleRun.RUSH -> {
                        stage = PuzzleStage.WRONG
                        timeLeftMs = (timeLeftMs - RUSH_PENALTY_MS).coerceAtLeast(0)
                        job = viewModelScope.launch {
                            delay(RUN_PAUSE_MS)
                            if (timeLeftMs > 0) next()
                        }
                    }
                }
            }
            is PuzzleAnswer.Correct -> {
                hintSquare = null
                found++
                playAndReply(s, before, move, answer.reply)
            }
            is PuzzleAnswer.Solved -> {
                hintSquare = null
                found++
                position = s.position
                lastMove = move
                moves = moves + played(before, move)
                // Solved by the player: the success chime replaces the move sound.
                sounds.play(if (solutionShown) Sound.forMove(before, move) else Sound.SUCCESS)
                if (run == null) {
                    finish()
                } else {
                    // A run goes on by itself.
                    runScore++
                    stage = PuzzleStage.SOLVED
                    job = viewModelScope.launch {
                        delay(RUN_PAUSE_MS)
                        next()
                    }
                }
            }
        }
    }

    fun hint() {
        if (run != null) return
        val s = session ?: return
        if (stage != PuzzleStage.SOLVING && stage != PuzzleStage.WRONG) return
        hintSquare = s.hint()
    }

    /** Plays the next move of the solution for the player. */
    fun showSolution() {
        if (run != null) return
        val s = session ?: return
        if (stage != PuzzleStage.SOLVING && stage != PuzzleStage.WRONG) return
        val before = s.position
        val expected = s.expected ?: return
        fail(before, null, expected)
        solutionShown = true
        wrongMove = null
        hintSquare = null
        when (val answer = s.showSolution()) {
            is PuzzleAnswer.Correct -> playAndReply(s, before, expected, answer.reply)
            is PuzzleAnswer.Solved -> {
                position = s.position
                lastMove = expected
                moves = moves + played(before, expected)
                sounds.play(Sound.forMove(before, expected))
                finish()
            }
            is PuzzleAnswer.Wrong -> Unit
        }
    }

    /** Shows [move] played from [before], then the opponent's [reply] a moment later. */
    private fun playAndReply(s: PuzzleSession, before: Position, move: Move, reply: Move) {
        val afterMove = before.play(move)
        position = afterMove
        lastMove = move
        moves = moves + played(before, move)
        sounds.play(Sound.forMove(before, move))
        stage = PuzzleStage.REPLYING
        job = viewModelScope.launch {
            delay(REPLY_DELAY_MS)
            position = s.position
            lastMove = reply
            moves = moves + played(afterMove, reply)
            sounds.play(Sound.forMove(afterMove, reply))
            stage = PuzzleStage.SOLVING
        }
    }

    private fun played(before: Position, move: Move) = PlayedMove(move, before.toSan(move), before, before.play(move))

    /** Back to the move to find after a wrong move. */
    fun retry() {
        if (stage == PuzzleStage.WRONG) {
            wrongMove = null
            stage = PuzzleStage.SOLVING
        }
    }

    private fun fail(before: Position, played: Move?, expected: Move) {
        failed = true
        val current = puzzle ?: return
        if (!recorded) {
            recorded = true
            // Runs are not rated.
            if (run == null && session?.hinted != true) ratingChange = puzzles.record(current, 0.0)
        }
        // Every missed position goes to the reviews, also when the solution is asked
        // for without a try (no wrong move to show then).
        val fen = before.toFen()
        if (played != null || fen !in reviewed) profiles.addReview(fen, played, expected, MoveQuality.MISTAKE)
        reviewed += fen
    }

    private fun finish() {
        val s = session ?: return
        val current = puzzle ?: return
        if (!recorded) {
            recorded = true
            s.ratedScore?.let { ratingChange = puzzles.record(current, it) }
        }
        stage = PuzzleStage.SOLVED
    }

    companion object {
        const val SETUP_DELAY_MS = 600L
        const val REPLY_DELAY_MS = 450L

        /** In a run, the pause on a solved or missed puzzle before the next one. */
        const val RUN_PAUSE_MS = 500L
        const val SURVIVAL_SKIPS = 1
        const val SURVIVAL_START = 700
        const val SURVIVAL_STEP = 70
        const val RUSH_MS = 180_000L
        const val RUSH_PENALTY_MS = 10_000L
        const val RUSH_START = 600
        const val RUSH_STEP = 45
        private const val CLOCK_TICK_MS = 100L
    }
}
