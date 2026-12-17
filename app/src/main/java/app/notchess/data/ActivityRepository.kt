package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.coach.DailyPlan
import app.notchess.core.coach.DailyPlanner
import app.notchess.core.coach.DailyTargets
import app.notchess.core.coach.DayActivity
import app.notchess.core.coach.Rating
import app.notchess.ui.PlayerProfile
import java.time.LocalDate

/**
 * What the player did today and on the last days, for the daily plan. Counted from the
 * profile's counters (stages, games, mistakes due) against their value at the start of
 * the day, and from the puzzles solved today; saved in a [KeyValueStore] under its own keys.
 */
class ActivityRepository(
    private val store: KeyValueStore,
    private val today: () -> LocalDate = LocalDate::now,
) {
    /** Today's activity (Compose state). */
    var day by mutableStateOf(load())
        private set

    /** Today's targets, fixed at the first look of the day. */
    var targets by mutableStateOf(DailyTargets.decode(store.get(KEY_TARGETS)))
        private set

    /** Past days, oldest first. */
    val history: List<DayActivity>
        get() = store.get(KEY_HISTORY).orEmpty().split(' ').mapNotNull(DayActivity::decode)

    /**
     * Brings today's activity up to date with the [profile] and the puzzles solved today;
     * on a new day, files the previous one and fixes the new day's targets.
     */
    fun sync(profile: PlayerProfile, puzzlesToday: Int, puzzleRating: Rating) {
        val date = today().toEpochDay()
        var base = Base.decode(store.get(KEY_BASE))
        if (store.get(KEY_DAY)?.toLongOrNull() != date || base == null) {
            val previous = day
            if (previous.isActive && previous.day != date) {
                val kept = (history.filter { it.day != previous.day } + previous).takeLast(DailyPlanner.KEEP_DAYS)
                store.put(KEY_HISTORY, kept.joinToString(" ") { it.encode() })
            }
            base = Base(profile.progress.completed.size, profile.gamesPlayed, profile.ratedGames, profile.reviewsDue)
            store.put(KEY_DAY, date.toString())
            store.put(KEY_BASE, base.encode())
            store.put(KEY_EXTRA_REVIEWS, null)
            day = DayActivity(date)
            val fixed = DailyPlanner.targets(
                today = date,
                history = history,
                reviewsDue = profile.reviewsDue,
                hasNextStage = profile.progress.currentStage != null,
                gameRating = profile.rating,
                puzzleRating = puzzleRating,
            )
            targets = fixed
            store.put(KEY_TARGETS, fixed.encode())
        }
        val extraReviews = store.get(KEY_EXTRA_REVIEWS)?.toIntOrNull() ?: 0
        val updated = DayActivity(
            day = date,
            stages = (profile.progress.completed.size - base.stages).coerceAtLeast(0),
            puzzles = maxOf(day.puzzles, puzzlesToday),
            games = (profile.gamesPlayed - base.games).coerceAtLeast(0),
            ratedGames = (profile.ratedGames - base.ratedGames).coerceAtLeast(0),
            // Mistakes due that went away today, and those replayed in review stages.
            reviews = maxOf(day.reviews, (base.reviewsDue - profile.reviewsDue).coerceAtLeast(0) + extraReviews),
        )
        if (updated != day) {
            day = updated
            store.put(KEY_TODAY, updated.encode())
        }
    }

    /** Mistakes replayed in a review stage (they stay in the player's reviews). */
    fun recordReviews(count: Int) {
        if (count <= 0) return
        val extra = (store.get(KEY_EXTRA_REVIEWS)?.toIntOrNull() ?: 0) + count
        store.put(KEY_EXTRA_REVIEWS, extra.toString())
        day = day.copy(reviews = day.reviews + count)
        store.put(KEY_TODAY, day.encode())
    }

    /** Today's plan; empty until the first [sync]. */
    fun plan(): DailyPlan = targets?.let { DailyPlanner.plan(it, day) } ?: DailyPlan(emptyList())

    private fun load(): DayActivity {
        val date = today().toEpochDay()
        return DayActivity.decode(store.get(KEY_TODAY).orEmpty()) ?: DayActivity(date)
    }

    /** The profile's counters at the start of the day. */
    private data class Base(val stages: Int, val games: Int, val ratedGames: Int, val reviewsDue: Int) {
        fun encode() = "$stages,$games,$ratedGames,$reviewsDue"

        companion object {
            fun decode(text: String?): Base? = runCatching {
                val n = text!!.split(',').map { it.toInt() }
                Base(n[0], n[1], n[2], n[3])
            }.getOrNull()
        }
    }

    companion object {
        private const val KEY_DAY = "activity_day"
        private const val KEY_BASE = "activity_base"
        private const val KEY_TODAY = "activity_today"
        private const val KEY_HISTORY = "activity_history"
        private const val KEY_TARGETS = "activity_targets"
        private const val KEY_EXTRA_REVIEWS = "activity_reviews"
    }
}
