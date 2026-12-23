package app.notchess.core.coach

import kotlin.math.roundToInt

/** What the player did on one day. */
data class DayActivity(
    /** Day, as days since 1970-01-01 (LocalDate.toEpochDay). */
    val day: Long,
    val stages: Int = 0,
    val puzzles: Int = 0,
    val games: Int = 0,
    val ratedGames: Int = 0,
    val reviews: Int = 0,
) {
    val isActive: Boolean get() = stages + puzzles + games + reviews > 0

    /** "day:stages,puzzles,games,rated,reviews", the inverse of [decode]. */
    fun encode(): String = "$day:$stages,$puzzles,$games,$ratedGames,$reviews"

    companion object {
        fun decode(text: String): DayActivity? = runCatching {
            val (day, rest) = text.trim().split(':')
            val n = rest.split(',').map { it.toInt() }
            DayActivity(day.toLong(), n[0], n[1], n[2], n[3], n[4])
        }.getOrNull()
    }
}

/** The kinds of task of the day, in the order they are shown. */
enum class TaskKind { STAGE, REVIEWS, PUZZLES, GAME }

/** One task of the day and how much of it is done. */
data class DailyTask(val kind: TaskKind, val target: Int, val done: Int) {
    val isDone: Boolean get() = done >= target
}

/** How much the plan asks for today, fixed at the first look of the day. */
data class DailyTargets(val stages: Int, val reviews: Int, val puzzles: Int, val games: Int) {
    fun encode(): String = "$stages,$reviews,$puzzles,$games"

    companion object {
        fun decode(text: String?): DailyTargets? = runCatching {
            val n = text!!.split(',').map { it.toInt() }
            DailyTargets(n[0], n[1], n[2], n[3])
        }.getOrNull()
    }
}

/** Today's plan: a few tasks, never a wall. */
data class DailyPlan(val tasks: List<DailyTask>) {
    val doneCount: Int get() = tasks.count { it.isDone }
    val isComplete: Boolean get() = tasks.isNotEmpty() && tasks.all { it.isDone }

    fun task(kind: TaskKind): DailyTask? = tasks.firstOrNull { it.kind == kind }
}

/**
 * The daily plan: the next stage, the mistakes due, some puzzles and a rated game.
 *
 * Its size follows the coach's pace strategy, which the player never sees: a little
 * more than what the player has been doing lately, more when they are active and their
 * results are good, and only a little more when they are slow or struggling. It is
 * never a wall of tasks: each kind has a cap, lower for an occasional player.
 */
object DailyPlanner {
    /** Days of history looked at. */
    const val WINDOW_DAYS = 14

    /** Days kept in the saved history: more than a year of them, for the streak. */
    const val KEEP_DAYS = 400

    const val MAX_STAGES = 3
    const val MAX_PUZZLES = 25
    const val MAX_REVIEWS = 15
    const val MAX_GAMES = 3

    /** For a new player, or one back after a long break. */
    val STARTER = DailyTargets(stages = 1, reviews = 3, puzzles = 5, games = 1)

    /**
     * Targets for [today] from the [history] (past days) and the player's recent
     * results: [momentum] and [winStreak] of games and puzzles (see [Rating]).
     */
    fun targets(
        today: Long,
        history: List<DayActivity>,
        reviewsDue: Int,
        hasNextStage: Boolean,
        gameRating: Rating = Rating(),
        puzzleRating: Rating = Rating(),
    ): DailyTargets {
        val recent = history.filter { it.day in (today - WINDOW_DAYS) until today && it.isActive }
        val lastWeek = recent.count { it.day >= today - 7 }
        val base = if (recent.isEmpty()) {
            STARTER
        } else {
            val days = recent.size.toDouble()
            // A little more than an average active day…
            val thriving = gameRating.momentum > 0.05 || gameRating.winStreak >= 2 ||
                puzzleRating.momentum > 0.05 || puzzleRating.winStreak >= 3
            val struggling = gameRating.momentum < -0.1 && puzzleRating.momentum <= 0.0
            val active = lastWeek >= 4
            // …and more when the player is active and winning, less extra when they struggle.
            val factor = when {
                struggling -> 1.1
                thriving && active -> 1.5
                thriving || active -> 1.3
                else -> 1.2
            }
            fun more(average: Double, minimum: Int, extra: Int = 0): Int = maxOf(minimum, (average * factor).roundToInt() + extra)
            DailyTargets(
                stages = more(recent.sumOf { it.stages } / days, 1),
                reviews = more(recent.sumOf { it.reviews } / days, 3, extra = 1),
                puzzles = more(recent.sumOf { it.puzzles } / days, 5, extra = 1),
                games = if (thriving && active) more(recent.sumOf { it.ratedGames } / days, 1) else 1,
            )
        }
        // An occasional player gets a short plan.
        val occasional = lastWeek < 3
        return DailyTargets(
            stages = if (hasNextStage) base.stages.coerceIn(1, if (occasional) 1 else MAX_STAGES) else 0,
            reviews = minOf(reviewsDue, base.reviews.coerceAtMost(if (occasional) 5 else MAX_REVIEWS)),
            puzzles = base.puzzles.coerceIn(3, if (occasional) 10 else MAX_PUZZLES),
            games = base.games.coerceIn(1, if (occasional) 1 else MAX_GAMES),
        )
    }

    /** The plan: [targets] and what is already done [today]. */
    fun plan(targets: DailyTargets, today: DayActivity): DailyPlan = DailyPlan(
        buildList {
            if (targets.stages > 0) add(DailyTask(TaskKind.STAGE, targets.stages, today.stages))
            if (targets.reviews > 0) add(DailyTask(TaskKind.REVIEWS, targets.reviews, today.reviews))
            if (targets.puzzles > 0) add(DailyTask(TaskKind.PUZZLES, targets.puzzles, today.puzzles))
            if (targets.games > 0) add(DailyTask(TaskKind.GAME, targets.games, today.ratedGames))
        },
    )
}
