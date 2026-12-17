package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Position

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
