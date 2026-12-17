package app.notchess.core.course

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.puzzle.PuzzleAnswer
import app.notchess.core.puzzle.PuzzleSession

/**
 * One position of a practice or review set: a puzzle from the pack, or one of the
 * player's own mistakes (find the best move). Same answers as a [PuzzleSession].
 */
interface DrillPosition {
    val position: Position
    val lastMove: Move?
    val playerSide: Side
    val expected: Move?
    val isSolved: Boolean

    /** A wrong move was played or the solution shown. */
    val failed: Boolean

    fun play(move: Move): PuzzleAnswer

    fun showSolution(): PuzzleAnswer

    /** The square of the piece to move. */
    fun hint(): Int?
}

/** A pack puzzle as a [DrillPosition]. */
class PuzzleDrill(val session: PuzzleSession) : DrillPosition {
    override val position: Position get() = session.position
    override val lastMove: Move? get() = session.lastMove
    override val playerSide: Side get() = session.puzzle.playerSide
    override val expected: Move? get() = session.expected
    override val isSolved: Boolean get() = session.isSolved
    override val failed: Boolean get() = session.failed
    override fun play(move: Move): PuzzleAnswer = session.play(move)
    override fun showSolution(): PuzzleAnswer = session.showSolution()
    override fun hint(): Int? = session.hint()
}

/**
 * One of the player's mistakes: from [fen], find [best] (any mate is accepted too).
 * A wrong move is not played: the player tries again.
 */
class MistakeDrill(val fen: String, val best: Move) : DrillPosition {
    override var position: Position = Position.fromFen(fen)
        private set
    override var lastMove: Move? = null
        private set
    override val playerSide: Side = position.sideToMove
    override var isSolved: Boolean = false
        private set
    override var failed: Boolean = false
        private set
    override val expected: Move? get() = if (isSolved) null else best

    override fun play(move: Move): PuzzleAnswer {
        check(!isSolved) { "already solved" }
        require(position.isLegal(move)) { "illegal move ${move.uci}" }
        val next = position.play(move)
        if (move != best && !next.isCheckmate) {
            failed = true
            return PuzzleAnswer.Wrong(move, best)
        }
        position = next
        lastMove = move
        isSolved = true
        return PuzzleAnswer.Solved(move)
    }

    override fun showSolution(): PuzzleAnswer {
        failed = true
        return play(best)
    }

    override fun hint(): Int? = if (isSolved) null else best.from

    companion object {
        /** Null if the stored mistake is unreadable or its move illegal. */
        fun of(fen: String, best: Move): MistakeDrill? =
            runCatching { MistakeDrill(fen, best) }.getOrNull()?.takeIf { it.position.isLegal(best) }
    }
}

/**
 * Score of a practice or review set: [goal] positions to solve. A position counts once
 * solved, even after misses (it can be retried as often as needed); one whose solution
 * was shown does not count and is replaced by another, so the set never blocks.
 */
data class DrillScore(
    val goal: Int,
    val solved: Int = 0,
    /** Solved at the first try. */
    val clean: Int = 0,
    /** Solutions shown, positions replaced. */
    val replaced: Int = 0,
) {
    val isComplete: Boolean get() = solved >= goal

    fun onSolved(firstTry: Boolean): DrillScore = copy(solved = solved + 1, clean = clean + if (firstTry) 1 else 0)

    fun onReplaced(): DrillScore = copy(replaced = replaced + 1)
}
