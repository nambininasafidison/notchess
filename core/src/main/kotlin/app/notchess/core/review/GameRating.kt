package app.notchess.core.review

import app.notchess.core.Side
import app.notchess.core.coach.Elo
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.Score
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * What a side's play in an analysed game says of its strength. Over its judged moves:
 * its accuracy, the centipawns it lost on average, how often it blundered, erred, was
 * inaccurate or found the best move; and around them, how its opponent played, the
 * result and the length of the game.
 */
data class RatingSigns(
    val accuracy: Double,
    /** Average centipawn loss per move (a move counts at most [GameRating.MAX_LOSS]). */
    val centipawnLoss: Double,
    /** Shares of the moves played out of the book: blunders, mistakes (and misses), inaccuracies. */
    val blunders: Double,
    val mistakes: Double,
    val inaccuracies: Double,
    /** Share of the moves out of the book that were the best one (brilliant and great included). */
    val topMoves: Double,
    val opponentAccuracy: Double,
    /** 1 won, 0.5 drawn, 0 lost. */
    val score: Double,
    /** Judged moves of the side. */
    val moves: Int,
) {
    /**
     * The inputs of the rating's models, in their order (the fit of
     * tools/calibrate_game_rating.py reads them as they are written here).
     */
    fun inputs(): DoubleArray = doubleArrayOf(
        ln(100.5 - accuracy),
        ln(10.0 + centipawnLoss),
        blunders,
        mistakes,
        inaccuracies,
        topMoves,
        ln(100.5 - opponentAccuracy),
        score - 0.5,
        ln(moves.toDouble()),
    )
}

/**
 * The rating a side played at in one game, as chess sites show it in their reports, on
 * the same scale as the player's Elo. It is computed with the analysis, from several
 * signs of the side's play ([RatingSigns]) and, when known, the opponent's rating: the
 * same accuracy is worth more against a stronger opponent, and the result against them
 * counts too. The side's own rating plays no part: the rating is this game's.
 *
 * The app's opponent levels, whose strength was measured on Stockfish's scale
 * (EngineLadder), played each other, near and far apart in strength, and the games were
 * analysed as the report analyses them (tools/calibrate_game_rating.py). A linear model
 * of the signs was fitted on the levels' strength; its output is then read back on the
 * levels' scale, so that a level's typical game gets that level's rating.
 */
object GameRating {
    /** Fewer judged moves than this for a side: no rating, too little to go on. */
    const val MIN_MOVES = 10

    /** The most centipawns one move can lose in the average (a lost piece is lost once). */
    const val MAX_LOSS = 1000

    /**
     * A fitted model: the inputs' weights (intercept first) and the knots that read its
     * output on the levels' scale (output, Elo), rising.
     */
    class Model(private val weights: DoubleArray, private val knots: List<Pair<Double, Int>>) {
        fun rate(inputs: DoubleArray): Double {
            require(inputs.size == weights.size - 1)
            val output = weights[0] + inputs.indices.sumOf { weights[it + 1] * inputs[it] }
            // Beyond the measured levels, the curve goes on along the slope of a few spans at its end.
            val (from, to) = when {
                output <= knots.first().first -> 0 to REACH
                output >= knots.last().first -> knots.lastIndex - REACH to knots.lastIndex
                else -> (0 until knots.lastIndex).first { output <= knots[it + 1].first }.let { it to it + 1 }
            }
            val (x0, y0) = knots[from]
            val (x1, y1) = knots[to]
            return y0 + (output - x0) / (x1 - x0) * (y1 - y0)
        }

        private companion object {
            const val REACH = 4
        }
    }

    /** From the side's play alone. */
    private val PLAY = Model(PLAY_WEIGHTS, PLAY_KNOTS)

    /** From the side's play and the opponent's rating (one more input, the rating in thousands). */
    private val AGAINST = Model(AGAINST_WEIGHTS, AGAINST_KNOTS)

    /** [side]'s rating in [record], once analysed; null for too short a game. */
    fun of(record: GameRecord, side: Side): Int? {
        if (!record.analysed) return null
        val signs = signs(record, side) ?: return null
        return of(signs, record.ratingOf(side.opposite))
    }

    /** The rating for [signs], against an opponent rated [opponentRating] when known. */
    fun of(signs: RatingSigns, opponentRating: Int?): Int? {
        if (signs.moves < MIN_MOVES) return null
        val rating = if (opponentRating != null) {
            AGAINST.rate(signs.inputs() + opponentRating / 1000.0)
        } else {
            PLAY.rate(signs.inputs())
        }
        return ((rating / 50.0).roundToInt() * 50).coerceIn(Elo.MIN, Elo.MAX)
    }

    /** What [side]'s judged moves in [record] say; null if it has none or its opponent none. */
    fun signs(record: GameRecord, side: Side): RatingSigns? {
        val accuracy = record.accuracyOf(side) ?: return null
        val opponentAccuracy = record.accuracyOf(side.opposite) ?: return null
        val judged = record.notes.entries
            .filter { (ply, note) -> ply < record.moves.size && record.sideOf(ply) == side && note.accuracy != null }
        if (judged.isEmpty()) return null
        val played = judged.filter { it.value.quality != MoveQuality.BOOK }
        fun share(vararg qualities: MoveQuality) =
            if (played.isEmpty()) 0.0 else played.count { it.value.quality in qualities }.toDouble() / played.size
        // The loss of a move: the evaluation before it (after the previous move) minus after it, for its mover.
        val losses = judged.mapNotNull { (ply, note) ->
            val before = record.notes[ply - 1]?.eval ?: return@mapNotNull null
            val after = note.eval ?: return@mapNotNull null
            val mine = side == record.playerSide
            (centipawns(before, mine) - centipawns(after, mine)).coerceIn(0, MAX_LOSS)
        }
        return RatingSigns(
            accuracy = accuracy,
            centipawnLoss = if (losses.isEmpty()) 0.0 else losses.average(),
            blunders = share(MoveQuality.BLUNDER),
            mistakes = share(MoveQuality.MISTAKE, MoveQuality.MISS),
            inaccuracies = share(MoveQuality.INACCURACY),
            topMoves = share(MoveQuality.BEST, MoveQuality.GREAT, MoveQuality.BRILLIANT),
            opponentAccuracy = opponentAccuracy,
            score = record.result.scoreFor(side),
            moves = judged.size,
        )
    }

    /** A stored evaluation (the player's view) in centipawns for the mover; a mate counts [MAX_LOSS]. */
    private fun centipawns(score: Score, playerView: Boolean): Int {
        val value = when (score) {
            is Score.Centipawns -> score.value.coerceIn(-MAX_LOSS, MAX_LOSS)
            is Score.Mate -> if (score.moves > 0) MAX_LOSS else -MAX_LOSS
        }
        return if (playerView) value else -value
    }
}
