package app.chesscoach.ui.puzzles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.chesscoach.core.Move
import app.chesscoach.core.Position
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.play.ReviewItem
import app.chesscoach.core.puzzle.Puzzle
import app.chesscoach.core.puzzle.PuzzleAnswer
import app.chesscoach.core.puzzle.PuzzleSession
import app.chesscoach.data.EloChange
import app.chesscoach.data.ProfileRepository
import app.chesscoach.data.PuzzleRepository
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
}

/** A tactics session: one puzzle after the other, a notch above the player's level. */
class PuzzleViewModel(
    private val puzzles: PuzzleRepository,
    private val profiles: ProfileRepository,
) : ViewModel() {
    var stage by mutableStateOf(PuzzleStage.LOADING)
        private set
    var puzzle by mutableStateOf<Puzzle?>(null)
        private set
    var position by mutableStateOf(Position.START)
        private set
    var lastMove by mutableStateOf<Move?>(null)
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

    /** Theme to train, null for every theme. */
    var theme by mutableStateOf<String?>(null)
        private set

    private var session: PuzzleSession? = null
    private var recorded = false
    private var job: Job? = null

    init {
        puzzles.seedFrom(profiles.profile.elo)
        next()
    }

    fun selectTheme(newTheme: String?) {
        if (newTheme == theme) return
        theme = newTheme
        next()
    }

    fun next() {
        puzzle?.let { puzzles.markSeen(it, solved = stage == PuzzleStage.SOLVED) }
        job?.cancel()
        job = viewModelScope.launch {
            stage = PuzzleStage.LOADING
            val picked = puzzles.next(theme)
            if (picked == null) {
                stage = PuzzleStage.UNAVAILABLE
                return@launch
            }
            open(picked)
        }
    }

    private suspend fun open(picked: Puzzle) {
        val s = PuzzleSession(picked)
        session = s
        puzzle = picked
        recorded = false
        failed = false
        solutionShown = false
        found = 0
        ratingChange = null
        wrongMove = null
        hintSquare = null
        // The opponent's setup move is shown being played.
        position = picked.setup
        lastMove = null
        stage = PuzzleStage.REPLYING
        delay(SETUP_DELAY_MS)
        position = s.position
        lastMove = s.lastMove
        stage = PuzzleStage.SOLVING
    }

    fun play(move: Move) {
        val s = session ?: return
        if (stage != PuzzleStage.SOLVING && stage != PuzzleStage.WRONG) return
        val before = s.position
        wrongMove = null
        when (val answer = s.play(move)) {
            is PuzzleAnswer.Wrong -> {
                wrongMove = answer.move
                stage = PuzzleStage.WRONG
                fail(before, answer.move, answer.expected)
            }
            is PuzzleAnswer.Correct -> {
                hintSquare = null
                found++
                position = before.play(move)
                lastMove = move
                stage = PuzzleStage.REPLYING
                job = viewModelScope.launch {
                    delay(REPLY_DELAY_MS)
                    position = s.position
                    lastMove = answer.reply
                    stage = PuzzleStage.SOLVING
                }
            }
            is PuzzleAnswer.Solved -> {
                hintSquare = null
                found++
                position = s.position
                lastMove = move
                finish()
            }
        }
    }

    fun hint() {
        val s = session ?: return
        if (stage != PuzzleStage.SOLVING && stage != PuzzleStage.WRONG) return
        hintSquare = s.hint()
    }

    /** Plays the next move of the solution for the player. */
    fun showSolution() {
        val s = session ?: return
        if (stage != PuzzleStage.SOLVING && stage != PuzzleStage.WRONG) return
        val before = s.position
        val expected = s.expected ?: return
        if (!recorded) fail(before, null, expected)
        solutionShown = true
        wrongMove = null
        hintSquare = null
        when (val answer = s.showSolution()) {
            is PuzzleAnswer.Correct -> {
                position = before.play(expected)
                lastMove = expected
                stage = PuzzleStage.REPLYING
                job = viewModelScope.launch {
                    delay(REPLY_DELAY_MS)
                    position = s.position
                    lastMove = answer.reply
                    stage = PuzzleStage.SOLVING
                }
            }
            is PuzzleAnswer.Solved -> {
                position = s.position
                lastMove = expected
                finish()
            }
            is PuzzleAnswer.Wrong -> Unit
        }
    }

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
            if (session?.hinted != true) ratingChange = puzzles.record(current, 0.0)
        }
        if (played != null) {
            profiles.addReview(ReviewItem(before.toFen(), played, expected, MoveQuality.MISTAKE))
        }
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
    }
}
