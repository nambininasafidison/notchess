package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.coach.Score

/** Rules of the review drill: the player has to find the best move in a position. */
object ReviewDrill {
    /**
     * True if [played] answers the review: the best move, or any other move that
     * checkmates at once (every mate in one is as good as the best move).
     */
    fun isRight(position: Position, best: Move, played: Move): Boolean {
        if (played == best) return true
        return position.isLegal(played) && position.play(played).isCheckmate
    }

    /**
     * True if a move that is not the expected one is just as good: the mover's winning
     * chances after it ([tried], the mover's point of view) are within [AS_GOOD_MARGIN]
     * points of those of the position with the best move ([best]).
     */
    fun isAsGood(best: Score, tried: Score): Boolean = best.winPercent() - tried.winPercent() <= AS_GOOD_MARGIN

    /** Winning chances (percentage points) a move may give away and still count as the best. */
    const val AS_GOOD_MARGIN = 2.0

    /** Tries the player has on a mistake before the answer is shown. */
    const val MAX_TRIES = 3

    /**
     * The same position, whatever the move counters: the first four FEN fields
     * (pieces, side to move, castling, en passant). Two reviews of the same key are
     * the same question.
     */
    fun positionKey(fen: String): String = fen.trim().split(' ').filter { it.isNotEmpty() }.take(4).joinToString(" ")

    /**
     * Order of a drill over the due positions: the longest overdue first, then the
     * oldest mistakes.
     */
    fun <T> order(items: List<T>, schedule: (T) -> ReviewSchedule, createdAt: (T) -> Long): List<T> =
        items.sortedWith(compareBy<T>({ schedule(it).dueAt }, { createdAt(it) }))
}
