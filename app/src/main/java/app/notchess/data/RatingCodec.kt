package app.notchess.data

import app.notchess.core.coach.Elo
import app.notchess.core.coach.Glicko
import app.notchess.core.coach.Rating
import java.util.Locale

/**
 * Saves a [Rating] in a [KeyValueStore] (the rating, its deviation and volatility, the
 * coach's streak and momentum) under the given keys; [prefix] starts the keys added with
 * Glicko-2. A save from before Glicko-2 holds the rating alone: it reads with a wide
 * deviation, so the next games settle it on the measured scale quickly.
 */
internal class RatingCodec(
    private val store: KeyValueStore,
    private val prefix: String,
    private val keyElo: String,
    private val keyRated: String,
    private val keyStreak: String,
    private val keyMomentum: String,
) {
    fun load(): Rating {
        val value = store.get(prefix + KEY_VALUE)?.toDoubleOrNull()
            ?: store.get(keyElo)?.toDoubleOrNull()
            ?: Elo.INITIAL.toDouble()
        val rated = store.get(keyRated)?.toIntOrNull() ?: 0
        val deviation = store.get(prefix + KEY_DEVIATION)?.toDoubleOrNull()
            ?: if (rated > 0) OLD_SAVE_DEVIATION else Glicko.INITIAL_DEVIATION
        return Rating(
            value = value,
            deviation = deviation.coerceIn(Glicko.MIN_DEVIATION, Glicko.MAX_DEVIATION),
            volatility = store.get(prefix + KEY_VOLATILITY)?.toDoubleOrNull() ?: Glicko.INITIAL_VOLATILITY,
            ratedGames = rated,
            winStreak = store.get(keyStreak)?.toIntOrNull() ?: 0,
            momentum = store.get(keyMomentum)?.toDoubleOrNull() ?: 0.0,
            lastRatedAt = store.get(prefix + KEY_LAST)?.toLongOrNull() ?: 0L,
        )
    }

    fun save(rating: Rating) {
        store.put(prefix + KEY_VALUE, String.format(Locale.ROOT, "%.2f", rating.value))
        store.put(keyElo, rating.elo.toString())
        store.put(prefix + KEY_DEVIATION, String.format(Locale.ROOT, "%.2f", rating.deviation))
        store.put(prefix + KEY_VOLATILITY, String.format(Locale.ROOT, "%.6f", rating.volatility))
        store.put(keyRated, rating.ratedGames.toString())
        store.put(keyStreak, rating.winStreak.toString())
        store.put(keyMomentum, String.format(Locale.ROOT, "%.4f", rating.momentum))
        store.put(prefix + KEY_LAST, rating.lastRatedAt.toString())
    }

    /** A rating was saved. */
    val exists: Boolean get() = store.get(keyElo) != null

    private companion object {
        /** An older save: a rating found by a coarser method, on engines measured since. */
        const val OLD_SAVE_DEVIATION = 200.0

        const val KEY_VALUE = "rating"
        const val KEY_DEVIATION = "rating_deviation"
        const val KEY_VOLATILITY = "rating_volatility"
        const val KEY_LAST = "rating_last"
    }
}
