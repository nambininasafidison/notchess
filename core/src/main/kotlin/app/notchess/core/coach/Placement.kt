package app.notchess.core.coach

import kotlin.math.roundToInt

/**
 * The placement test: a few puzzles whose difficulty follows the answers (a search
 * with shrinking steps on puzzle rating), to start the player at their real level instead of 800.
 */
class PlacementTest(
    start: Int = START,
    /** Number of puzzles. */
    val length: Int = LENGTH,
) {
    /** Current estimate of the player's puzzle rating: the next puzzle's difficulty. */
    var estimate: Int = start
        private set

    /** Puzzles answered so far. */
    var answered: Int = 0
        private set

    val isDone: Boolean get() = answered >= length

    /** Records the answer to the puzzle rated about [estimate]. */
    fun record(solved: Boolean) {
        if (isDone) return
        val step = STEPS[(answered * STEPS.size / length).coerceAtMost(STEPS.size - 1)]
        estimate = (estimate + if (solved) step else -step).coerceIn(MIN, MAX)
        answered++
    }

    /** The result once [isDone] (usable before, as a rough guess). */
    fun result(): Placement = Placement.fromPuzzleRating(estimate)

    companion object {
        const val START = 1300
        const val LENGTH = 8
        /**
         * How far each answer moves the estimate: wide jumps first, so a 2500 player
         * gets there from 1300 in 8 puzzles, then finer and finer.
         */
        private val STEPS = intArrayOf(500, 350, 250, 175, 125, 100, 75, 50)
        const val MIN = 400
        const val MAX = 2900
    }
}

/** Where a player starts: puzzle rating and game rating. */
data class Placement(val puzzleRating: Int, val gameElo: Int) {
    companion object {
        /**
         * Puzzle ratings run higher than game ratings against an engine at the same
         * level; the game rating starts a little lower, then follows the results.
         */
        fun fromPuzzleRating(rating: Int): Placement {
            val game = (((rating - 250) / 25.0).roundToInt() * 25).coerceIn(400, 2600)
            return Placement(rating, game)
        }

        /** A level chosen by the player instead of taking the test. */
        fun forLevel(level: SelfAssessedLevel): Placement = when (level) {
            SelfAssessedLevel.NEW -> Placement(puzzleRating = 600, gameElo = 400)
            SelfAssessedLevel.KNOWS_RULES -> Placement(puzzleRating = 1000, gameElo = 800)
            SelfAssessedLevel.CLUB -> Placement(puzzleRating = 1650, gameElo = 1400)
            SelfAssessedLevel.STRONG -> Placement(puzzleRating = 2150, gameElo = 1900)
        }
    }
}

/** Levels a player can pick on the first launch. */
enum class SelfAssessedLevel { NEW, KNOWS_RULES, CLUB, STRONG }
