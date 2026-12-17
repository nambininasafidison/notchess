package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.coach.Rating
import app.notchess.core.course.PracticeSet
import app.notchess.core.course.PracticeSets
import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleLibrary
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

/**
 * Tactics: the puzzle pack (loaded once, lazily), the player's puzzle rating and
 * the puzzles already seen, saved in a [KeyValueStore].
 */
class PuzzleRepository(
    private val store: KeyValueStore,
    private val loadPack: suspend () -> PuzzleLibrary?,
    private val today: () -> LocalDate = LocalDate::now,
    private val random: Random = Random.Default,
) {
    /** Puzzle rating; starts from the game rating the first time tactics are opened. */
    var rating by mutableStateOf(loadRating())
        private set

    /** Puzzles solved today, for the daily plan. */
    var solvedToday by mutableStateOf(loadToday())
        private set

    private val seen = ArrayDeque(store.get(KEY_SEEN).orEmpty().split(' ').filter { it.isNotBlank() })
    private val loadLock = Mutex()
    private var library: PuzzleLibrary? = null

    val hasRating: Boolean get() = store.get(KEY_ELO) != null

    /** The pack, read on first use; null if the app was built without it. */
    suspend fun library(): PuzzleLibrary? = loadLock.withLock {
        library ?: loadPack()?.also { library = it }
    }

    /** Starts the puzzle rating from [gameElo] if tactics were never played. */
    fun seedFrom(gameElo: Int) {
        if (hasRating) return
        update(Rating(elo = gameElo))
    }

    /** Sets the puzzle rating found by the placement test (before any rated puzzle). */
    fun applyPlacement(puzzleRating: Int) {
        if (rating.ratedGames > 0) return
        update(Rating(elo = puzzleRating))
    }

    /** The next puzzle: a notch above the player's level, not seen recently. */
    suspend fun next(theme: String? = null): Puzzle? {
        val pack = library() ?: return null
        return pack.pick(rating.nextOpponent, exclude = seen.toHashSet(), theme = theme, random = random)
    }

    /**
     * A puzzle for a practice or review set: [set]'s themes, around the player's next
     * level kept in the set's band, not seen recently nor in [exclude].
     */
    suspend fun nextFor(set: PracticeSet, exclude: Set<String> = emptySet()): Puzzle? {
        val pack = library() ?: return null
        return PracticeSets.pick(pack, set, set.target(rating.nextOpponent), exclude + seen, random)
    }

    /** Records a rated result (1 solved, 0 failed) and returns the rating change. */
    fun record(puzzle: Puzzle, score: Double): EloChange {
        val before = rating
        update(rating.after(puzzle.rating, score))
        return EloChange(before.elo, rating.elo, rated = true)
    }

    fun markSeen(puzzle: Puzzle, solved: Boolean) {
        seen.remove(puzzle.id)
        seen.addLast(puzzle.id)
        while (seen.size > MAX_SEEN) seen.removeFirst()
        store.put(KEY_SEEN, seen.joinToString(" "))
        if (solved) {
            val count = loadToday() + 1
            store.put(KEY_DAY, today().toString())
            store.put(KEY_TODAY, count.toString())
            solvedToday = count
        }
    }

    private fun update(newRating: Rating) {
        rating = newRating
        store.put(KEY_ELO, newRating.elo.toString())
        store.put(KEY_RATED, newRating.ratedGames.toString())
        store.put(KEY_STREAK, newRating.winStreak.toString())
        store.put(KEY_MOMENTUM, String.format(Locale.ROOT, "%.4f", newRating.momentum))
    }

    private fun loadRating(): Rating {
        fun int(key: String) = store.get(key)?.toIntOrNull()
        return Rating(
            elo = int(KEY_ELO) ?: Rating().elo,
            ratedGames = int(KEY_RATED) ?: 0,
            winStreak = int(KEY_STREAK) ?: 0,
            momentum = store.get(KEY_MOMENTUM)?.toDoubleOrNull() ?: 0.0,
        )
    }

    private fun loadToday(): Int =
        if (store.get(KEY_DAY) == today().toString()) store.get(KEY_TODAY)?.toIntOrNull() ?: 0 else 0

    companion object {
        private const val MAX_SEEN = 3_000
        private const val KEY_ELO = "puzzle_elo"
        private const val KEY_RATED = "puzzle_rated"
        private const val KEY_STREAK = "puzzle_streak"
        private const val KEY_MOMENTUM = "puzzle_momentum"
        private const val KEY_SEEN = "puzzle_seen"
        private const val KEY_DAY = "puzzle_day"
        private const val KEY_TODAY = "puzzle_today"
    }
}
