package app.notchess.ui.report

import app.notchess.core.Move
import app.notchess.core.coach.Score
import app.notchess.core.play.GameSummary
import app.notchess.core.play.ReviewItem
import app.notchess.core.play.SessionState
import app.notchess.core.review.GameRecord
import app.notchess.core.review.MoveNote
import app.notchess.core.review.ReviewDrill
import app.notchess.ui.StoredReview

/**
 * Notes, while a game is played, what its report will need and the session does not
 * keep: the evaluation after each judged move and the best moves the coach found.
 */
class GameRecorder {
    private val seenJudged = HashSet<Int>()
    private val evals = HashMap<Int, Score>()
    private val bests = HashMap<Int, Move>()
    private val bestByPosition = HashMap<String, Move>()

    /** A new game, or a game resumed: what it already holds was judged before. */
    fun reset(state: SessionState) {
        seenJudged.clear()
        evals.clear()
        bests.clear()
        bestByPosition.clear()
        seenJudged += state.judged.keys
    }

    /** Every new state of the game. */
    fun observe(state: SessionState) {
        val size = state.moves.size
        // Moves taken back: what was noted about them no longer applies.
        seenJudged.removeAll { it >= size }
        evals.keys.removeAll { it >= size }
        bests.keys.removeAll { it >= size }
        // A move shows up judged with the evaluation after it.
        val fresh = state.judged.keys.filter { seenJudged.add(it) }
        fresh.maxOrNull()?.let { ply -> state.evaluation?.let { evals[ply] = it } }
        val feedback = state.feedback
        if (feedback != null && feedback.ply < size && state.moves[feedback.ply].move == feedback.judgement.played) {
            feedback.bestMove?.takeIf { it != feedback.judgement.played }?.let { bests[feedback.ply] = it }
            // The evaluation before the player's move is the one after the opponent's.
            if (feedback.ply > 0) evals.putIfAbsent(feedback.ply - 1, feedback.scoreBefore)
        }
    }

    /** A mistake sent to the reviews: its best move. */
    fun onReview(item: ReviewItem) {
        bestByPosition[ReviewDrill.positionKey(item.fen)] = item.best
    }

    /** The finished game, as the history keeps it. */
    fun record(state: SessionState, summary: GameSummary, finishedAt: Long, reviews: List<StoredReview> = emptyList()): GameRecord {
        val notes = HashMap<Int, MoveNote>()
        for ((ply, played) in state.moves.withIndex()) {
            val judged = state.judged[ply]
            val key by lazy { ReviewDrill.positionKey(played.before.toFen()) }
            val best = (
                bests[ply] ?: if (judged?.quality?.isError == true) {
                    bestByPosition[key] ?: reviews.firstOrNull { it.key == key }?.best
                } else {
                    null
                }
                )?.takeIf { it != played.move && played.before.isLegal(it) }
            val eval = evals[ply]
            if (judged == null && eval == null && best == null) continue
            notes[ply] = MoveNote(judged?.quality, judged?.accuracy, eval, best)
        }
        return GameRecord(
            finishedAt = finishedAt,
            playerSide = state.config.playerSide,
            opponentElo = state.config.opponentElo,
            result = summary.result,
            moves = state.moves.map { it.move },
            startFen = state.config.startFen,
            accuracy = summary.accuracy,
            rated = summary.rated,
            notes = notes,
        )
    }
}
