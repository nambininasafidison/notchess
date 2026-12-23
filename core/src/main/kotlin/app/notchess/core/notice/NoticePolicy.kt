package app.notchess.core.notice

import app.notchess.core.coach.DailyPlan
import app.notchess.core.coach.DayActivity
import app.notchess.core.coach.Streak
import app.notchess.core.course.CourseProgress
import app.notchess.core.course.History

/** What the notifications know of the player. */
data class NoticeFacts(
    /** Today, as days since 1970-01-01. */
    val today: Long,
    /** The days the player trained, today's included, in any order. */
    val days: List<DayActivity>,
    /** Today's plan, null while the player has not opened the app today. */
    val plan: DailyPlan?,
    val progress: CourseProgress,
    val reviewsDue: Int,
    val elo: Int,
    /** The rating has settled. */
    val settled: Boolean,
    /** Stockfish's strength in the next game. */
    val opponentElo: Int,
    /** The player's score in their last game against Stockfish, null before the first. */
    val lastScore: Double?,
    /** The champion whose chapter comes next, null once all are read. */
    val champion: History.Champion?,
) {
    /** Monday is 1, Sunday 7: 1970-01-01 was a Thursday. */
    val weekday: Int get() = (today + 3).mod(7) + 1

    val streak: Int get() = Streak.length(days, today)

    val trainedToday: Boolean get() = days.any { it.day == today && it.isActive }

    /** Days since the player last trained, null for a player who never did. */
    val daysAway: Int? get() = days.filter { it.isActive && it.day <= today }.maxOfOrNull { it.day }?.let { (today - it).toInt() }
}

/**
 * When a notification is worth it. It never nags: two a day at most, none for what is
 * already done, a goal every other day at most, and less and less of them for a player
 * who stays away, until none.
 */
object NoticePolicy {
    const val MAX_A_DAY = 2

    /** Days between two goals. */
    const val GOAL_EVERY = 2

    /** Days away after which the app says a word; then it stays silent. */
    val COMEBACK_DAYS = listOf(3, 7, 14, 30)

    /** The daily reminder stops for a player away this long. */
    const val DAILY_UNTIL = 7

    /** A streak worth keeping. */
    const val STREAK_FROM = 2

    /** The kinds shown at the hour the player chose. */
    val AT_MAIN_HOUR = setOf(NoticeKind.DAILY, NoticeKind.REVIEWS, NoticeKind.WEEK)

    private const val EVENING_HOUR = 20
    private const val SUNDAY = 7
    private const val REVIEWS_WORTH = 3

    /** The hours the phone wakes the app at, for the [kinds] turned on and the player's [mainHour]. */
    fun hours(kinds: Set<NoticeKind>, mainHour: Int): Map<NoticeSlot, Int> = buildMap {
        if (kinds.isEmpty()) return@buildMap
        // The words for a player who comes back use it too.
        put(NoticeSlot.MAIN, mainHour)
        if (NoticeKind.GOALS in kinds) put(NoticeSlot.SPARE, if (mainHour in 8..14) 18 else 12)
        if (NoticeKind.STREAK in kinds && !isEvening(mainHour)) put(NoticeSlot.EVENING, EVENING_HOUR)
    }

    /** The player's hour is late enough for the last call. */
    private fun isEvening(mainHour: Int) = mainHour in EVENING_HOUR - 1..23

    /** What to show at [slot], null for nothing. */
    fun choose(slot: NoticeSlot, kinds: Set<NoticeKind>, mainHour: Int, facts: NoticeFacts, log: NoticeLog): Notice? {
        if (log.day == facts.today && log.count >= MAX_A_DAY) return null
        // Nobody to call back yet: the welcome is still to come.
        val away = facts.daysAway ?: return null
        return when (slot) {
            NoticeSlot.SPARE -> goal(kinds, facts, log, away)
            NoticeSlot.EVENING -> streak(kinds, facts)
            NoticeSlot.MAIN -> when {
                away >= COMEBACK_DAYS.first() -> when {
                    NoticeKind.GOALS in kinds && away in COMEBACK_DAYS -> NoticeWords.comeback(facts, away)
                    NoticeKind.DAILY in kinds && away <= DAILY_UNTIL -> NoticeWords.daily(facts, log.picture)
                    else -> null
                }
                NoticeKind.WEEK in kinds && facts.weekday == SUNDAY && facts.daysThisWeek > 0 -> NoticeWords.week(facts)
                else -> (if (isEvening(mainHour)) streak(kinds, facts) else null) ?: training(kinds, facts, log)
            }
        }
    }

    private fun training(kinds: Set<NoticeKind>, facts: NoticeFacts, log: NoticeLog): Notice? {
        if (facts.plan?.isComplete == true) return null
        val daily = NoticeKind.DAILY in kinds
        val reviews = when {
            NoticeKind.REVIEWS !in kinds || facts.days.any { it.day == facts.today && it.reviews > 0 } -> false
            !daily -> facts.reviewsDue > 0
            // The two take turns.
            else -> facts.reviewsDue >= REVIEWS_WORTH && facts.today % 2 == 0L
        }
        return when {
            reviews -> NoticeWords.reviews(facts)
            daily -> NoticeWords.daily(facts, log.picture)
            else -> null
        }
    }

    private fun streak(kinds: Set<NoticeKind>, facts: NoticeFacts): Notice? =
        if (NoticeKind.STREAK in kinds && !facts.trainedToday && facts.streak >= STREAK_FROM) NoticeWords.streak(facts) else null

    private fun goal(kinds: Set<NoticeKind>, facts: NoticeFacts, log: NoticeLog, away: Int): Notice? {
        if (NoticeKind.GOALS !in kinds || facts.trainedToday || away >= COMEBACK_DAYS.first()) return null
        if (facts.today - log.goalDay < GOAL_EVERY) return null
        // A streak to keep has its own call tonight.
        if (NoticeKind.STREAK in kinds && facts.streak >= STREAK_FROM) return null
        return NoticeWords.goal(facts, log.picture)
    }
}

/** The days trained since Monday. */
internal val NoticeFacts.daysThisWeek: Int get() = days.count { it.isActive && it.day in (today - weekday + 1)..today }
