package app.notchess.ui.lesson

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.audio.Sound
import app.notchess.core.coach.MoveQuality
import app.notchess.core.course.Curriculum
import app.notchess.core.course.DrillPosition
import app.notchess.core.course.DrillScore
import app.notchess.core.course.MistakeDrill
import app.notchess.core.course.PracticeSet
import app.notchess.core.course.PracticeSets
import app.notchess.core.course.PuzzleDrill
import app.notchess.core.course.Stage
import app.notchess.core.course.StageKind
import app.notchess.core.play.ReviewItem
import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleAnswer
import app.notchess.core.puzzle.PuzzleSession
import app.notchess.data.ActivityRepository
import app.notchess.data.EloChange
import app.notchess.data.ProfileRepository
import app.notchess.data.PuzzleRepository
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the player is in a practice or review set. */
enum class DrillStage {
    /** The next position is loading. */
    LOADING,

    /** No puzzle pack in this build. */
    UNAVAILABLE,

    /** The player has to find the next move. */
    SOLVING,

    /** The opponent is moving. */
    REPLYING,

    /** Wrong move: try again or see the solution. */
    WRONG,

    /** This position is over. */
    SOLVED,

    /** The whole set is done: the stage is cleared. */
    CLEARED,

    /** A test ended below its mark: the stage is to be tried again. */
    FAILED,
}

/** One position of the set: a pack puzzle, or one of the player's mistakes. */
sealed interface DrillItem {
    val drill: DrillPosition

    data class FromPack(val puzzle: Puzzle, override val drill: PuzzleDrill) : DrillItem

    /** [played] was the player's move in their game. */
    data class FromMistake(val fen: String, val played: Move?, override val drill: MistakeDrill) : DrillItem
}

/**
 * A practice stage (puzzles of its themes), a world's test (its themes mixed, at the
 * world's level) or a review stage (the player's own mistakes, completed with puzzles of
 * the world's themes), played like the Tactics tab. Positions are retried as often as
 * needed and a position whose solution is shown is replaced by another; which positions
 * count is the stage's [DrillScore] rule. Pack puzzles count for the puzzle rating.
 */
class DrillViewModel(
    private val puzzles: PuzzleRepository,
    private val profiles: ProfileRepository,
    private val activity: ActivityRepository? = null,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    stage: Stage,
) : ViewModel() {
    var stage by mutableStateOf(stage)
        private set
    var state by mutableStateOf(DrillStage.LOADING)
        private set
    var item by mutableStateOf<DrillItem?>(null)
        private set
    var position by mutableStateOf(Position.START)
        private set
    var lastMove by mutableStateOf<Move?>(null)
        private set
    var wrongMove by mutableStateOf<Move?>(null)
        private set
    var hintSquare by mutableStateOf<Int?>(null)
        private set
    var score by mutableStateOf(Curriculum.drillScore(stage))
        private set
    var ratingChange by mutableStateOf<EloChange?>(null)
        private set

    /** The solution of the current position was shown: it does not count. */
    var solutionShown by mutableStateOf(false)
        private set

    /** Right moves found in the current position. */
    var found by mutableStateOf(0)
        private set

    /** A hint was taken in the current position: it is no longer a first try. */
    private var hinted = false

    private var set: PracticeSet = setFor(stage)
    private val mistakes = ArrayDeque<DrillItem.FromMistake>()
    private val used = HashSet<String>()
    private var recorded = false
    private var job: Job? = null

    init {
        puzzles.seedFrom(profiles.profile.elo)
        start()
    }

    /** Opens [newStage] from the start, unless it is the set already in progress. */
    fun open(newStage: Stage) {
        if (newStage.id == stage.id && state != DrillStage.CLEARED && state != DrillStage.FAILED) return
        stage = newStage
        set = setFor(newStage)
        start()
    }

    private fun start() {
        job?.cancel()
        score = Curriculum.drillScore(stage)
        used.clear()
        mistakes.clear()
        if (stage.kind == StageKind.REVIEW) {
            // The latest mistakes first; only the position, the best move and the move played are read.
            for (review in profiles.profile.reviews.asReversed()) {
                if (mistakes.size >= stage.steps) break
                val drill = MistakeDrill.of(review.fen, review.best) ?: continue
                if (mistakes.any { it.fen == review.fen }) continue
                mistakes += DrillItem.FromMistake(review.fen, review.played, drill)
            }
        }
        item = null
        loadNext()
    }

    /** The next position, or the end of the set. */
    fun next() {
        if (state != DrillStage.SOLVED) return
        (item as? DrillItem.FromPack)?.let { puzzles.markSeen(it.puzzle, solved = !solutionShown) }
        loadNext()
    }

    private fun loadNext() {
        job?.cancel()
        resetItem()
        if (score.isComplete) {
            if (score.isPassed) clear() else fail()
            return
        }
        val mistake = mistakes.removeFirstOrNull()
        if (mistake != null) {
            item = mistake
            position = mistake.drill.position
            lastMove = null
            state = DrillStage.SOLVING
            return
        }
        job = viewModelScope.launch {
            state = DrillStage.LOADING
            val puzzle = if (stage.kind == StageKind.MASTERY) {
                puzzles.nextFor(set, exclude = used, target = set.testTarget)
            } else {
                puzzles.nextFor(set, exclude = used)
            }
            if (puzzle == null) {
                state = DrillStage.UNAVAILABLE
                return@launch
            }
            used += puzzle.id
            val drill = PuzzleDrill(PuzzleSession(puzzle))
            item = DrillItem.FromPack(puzzle, drill)
            // The opponent's setup move is shown being played.
            position = puzzle.setup
            lastMove = null
            state = DrillStage.REPLYING
            delay(SETUP_DELAY_MS)
            position = drill.position
            lastMove = drill.lastMove
            sounds.play(Sound.forMove(puzzle.setup, puzzle.setupMove))
            state = DrillStage.SOLVING
        }
    }

    fun play(move: Move) {
        val current = item ?: return
        if (state != DrillStage.SOLVING && state != DrillStage.WRONG) return
        val drill = current.drill
        val before = drill.position
        if (!before.isLegal(move)) return
        wrongMove = null
        when (val answer = drill.play(move)) {
            is PuzzleAnswer.Wrong -> {
                sounds.play(Sound.WRONG)
                wrongMove = answer.move
                state = DrillStage.WRONG
                miss(current, before, answer.move, answer.expected)
            }
            is PuzzleAnswer.Correct -> {
                hintSquare = null
                found++
                sounds.play(Sound.CORRECT)
                reply(drill, before, move, answer.reply)
            }
            is PuzzleAnswer.Solved -> {
                hintSquare = null
                found++
                position = drill.position
                lastMove = move
                solved(current)
            }
        }
    }

    fun hint() {
        val current = item ?: return
        if (state != DrillStage.SOLVING && state != DrillStage.WRONG) return
        hintSquare = current.drill.hint()
        if (hintSquare != null) hinted = true
    }

    /** Plays the next move of the solution; the position will be replaced by another. */
    fun showSolution() {
        val current = item ?: return
        if (state != DrillStage.SOLVING && state != DrillStage.WRONG) return
        val drill = current.drill
        val before = drill.position
        val expected = drill.expected ?: return
        if (!recorded) miss(current, before, null, expected)
        solutionShown = true
        wrongMove = null
        hintSquare = null
        when (val answer = drill.showSolution()) {
            is PuzzleAnswer.Correct -> {
                sounds.play(Sound.forMove(before, expected))
                reply(drill, before, expected, answer.reply)
            }
            is PuzzleAnswer.Solved -> {
                position = drill.position
                lastMove = expected
                sounds.play(Sound.forMove(before, expected))
                solved(current)
            }
            is PuzzleAnswer.Wrong -> Unit
        }
    }

    fun retry() {
        if (state == DrillStage.WRONG) {
            wrongMove = null
            state = DrillStage.SOLVING
        }
    }

    /** Without a puzzle pack, the stage can't be played: it is cleared so the journey goes on. */
    fun skip() {
        if (state == DrillStage.UNAVAILABLE) clear()
    }

    private fun reply(drill: DrillPosition, before: Position, move: Move, reply: Move) {
        val afterMove = before.play(move)
        position = afterMove
        lastMove = move
        state = DrillStage.REPLYING
        job = viewModelScope.launch {
            delay(REPLY_DELAY_MS)
            position = drill.position
            lastMove = reply
            sounds.play(Sound.forMove(afterMove, reply))
            state = DrillStage.SOLVING
        }
    }

    private fun miss(current: DrillItem, before: Position, played: Move?, expected: Move) {
        if (!recorded) {
            recorded = true
            if (current is DrillItem.FromPack && !(current.drill.session.hinted)) {
                ratingChange = puzzles.record(current.puzzle, 0.0)
            }
        }
        // A puzzle missed joins the player's reviews, as in the Tactics tab.
        if (played != null && current is DrillItem.FromPack) {
            profiles.addReview(ReviewItem(before.toFen(), played, expected, MoveQuality.MISTAKE))
        }
    }

    private fun solved(current: DrillItem) {
        if (current is DrillItem.FromPack && !recorded) {
            recorded = true
            current.drill.session.ratedScore?.let { ratingChange = puzzles.record(current.puzzle, it) }
        }
        if (solutionShown) {
            score = score.onReplaced()
        } else {
            score = score.onSolved(firstTry = !current.drill.failed && !hinted)
            if (current is DrillItem.FromMistake) activity?.recordReviews(1)
            sounds.play(Sound.CORRECT)
            // Cleared now, even if the player leaves before the end screen.
            if (score.isComplete && score.isPassed) profiles.completeStage(stage)
        }
        state = DrillStage.SOLVED
    }

    /** Tries a failed test again, from its first position. */
    fun restart() {
        if (state == DrillStage.FAILED) start()
    }

    private fun fail() {
        state = DrillStage.FAILED
    }

    private fun clear() {
        state = DrillStage.CLEARED
        profiles.completeStage(stage)
        sounds.play(Sound.SUCCESS)
    }

    private fun resetItem() {
        recorded = false
        hinted = false
        solutionShown = false
        found = 0
        wrongMove = null
        hintSquare = null
        ratingChange = null
    }

    /** The player's side in the current position. */
    val playerSide: Side get() = item?.drill?.playerSide ?: Side.WHITE

    private fun setFor(stage: Stage): PracticeSet =
        PracticeSets.forStage(stage.id) ?: PracticeSets.forWorld(Curriculum.worldOf(stage))

    override fun onCleared() {
        job?.cancel()
    }

    companion object {
        const val SETUP_DELAY_MS = 600L
        const val REPLY_DELAY_MS = 450L
    }
}
