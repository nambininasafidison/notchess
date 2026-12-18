package app.notchess.core.course

import app.notchess.core.LocalizedText
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.course.lessons.world10Lessons
import app.notchess.core.course.lessons.world11Lessons
import app.notchess.core.course.lessons.world12Lessons
import app.notchess.core.course.lessons.world13Lessons
import app.notchess.core.course.lessons.world14Lessons
import app.notchess.core.course.lessons.world15Lessons
import app.notchess.core.course.lessons.world16Lessons
import app.notchess.core.course.lessons.world17Lessons
import app.notchess.core.course.lessons.world18Lessons
import app.notchess.core.course.lessons.world19Lessons
import app.notchess.core.course.lessons.world20Lessons
import app.notchess.core.course.lessons.world1Lessons
import app.notchess.core.course.lessons.world2Lessons
import app.notchess.core.course.lessons.world3Lessons
import app.notchess.core.course.lessons.world4Lessons
import app.notchess.core.course.lessons.world5Lessons
import app.notchess.core.course.lessons.world6Lessons
import app.notchess.core.course.lessons.world7Lessons
import app.notchess.core.course.lessons.world8Lessons
import app.notchess.core.course.lessons.world9Lessons

/**
 * One step of a guided lesson, always on a board: the coach shows, the player plays.
 * Squares are named ("e4"), moves are UCI ("e2e4", "e7e8q").
 */
sealed interface LessonStep {
    /** Position of the step (FEN). */
    val fen: String

    /** A position to look at, with one short line of text. The player taps Continue. */
    data class Show(
        override val fen: String,
        val text: LocalizedText,
        /** Arrows to draw, as "e2e4". */
        val arrows: List<String> = emptyList(),
        /** Squares to highlight. */
        val highlights: List<String> = emptyList(),
    ) : LessonStep

    /**
     * Find the move. The player plays the moves of [line] at even indices; the
     * opponent's replies (odd indices) are played by the app.
     */
    data class FindMove(
        override val fen: String,
        val prompt: LocalizedText,
        val line: List<String>,
        /** Shown once the line is found: why it works. */
        val explanation: LocalizedText,
        /** Shown after a wrong try. */
        val hint: LocalizedText? = null,
        /** Other first moves just as good (they end the step successfully too). */
        val alsoAccepted: List<String> = emptyList(),
        /**
         * An opening line to learn by heart: only the line's moves count (another good
         * move is answered with the repertoire move), and they need only be sound, not
         * the single best.
         */
        val repertoire: Boolean = false,
    ) : LessonStep

    /**
     * For beginners: move your pieces to take every star in at most [maxMoves] moves.
     * The other side does not move (its pieces stand still); moves that give check
     * are not allowed.
     */
    data class Collect(
        override val fen: String,
        val prompt: LocalizedText,
        val targets: List<String>,
        val maxMoves: Int,
    ) : LessonStep

    /** Play the position out against Stockfish until the [goal] is reached. */
    data class PlayOut(
        override val fen: String,
        val prompt: LocalizedText,
        val goal: PlayGoal,
        /** Strength of the defence. */
        val engineElo: Int = 1500,
        /** Moves allowed (for [PlayGoal.DRAW]: moves to survive without losing). */
        val maxMoves: Int = 50,
    ) : LessonStep
}

/** What a [LessonStep.PlayOut] asks for. */
enum class PlayGoal {
    /** Checkmate the engine. */
    MATE,

    /** Promote a pawn (and keep it). */
    PROMOTE,

    /** Do not lose: a draw, or [LessonStep.PlayOut.maxMoves] moves survived. */
    DRAW,
}

/** The content of a lesson stage (or of an authored practice stage). */
data class Lesson(val stageId: String, val steps: List<LessonStep>)

/** Every authored lesson, by stage id. */
object Lessons {
    val all: List<Lesson> by lazy {
        world1Lessons + world2Lessons + world3Lessons + world4Lessons + world5Lessons +
            world6Lessons + world7Lessons + world8Lessons + world9Lessons + world10Lessons +
            world11Lessons + world12Lessons + world13Lessons + world14Lessons + world15Lessons +
            world16Lessons + world17Lessons + world18Lessons + world19Lessons + world20Lessons
    }

    private val byStage: Map<String, Lesson> by lazy { (all + History.lessons).associateBy { it.stageId } }

    /** The lesson of a journey stage or of a History chapter. */
    fun forStage(stageId: String): Lesson? = byStage[stageId]

    /** Practice stages that are authored (play-outs) instead of drawn from the puzzle pack. */
    val authoredPractice: Set<String> = setOf("w02-02", "w02-04", "w02-06")
}

/**
 * The same position with the other side to move (en passant cleared): the "pass"
 * used by [LessonStep.Collect], where the other side never moves.
 */
fun Position.passTurn(): Position {
    val fields = toFen().split(' ').toMutableList()
    fields[1] = if (sideToMove == Side.WHITE) "b" else "w"
    fields[3] = "-"
    return Position.fromFen(fields.joinToString(" "))
}
