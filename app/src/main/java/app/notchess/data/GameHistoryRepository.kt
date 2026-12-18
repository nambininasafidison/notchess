package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.review.GameRecord

/**
 * Every finished game, of every kind, for its report: the last [MAX_GAMES]. Each game is
 * saved under its own key; an index keeps their order. Screens observe [games] (Compose
 * state), newest first. The analysis of a game is a cache: only the [ANALYSES_KEPT] games
 * analysed last keep it, the others are analysed again when their report opens.
 */
class GameHistoryRepository(private val store: KeyValueStore) {
    var games by mutableStateOf(load())
        private set

    fun get(id: Long): GameRecord? = games.firstOrNull { it.id == id }

    /** The game brought from a site under [externalId] ("lichess:abcd1234"), if it is kept. */
    fun findExternal(externalId: String): GameRecord? = games.firstOrNull { it.externalId == externalId }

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
        if (record.analysed) trimAnalyses()
    }

    /** Beyond [ANALYSES_KEPT] analysed games, the oldest analyses go (their accuracies stay). */
    private fun trimAnalyses() {
        val analysed = games.filter { it.analysed && it.notes.isNotEmpty() }
        if (analysed.size <= ANALYSES_KEPT) return
        val dropped = analysed.sortedByDescending { it.analysedAt ?: it.finishedAt }.drop(ANALYSES_KEPT).map { it.id }.toSet()
        games = games.map { game ->
            if (game.id in dropped) game.withoutAnalysis().also { store.put(gameKey(it.id), it.encode()) } else game
        }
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
        const val MAX_GAMES = 300

        /** Games whose analysis is kept, the last analysed. */
        const val ANALYSES_KEPT = 30
        private const val KEY_INDEX = "history"
        private const val KEY_GAME_PREFIX = "history_game_"
    }
}
