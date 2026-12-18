package app.notchess.core.review

import app.notchess.core.Side
import app.notchess.core.coach.Elo
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * The rating a side played at in one game, from its accuracy, as chess sites show it in
 * their reports, on the same scale as the player's Elo.
 *
 * The app's opponent levels, whose strength was measured on Stockfish's scale
 * (EngineLadder), played each other: 306 games, analysed as the report analyses them
 * (tools/calibrate_game_rating.py). Each knot below is a level and the median accuracy of
 * its games, smoothed with the levels next to it and made to rise with the strength; a
 * game's rating is the strength whose typical game has its accuracy, read between the
 * knots on the log of the gap to 100 %. One game says little (half of the games land
 * within about 360 Elo of their level): the rating is rounded to 50 and only given for
 * games long enough.
 */
object GameRating {
    /** Fewer moves than this for a side: no rating, too little to go on. */
    const val MIN_MOVES = 10

    /** Typical accuracy of each measured level (accuracy, Elo), rising. */
    private val KNOTS = listOf(
        64.1 to 354, 67.4 to 429, 68.8 to 559, 72.6 to 640, 73.2 to 720, 75.7 to 769,
        78.3 to 877, 80.7 to 980, 81.7 to 1023, 83.5 to 1099, 85.2 to 1157, 86.1 to 1289,
        86.8 to 1320, 87.7 to 1460, 88.8 to 1600, 89.8 to 1750, 90.3 to 1900, 91.0 to 2050,
        91.3 to 2200, 92.2 to 2350, 92.6 to 2500, 93.6 to 2700, 94.5 to 2803, 96.0 to 2908,
        96.9 to 3121, 98.0 to 3219, 98.2 to 3315,
    )

    /** Beyond the measured levels, the curve goes on along the slope of this many spans at its end. */
    private const val REACH = 4

    /** Above this accuracy the curve no longer tells levels apart. */
    private const val TOP_ACCURACY = 99.5

    private val gaps = KNOTS.map { (accuracy, _) -> ln(100.0 - accuracy) }

    /** The rating for an [accuracy] over [moves] moves; null when unknown or too short. */
    fun of(accuracy: Double?, moves: Int): Int? {
        if (accuracy == null || moves < MIN_MOVES) return null
        val gap = ln(100.0 - accuracy.coerceIn(0.0, TOP_ACCURACY))
        val (from, to) = when {
            gap >= gaps.first() -> 0 to REACH
            gap <= gaps.last() -> gaps.lastIndex - REACH to gaps.lastIndex
            else -> (0 until gaps.lastIndex).first { gaps[it] >= gap && gap >= gaps[it + 1] }.let { it to it + 1 }
        }
        val t = (gap - gaps[from]) / (gaps[to] - gaps[from])
        val rating = KNOTS[from].second + t * (KNOTS[to].second - KNOTS[from].second)
        return ((rating / 50.0).roundToInt() * 50).coerceIn(Elo.MIN, Elo.MAX)
    }

    /** [side]'s rating in [record], once analysed. */
    fun of(record: GameRecord, side: Side): Int? {
        if (!record.analysed) return null
        val moves = record.moves.indices.count { record.sideOf(it) == side }
        return of(record.accuracyOf(side), moves)
    }
}
