package app.chesscoach.core.puzzle

import app.chesscoach.core.Move
import app.chesscoach.core.Position

/** What happened after the player's move. */
sealed interface PuzzleAnswer {
    /** Right move; the opponent answered with [reply]. */
    data class Correct(val move: Move, val reply: Move) : PuzzleAnswer

    /** Right move, and the puzzle is solved. */
    data class Solved(val move: Move) : PuzzleAnswer

    /** Wrong move: the board stays where it was, [expected] was the move to find. */
    data class Wrong(val move: Move, val expected: Move) : PuzzleAnswer
}

/**
 * Solving one puzzle. Any checkmate is accepted, as on Lichess. A wrong move does
 * not end the puzzle: the player can try again or ask for the solution, but the
 * puzzle then counts as failed.
 */
class PuzzleSession(val puzzle: Puzzle) {
    var position: Position = puzzle.start
        private set

    var lastMove: Move? = puzzle.setupMove
        private set

    /** Index in [Puzzle.solution] of the next move to find. */
    var step: Int = 0
        private set

    /** A wrong move was played, or the solution was shown. */
    var failed: Boolean = false
        private set

    /** The player asked for a hint: the puzzle no longer counts for the rating. */
    var hinted: Boolean = false
        private set

    val isSolved: Boolean get() = step >= puzzle.solution.size

    /** The move the player has to find now. */
    val expected: Move? get() = puzzle.solution.getOrNull(step)

    /**
     * The result for the puzzle rating: 0 as soon as the puzzle is failed, 1 when it
     * is solved cleanly, null while it is still open or when a hint was used.
     */
    val ratedScore: Double?
        get() = when {
            hinted -> null
            failed -> 0.0
            isSolved -> 1.0
            else -> null
        }

    fun play(move: Move): PuzzleAnswer {
        val expected = checkNotNull(expected) { "the puzzle is already solved" }
        require(position.isLegal(move)) { "illegal move ${move.uci}" }
        val next = position.play(move)
        if (move != expected && !next.isCheckmate) {
            failed = true
            return PuzzleAnswer.Wrong(move, expected)
        }
        position = next
        lastMove = move
        step++
        if (next.isCheckmate || isSolved) {
            step = puzzle.solution.size
            return PuzzleAnswer.Solved(move)
        }
        val reply = puzzle.solution[step]
        position = position.play(reply)
        lastMove = reply
        step++
        return PuzzleAnswer.Correct(move, reply)
    }

    /** Plays the expected move for the player; the puzzle counts as failed. */
    fun showSolution(): PuzzleAnswer {
        failed = true
        return play(checkNotNull(expected))
    }

    /** The piece to move, as a hint. */
    fun hint(): Int? {
        if (!failed) hinted = true
        return expected?.from
    }
}
