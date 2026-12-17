package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.review.GameRecord

/**
 * The last finished games, for their reports. Each game is saved under its own key;
 * an index keeps their order. Screens observe [games] (Compose state), newest first.
 */
class GameHistoryRepository(private val store: KeyValueStore) {
    var games by mutableStateOf(load())
        private set

    fun get(id: Long): GameRecord? = games.firstOrNull { it.id == id }

    /**
     * Saves a finished game and returns it as saved (its id is its end time, moved by a
     * millisecond if another game has the same). Beyond [MAX_GAMES], the oldest go.
     */
    fun add(record: GameRecord): GameRecord {
        val saved = if (games.any { it.id == record.id }) record.copy(finishedAt = games.maxOf { it.id } + 1) else record
        val kept = (listOf(saved) + games).sortedByDescending { it.finishedAt }.take(MAX_GAMES)
        store.put(gameKey(saved.id), saved.encode())
        for (old in games) if (kept.none { it.id == old.id }) store.put(gameKey(old.id), null)
        store.put(KEY_INDEX, kept.joinToString(",") { it.id.toString() })
        games = kept
        return saved
    }

    /** Replaces a saved game by a newer version of it (its analysis done); ignored if it is no longer kept. */
    fun update(record: GameRecord) {
        if (games.none { it.id == record.id }) return
        store.put(gameKey(record.id), record.encode())
        games = games.map { if (it.id == record.id) record else it }
    }

    private fun load(): List<GameRecord> =
        store.get(KEY_INDEX).orEmpty().split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .mapNotNull { GameRecord.decode(store.get(gameKey(it))) }
            .distinctBy { it.id }
            .sortedByDescending { it.finishedAt }
            .take(MAX_GAMES)

    private fun gameKey(id: Long) = "$KEY_GAME_PREFIX$id"

    companion object {
        const val MAX_GAMES = 50
        private const val KEY_INDEX = "history"
        private const val KEY_GAME_PREFIX = "history_game_"
    }
}
