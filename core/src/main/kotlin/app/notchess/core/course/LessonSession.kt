package app.notchess.core.course

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side

/** Where the player is in the current step of a lesson. */
enum class StepPhase {
    /** A position to look at ([LessonStep.Show]): Continue. */
    WATCH,

    /** The player has to move. */
    PLAY,

    /** Play-out: the engine has to move. */
    ENGINE,

    /** A move off the repertoire line: the app checks whether it is sound ([LessonSession.resolveOffBook]). */
    CHECKING,

    /** Wrong move: the board stays, the hint shows, the player tries again. */
    WRONG,

    /** A sound move, but not the repertoire's: the player plays the repertoire move. */
    OFF_BOOK,

    /** The step failed (out of moves, play-out lost): Retry. */
    FAILED,

    /** The step is done: Continue. */
    DONE,
}

/** What happened after a move in a lesson. */
sealed interface LessonAnswer {
    /** Right move of a line; the opponent answered [reply] (already on the board). */
    data class Right(val move: Move, val reply: Move) : LessonAnswer

    /** The step is done with this move. */
    data class Solved(val move: Move) : LessonAnswer

    /** Wrong move: not played, one more mistake. */
    data class Wrong(val move: Move) : LessonAnswer

    /** A move off the repertoire line, to be judged by the app. */
    data class OffBook(val move: Move, val expected: Move) : LessonAnswer

    /** Collect: a move that gives check, not allowed. */
    data class Refused(val move: Move) : LessonAnswer

    /** Collect: a move played; [star] if it took one. */
    data class Collected(val move: Move, val star: Boolean) : LessonAnswer

    /** Play-out: a move played, the game goes on. */
    data class Played(val move: Move) : LessonAnswer

    /** The step failed with this move (no moves left, play-out lost). */
    data class Failed(val move: Move?) : LessonAnswer

    /** Not the moment to move. */
    data object Ignored : LessonAnswer
}

/**
 * One lesson, step by step: the position, who may move, and the checks of each kind
 * of step. Wrong moves are not played: the player tries again, and they count as
 * mistakes. Nothing here blocks the player: every step can be retried, and a move
 * to find can be shown ([showSolution]).
 */
class LessonSession(val lesson: Lesson) {
    val steps: List<LessonStep> get() = lesson.steps

    /** Index of the current step. */
    var index: Int = 0
        private set

    val step: LessonStep get() = steps[index]

    var phase: StepPhase = StepPhase.WATCH
        private set

    var position: Position = Position.START
        private set

    var lastMove: Move? = null
        private set

    /** Wrong moves over the whole lesson. */
    var mistakes: Int = 0
        private set

    /** Wrong moves in the current step. */
    var stepMistakes: Int = 0
        private set

    /** The hint was asked for in the current step. */
    var hinted: Boolean = false
        private set

    /** The last wrong or off-book move, until the next move. */
    var rejectedMove: Move? = null
        private set

    /** Find the move: index in the line of the player's next move. */
    var ply: Int = 0
        private set

    /** Collect: stars still on the board. */
    var stars: Set<Int> = emptySet()
        private set

    /** Collect: moves left. */
    var movesLeft: Int = 0
        private set

    /** The play-out of the current step, if it is one. */
    var playOut: PlayOutGame? = null
        private set

    /** The last step is done. */
    val isFinished: Boolean get() = index == steps.lastIndex && phase == StepPhase.DONE

    /** The side the player moves in this step. */
    val playerSide: Side get() = Position.fromFen(step.fen).sideToMove

    /** The side the board lets move now, null when no move is expected. */
    val movableSide: Side?
        get() = when (phase) {
            StepPhase.PLAY, StepPhase.WRONG, StepPhase.OFF_BOOK -> playerSide
            else -> null
        }

    /** Find the move: the line's next move for the player. */
    val expected: Move?
        get() = (step as? LessonStep.FindMove)?.line?.getOrNull(ply)?.let(Move::fromUci)

    init {
        require(steps.isNotEmpty()) { "a lesson needs at least one step" }
        enter(0)
    }

    /** Plays the player's move. */
    fun play(move: Move): LessonAnswer {
        if (movableSide == null || !position.isLegal(move)) return LessonAnswer.Ignored
        rejectedMove = null
        return when (val s = step) {
            is LessonStep.Show -> LessonAnswer.Ignored
            is LessonStep.FindMove -> playLine(s, move)
            is LessonStep.Collect -> collect(move)
            is LessonStep.PlayOut -> playOutMove(move)
        }
    }

    /** Play-out: the engine's move. */
    fun playEngine(move: Move): LessonAnswer {
        val game = playOut ?: return LessonAnswer.Ignored
        if (phase != StepPhase.ENGINE || game.isPlayerTurn || !game.position.isLegal(move)) return LessonAnswer.Ignored
        val reason = game.play(move)
        position = game.position
        lastMove = move
        return afterPlayOut(move, reason)
    }

    /** The app's verdict on an off-book move: sound (OFF_BOOK, no mistake) or not (WRONG). */
    fun resolveOffBook(sound: Boolean) {
        if (phase != StepPhase.CHECKING) return
        if (sound) {
            phase = StepPhase.OFF_BOOK
        } else {
            mistakes++
            stepMistakes++
            phase = StepPhase.WRONG
        }
    }

    /** The hint: the square of the piece to move (find the move only). */
    fun hint(): Int? {
        val move = expected ?: return null
        hinted = true
        return move.from
    }

    /**
     * Find the move: plays the expected move for the player (it counts as a mistake if
     * none was made yet), as if they had found it.
     */
    fun showSolution(): LessonAnswer {
        val s = step as? LessonStep.FindMove ?: return LessonAnswer.Ignored
        val move = expected ?: return LessonAnswer.Ignored
        if (movableSide == null) return LessonAnswer.Ignored
        if (stepMistakes == 0) {
            mistakes++
            stepMistakes++
        }
        rejectedMove = null
        return advanceLine(s, move)
    }

    /** After a wrong move: back to the move to find. After a failure: the step from the start. */
    fun retry() {
        when (phase) {
            StepPhase.WRONG, StepPhase.OFF_BOOK -> {
                rejectedMove = null
                phase = StepPhase.PLAY
            }
            StepPhase.FAILED -> {
                val keepMistakes = stepMistakes
                enter(index)
                stepMistakes = keepMistakes
            }
            else -> Unit
        }
    }

    /** Play-out: the player gives up (then Retry). */
    fun resign() {
        val game = playOut ?: return
        if (game.isOver) return
        game.resign()
        fail()
    }

    /** Continue: to the next step. False if there is none (or the step is not done). */
    fun next(): Boolean {
        if (phase != StepPhase.DONE && phase != StepPhase.WATCH) return false
        if (index >= steps.lastIndex) {
            phase = StepPhase.DONE
            return false
        }
        enter(index + 1)
        return true
    }

    // --- Find the move ---

    private fun playLine(s: LessonStep.FindMove, move: Move): LessonAnswer {
        val expected = checkNotNull(expected)
        val mates = position.play(move).isCheckmate
        val alsoGood = ply == 0 && move.uci in s.alsoAccepted
        if (alsoGood) {
            position = position.play(move)
            lastMove = move
            return solved(move)
        }
        if (move == expected || mates) return advanceLine(s, move)
        if (s.repertoire) {
            rejectedMove = move
            phase = StepPhase.CHECKING
            return LessonAnswer.OffBook(move, expected)
        }
        rejectedMove = move
        mistakes++
        stepMistakes++
        phase = StepPhase.WRONG
        return LessonAnswer.Wrong(move)
    }

    private fun advanceLine(s: LessonStep.FindMove, move: Move): LessonAnswer {
        position = position.play(move)
        lastMove = move
        ply++
        if (position.isCheckmate || ply >= s.line.size) return solved(move)
        val reply = Move.fromUci(s.line[ply])
        if (!position.isLegal(reply)) return solved(move)
        position = position.play(reply)
        lastMove = reply
        ply++
        if (ply >= s.line.size) return solved(move)
        phase = StepPhase.PLAY
        return LessonAnswer.Right(move, reply)
    }

    private fun solved(move: Move): LessonAnswer {
        phase = StepPhase.DONE
        return LessonAnswer.Solved(move)
    }

    // --- Collect ---

    private fun collect(move: Move): LessonAnswer {
        val after = position.play(move)
        if (after.inCheck) {
            rejectedMove = move
            return LessonAnswer.Refused(move)
        }
        val star = move.to in stars
        stars = stars - move.to
        movesLeft--
        lastMove = move
        position = after.passTurn()
        return when {
            stars.isEmpty() -> solved(move)
            movesLeft <= 0 || position.legalMoves.none { !position.play(it).inCheck } -> {
                fail()
                LessonAnswer.Failed(move)
            }
            else -> {
                phase = StepPhase.PLAY
                LessonAnswer.Collected(move, star)
            }
        }
    }

    // --- Play-out ---

    private fun playOutMove(move: Move): LessonAnswer {
        val game = playOut ?: return LessonAnswer.Ignored
        if (!game.isPlayerTurn) return LessonAnswer.Ignored
        val reason = game.play(move)
        position = game.position
        lastMove = move
        return afterPlayOut(move, reason)
    }

    private fun afterPlayOut(move: Move, reason: PlayOutReason?): LessonAnswer {
        val game = checkNotNull(playOut)
        return when {
            reason == null -> {
                phase = if (game.isPlayerTurn) StepPhase.PLAY else StepPhase.ENGINE
                LessonAnswer.Played(move)
            }
            reason.success -> solved(move)
            else -> {
                fail()
                LessonAnswer.Failed(move)
            }
        }
    }

    private fun fail() {
        mistakes++
        stepMistakes++
        phase = StepPhase.FAILED
    }

    // --- Steps ---

    private fun enter(i: Int) {
        index = i
        val s = steps[i]
        position = Position.fromFen(s.fen)
        lastMove = null
        rejectedMove = null
        stepMistakes = 0
        hinted = false
        ply = 0
        stars = emptySet()
        movesLeft = 0
        playOut = null
        phase = when (s) {
            is LessonStep.Show -> StepPhase.WATCH
            is LessonStep.FindMove -> StepPhase.PLAY
            is LessonStep.Collect -> {
                stars = s.targets.map(app.notchess.core.Squares::parse).toSet()
                movesLeft = s.maxMoves
                StepPhase.PLAY
            }
            is LessonStep.PlayOut -> {
                val game = PlayOutGame(s)
                playOut = game
                if (game.isPlayerTurn) StepPhase.PLAY else StepPhase.ENGINE
            }
        }
    }
}
