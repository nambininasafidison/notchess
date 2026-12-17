package app.notchess.ui.reviews

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.audio.Sound
import app.notchess.core.review.ReviewDrill
import app.notchess.data.ProfileRepository
import app.notchess.data.SoundPlayer
import app.notchess.ui.StoredReview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the player is in the review drill. */
enum class DrillStage {
    /** No drill: the list of reviews. */
    IDLE,

    /** The player looks for the best move. */
    ASKING,

    /** Found: the move is shown, the next position comes by itself. */
    RIGHT,

    /** Missed: the best move is shown with an arrow. */
    WRONG,

    /** Every position of the drill was answered. */
    DONE,
}

/**
 * "Review now": the due positions one after the other. Right → the position moves up
 * the schedule; wrong → the best move is shown, the position goes back to the first
 * box and comes back once more at the end of the drill.
 */
class ReviewDrillViewModel(
    private val profiles: ProfileRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
) : ViewModel() {
    var stage by mutableStateOf(DrillStage.IDLE)
        private set

    /** The position being asked. */
    var current by mutableStateOf<StoredReview?>(null)
        private set
    var position by mutableStateOf(Position.START)
        private set

    /** The player's answer: the move played, null if the move was asked for. */
    var answer by mutableStateOf<Move?>(null)
        private set

    /** Number of the current question (from 1) and number of questions, repeats included. */
    var number by mutableStateOf(0)
        private set
    var total by mutableStateOf(0)
        private set

    /** Positions of the drill (each counted once) and those found at the first try. */
    var positions by mutableStateOf(0)
        private set
    var firstTry by mutableStateOf(0)
        private set

    /** The missed position comes back at the end of this drill. */
    var comesBack by mutableStateOf(false)
        private set

    /** Positions learned during this drill. */
    var learned by mutableStateOf(0)
        private set

    private val queue = ArrayList<StoredReview>()
    private val missed = HashSet<String>()
    private var index = 0
    private var job: Job? = null

    /** Starts a drill over the positions due now; does nothing if none is due. */
    fun start() {
        val due = profiles.profile.dueReviews(profiles.now())
        if (due.isEmpty()) return
        job?.cancel()
        queue.clear()
        queue += due
        missed.clear()
        index = 0
        positions = due.size
        firstTry = 0
        learned = 0
        ask()
    }

    fun play(move: Move) {
        val review = current ?: return
        if (stage != DrillStage.ASKING) return
        val right = ReviewDrill.isRight(position, review.best, move)
        answer = move
        record(review, right)
        if (right) {
            sounds.play(Sound.CORRECT)
            stage = DrillStage.RIGHT
            job = viewModelScope.launch {
                delay(RIGHT_DELAY_MS)
                next()
            }
        } else {
            sounds.play(Sound.WRONG)
            stage = DrillStage.WRONG
        }
    }

    /** The player gives up on this position: it counts as missed. */
    fun reveal() {
        val review = current ?: return
        if (stage != DrillStage.ASKING) return
        answer = null
        record(review, false)
        sounds.play(Sound.WRONG)
        stage = DrillStage.WRONG
    }

    fun next() {
        if (stage != DrillStage.RIGHT && stage != DrillStage.WRONG) return
        job?.cancel()
        index++
        ask()
    }

    /** Back to the list; the answers given are kept. */
    fun close() {
        job?.cancel()
        stage = DrillStage.IDLE
        current = null
        answer = null
        number = 0
        total = 0
    }

    private fun record(review: StoredReview, right: Boolean) {
        val firstAnswer = review.key !in missed
        val updated = profiles.answerReview(review, right)
        if (right && firstAnswer) firstTry++
        if (updated.isLearned && !review.isLearned) learned++
        comesBack = !right && missed.add(review.key)
        if (comesBack) {
            // A missed position comes back once at the end of the drill.
            queue += updated
            total = queue.size
        }
    }

    private fun ask() {
        val review = queue.getOrNull(index)
        val start = review?.let { runCatching { Position.fromFen(it.fen) }.getOrNull() }
        if (review == null || start == null || !start.isLegal(review.best)) {
            if (review != null) {
                // A damaged review (unreadable position or move): it goes.
                profiles.removeReview(review)
                index++
                return ask()
            }
            current = null
            answer = null
            stage = DrillStage.DONE
            return
        }
        current = review
        position = start
        answer = null
        number = index + 1
        total = queue.size
        stage = DrillStage.ASKING
    }

    override fun onCleared() {
        job?.cancel()
    }

    companion object {
        /** Time a right answer stays on the board before the next position. */
        const val RIGHT_DELAY_MS = 900L
    }
}
