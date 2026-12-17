package app.notchess.core.review

import kotlin.math.roundToLong

/** The player's last answer on a review. */
enum class ReviewResult { RIGHT, WRONG }

/** Where a review stands for the player: to do now, to do later, or done for good. */
enum class ReviewStatus { DUE, UPCOMING, LEARNED }

/**
 * Where a review stands in the Leitner schedule. Box 0 comes back the same day; each
 * right answer moves it to the next box, which comes back later; after the last box
 * the position is learned: it leaves the due list but stays in the history.
 */
data class ReviewSchedule(
    val box: Int = 0,
    /** When the position comes back (epoch milliseconds). */
    val dueAt: Long,
    val lastResult: ReviewResult? = null,
    val lastReviewedAt: Long? = null,
    /** Answers given so far. */
    val answers: Int = 0,
    /** Misses since the review was created: wrong answers, or the same mistake again in a game. */
    val lapses: Int = 0,
) {
    val isLearned: Boolean get() = box >= SpacedRepetition.LEARNED_BOX

    fun isDue(now: Long): Boolean = !isLearned && dueAt <= now

    fun status(now: Long): ReviewStatus = when {
        isLearned -> ReviewStatus.LEARNED
        dueAt <= now -> ReviewStatus.DUE
        else -> ReviewStatus.UPCOMING
    }
}

/**
 * Leitner schedule of the reviews, deterministic: the time is always passed in.
 *
 * The pace is the coach's invisible strategy: a player who reviews a lot and well gets
 * longer intervals (the positions come back less often), one who struggles sees them
 * sooner. It is never shown; the screens only say "due today" or "learned".
 */
object SpacedRepetition {
    const val DAY_MS: Long = 24L * 60 * 60 * 1000

    /** Days before a position in each box comes back: box 0 the same day. */
    val INTERVAL_DAYS: List<Int> = listOf(0, 1, 3, 7, 16, 35)

    /** A right answer in the last box makes the position learned. */
    val LEARNED_BOX: Int = INTERVAL_DAYS.size

    /**
     * A position due "in n days" comes back a few hours early, so that a review done in
     * the evening is ready the next morning.
     */
    const val EARLY_MS: Long = 6L * 60 * 60 * 1000

    /** Recent answers that set the pace. */
    const val PACE_WINDOW = 20

    /** Below this many recent answers, the pace stays neutral. */
    const val PACE_MIN_ANSWERS = 5

    const val PACE_MAX = 1.5
    const val PACE_MIN = 0.8

    /** A new review: due right away. */
    fun new(now: Long): ReviewSchedule = ReviewSchedule(box = 0, dueAt = now)

    /**
     * The schedule after an answer: right → next box, wrong → back to the first box
     * (due again the same day). [pace] stretches the intervals (see [pace]).
     */
    fun answer(schedule: ReviewSchedule, correct: Boolean, now: Long, pace: Double = 1.0): ReviewSchedule {
        val box = if (correct) (schedule.box + 1).coerceAtMost(LEARNED_BOX) else 0
        return schedule.copy(
            box = box,
            dueAt = if (box >= LEARNED_BOX) Long.MAX_VALUE else now + intervalMs(box, pace),
            lastResult = if (correct) ReviewResult.RIGHT else ReviewResult.WRONG,
            lastReviewedAt = now,
            answers = schedule.answers + 1,
            lapses = schedule.lapses + if (correct) 0 else 1,
        )
    }

    /** The same mistake made again in a game: back to the first box, due now. */
    fun relapse(schedule: ReviewSchedule, now: Long): ReviewSchedule = schedule.copy(
        box = 0,
        dueAt = now,
        lapses = schedule.lapses + 1,
    )

    /** Delay before a position in [box] comes back, at the given [pace]. */
    fun intervalMs(box: Int, pace: Double = 1.0): Long {
        val days = INTERVAL_DAYS.getOrElse(box) { INTERVAL_DAYS.last() }
        if (days == 0) return 0L
        // Whole days, at least one: the pace never brings a position back the same day.
        val paced = (days * pace.coerceIn(PACE_MIN, PACE_MAX)).roundToLong().coerceAtLeast(1L)
        return paced * DAY_MS - EARLY_MS
    }

    /**
     * Pace from the player's recent answers (true = right), the latest last. Many right
     * answers stretch the intervals up to [PACE_MAX]; a run of misses shrinks them.
     */
    fun pace(recentAnswers: List<Boolean>): Double {
        val recent = recentAnswers.takeLast(PACE_WINDOW)
        if (recent.size < PACE_MIN_ANSWERS) return 1.0
        val rate = recent.count { it }.toDouble() / recent.size
        val volume = recent.size.toDouble() / PACE_WINDOW
        return when {
            rate >= 0.75 -> 1.0 + (PACE_MAX - 1.0) * ((rate - 0.75) / 0.25) * volume
            rate < 0.5 -> PACE_MIN
            else -> 1.0
        }
    }

    /**
     * Keeps at most [max] items: learned ones are dropped first, then the oldest.
     * The order of the kept items does not change.
     */
    fun <T> trim(items: List<T>, max: Int, schedule: (T) -> ReviewSchedule, createdAt: (T) -> Long): List<T> {
        val excess = items.size - max
        if (excess <= 0) return items
        val dropped = items.indices
            .sortedWith(compareBy<Int>({ if (schedule(items[it]).isLearned) 0 else 1 }, { createdAt(items[it]) }))
            .take(excess)
            .toSet()
        return items.filterIndexed { i, _ -> i !in dropped }
    }
}
