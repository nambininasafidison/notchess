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
}

/** A tactics session: one puzzle after the other, a notch above the player's level. */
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

    /** Theme to train, null for every theme. */
    var theme by mutableStateOf<String?>(null)
        private set

    private var session: PuzzleSession? = null
    private var recorded = false

    /** Positions of this puzzle already sent to the reviews. */
    private val reviewed = HashSet<String>()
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
        if (stage != PuzzleStage.SOLVING && stage != PuzzleStage.WRONG) return
        val before = s.position
        wrongMove = null
        when (val answer = s.play(move)) {
            is PuzzleAnswer.Wrong -> {
                sounds.play(Sound.WRONG)
                wrongMove = answer.move
                stage = PuzzleStage.WRONG
                fail(before, answer.move, answer.expected)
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
            if (session?.hinted != true) ratingChange = puzzles.record(current, 0.0)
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
    }
}
