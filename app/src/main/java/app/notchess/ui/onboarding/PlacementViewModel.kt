package app.notchess.ui.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.audio.Sound
import app.notchess.core.coach.Placement
import app.notchess.core.coach.PlacementTest
import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleAnswer
import app.notchess.core.puzzle.PuzzleSession
import app.notchess.data.PuzzleRepository
import app.notchess.data.SoundPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Where the placement test stands. */
enum class PlacementStage { LOADING, UNAVAILABLE, SOLVING, REPLYING, RIGHT, WRONG, DONE }

/**
 * The placement test: [PlacementTest.LENGTH] puzzles from the pack, each one harder
 * after a success and easier after a miss. One try per puzzle, no hints.
 */
class PlacementViewModel(
    private val puzzles: PuzzleRepository,
    private val sounds: SoundPlayer = SoundPlayer.SILENT,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val test = PlacementTest()
    private val seen = HashSet<String>()
    private var session: PuzzleSession? = null

    var stage by mutableStateOf(PlacementStage.LOADING)
        private set
    var puzzle by mutableStateOf<Puzzle?>(null)
        private set
    var position by mutableStateOf(Position.START)
        private set
    var lastMove by mutableStateOf<Move?>(null)
        private set

    /** The move that was expected, shown after a miss. */
    var expected by mutableStateOf<Move?>(null)
        private set

    /** Puzzles done, for the progress bar. */
    var answered by mutableStateOf(0)
        private set

    val total: Int get() = test.length

    val result: Placement get() = test.result()

    init {
        next()
    }

    private fun next() {
        viewModelScope.launch {
            if (test.isDone) {
                stage = PlacementStage.DONE
                return@launch
            }
            stage = PlacementStage.LOADING
            val pack = puzzles.library()
            val picked = pack?.pick(test.estimate, exclude = seen, random = random)
            if (picked == null) {
                stage = PlacementStage.UNAVAILABLE
                return@launch
            }
            seen += picked.id
            val s = PuzzleSession(picked)
            session = s
            puzzle = picked
            expected = null
            position = picked.setup
            lastMove = null
            stage = PlacementStage.REPLYING
            delay(SETUP_DELAY_MS)
            position = s.position
            lastMove = s.lastMove
            s.lastMove?.let { sounds.play(Sound.forMove(picked.setup, it)) }
            stage = PlacementStage.SOLVING
        }
    }

    fun play(move: Move) {
        val s = session ?: return
        if (stage != PlacementStage.SOLVING) return
        val before = s.position
        when (val answer = s.play(move)) {
            is PuzzleAnswer.Wrong -> {
                expected = answer.expected
                lastMove = move
                position = before
                answer(solved = false)
            }
            is PuzzleAnswer.Correct -> {
                position = before.play(move)
                lastMove = move
                sounds.play(Sound.forMove(before, move))
                stage = PlacementStage.REPLYING
                viewModelScope.launch {
                    delay(REPLY_DELAY_MS)
                    val afterMove = position
                    position = s.position
                    sounds.play(Sound.forMove(afterMove, answer.reply))
                    lastMove = answer.reply
                    stage = PlacementStage.SOLVING
                }
            }
            is PuzzleAnswer.Solved -> {
                position = s.position
                lastMove = move
                answer(solved = true)
            }
        }
    }

    /** Skips a puzzle the player cannot solve: counts as a miss. */
    fun giveUp() {
        val s = session ?: return
        if (stage != PlacementStage.SOLVING) return
        expected = s.expected
        answer(solved = false)
    }

    private fun answer(solved: Boolean) {
        sounds.play(if (solved) Sound.SUCCESS else Sound.WRONG)
        // Placement puzzles do not come back in the tactics tab.
        puzzle?.let { puzzles.markSeen(it, solved = false) }
        test.record(solved)
        answered = test.answered
        stage = if (solved) PlacementStage.RIGHT else PlacementStage.WRONG
        viewModelScope.launch {
            delay(RESULT_DELAY_MS)
            next()
        }
    }

    private companion object {
        const val SETUP_DELAY_MS = 600L
        const val REPLY_DELAY_MS = 450L
        const val RESULT_DELAY_MS = 900L
    }
}
