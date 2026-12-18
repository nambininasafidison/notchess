package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.online.LichessPlay
import app.notchess.core.online.OnlineOpponent
import app.notchess.core.online.TimeControl

/**
 * The player's online accounts, read from and written to a [KeyValueStore] (Compose state):
 * the Lichess link (token and username), the usernames used for imports, and the games
 * already imported, so that the next import only adds new ones.
 */
class AccountsRepository(private val store: KeyValueStore) {
    /** Lichess OAuth token ("board:play"), null if no account is linked. */
    var lichessToken by mutableStateOf(store.get(KEY_LICHESS_TOKEN))
        private set

    /** Username of the linked Lichess account. */
    var lichessUsername by mutableStateOf(store.get(KEY_LICHESS_USERNAME))
        private set

    /** Chess.com username, for imports. */
    var chessComUsername by mutableStateOf(store.get(KEY_CHESSCOM_USERNAME).orEmpty())
        private set

    /** Lichess username for imports; the linked account's by default. */
    val lichessImportName: String
        get() = store.get(KEY_LICHESS_IMPORT_NAME)?.takeIf { it.isNotBlank() } ?: lichessUsername.orEmpty()

    val isLichessLinked: Boolean get() = lichessToken != null

    fun saveLichessLogin(token: String, username: String) {
        store.put(KEY_LICHESS_TOKEN, token)
        store.put(KEY_LICHESS_USERNAME, username)
        lichessToken = token
        lichessUsername = username
    }

    /** Forgets the Lichess link (unlinked, or the token no longer works). */
    fun forgetLichess() {
        store.put(KEY_LICHESS_TOKEN, null)
        store.put(KEY_LICHESS_USERNAME, null)
        lichessToken = null
        lichessUsername = null
    }

    fun saveChessComUsername(name: String) {
        val value = name.trim()
        chessComUsername = value
        store.put(KEY_CHESSCOM_USERNAME, value.ifEmpty { null })
    }

    fun saveLichessImportName(name: String) {
        store.put(KEY_LICHESS_IMPORT_NAME, name.trim().ifEmpty { null })
    }

    // --- Games already imported ---

    private var imported: Set<String> = store.get(KEY_IMPORTED).orEmpty().lines().filter { it.isNotBlank() }.toCollection(LinkedHashSet())

    fun isImported(key: String): Boolean = key in imported

    fun markImported(key: String) {
        if (key in imported) return
        imported = (imported + key).toList().takeLast(MAX_IMPORTED).toCollection(LinkedHashSet())
        store.put(KEY_IMPORTED, imported.joinToString("\n"))
    }

    // --- Login in progress (it survives the app being closed while the browser is open) ---

    fun savePendingLogin(verifier: String, state: String) {
        store.put(KEY_PENDING_VERIFIER, verifier)
        store.put(KEY_PENDING_STATE, state)
    }

    /** Verifier and state of the login in progress, if any. */
    fun pendingLogin(): Pair<String, String>? {
        val verifier = store.get(KEY_PENDING_VERIFIER) ?: return null
        val state = store.get(KEY_PENDING_STATE) ?: return null
        return verifier to state
    }

    fun clearPendingLogin() {
        store.put(KEY_PENDING_VERIFIER, null)
        store.put(KEY_PENDING_STATE, null)
    }

    // --- Last seek ---

    var timeControl: TimeControl
        get() = TimeControl.parse(store.get(KEY_TIME_CONTROL))?.takeIf { tc -> TimeControl.PRESETS.values.any { tc in it } }
            ?: TimeControl.BOARD_CHOICES.first()
        set(value) = store.put(KEY_TIME_CONTROL, value.label)

    var opponent: OnlineOpponent
        get() = OnlineOpponent.fromKey(store.get(KEY_OPPONENT))
        set(value) = store.put(KEY_OPPONENT, value.key)

    /** The last friend challenged. */
    var friend: String
        get() = store.get(KEY_FRIEND).orEmpty()
        set(value) = store.put(KEY_FRIEND, value.trim().ifEmpty { null })

    var aiLevel: Int
        get() = store.get(KEY_AI_LEVEL)?.toIntOrNull()?.coerceIn(LichessPlay.AI_LEVELS) ?: 3
        set(value) = store.put(KEY_AI_LEVEL, value.coerceIn(LichessPlay.AI_LEVELS).toString())

    /**
     * When the player last went to play on Lichess itself (ms), so that the games played
     * there since come back to the history; null when nothing is awaited.
     */
    var lichessVisitAt: Long?
        get() = store.get(KEY_VISIT)?.toLongOrNull()
        set(value) = store.put(KEY_VISIT, value?.toString())

    var rated: Boolean
        get() = store.get(KEY_RATED) != "0"
        set(value) = store.put(KEY_RATED, if (value) "1" else "0")

    companion object {
        private const val MAX_IMPORTED = 3000
        private const val KEY_LICHESS_TOKEN = "lichess_token"
        private const val KEY_LICHESS_USERNAME = "lichess_username"
        private const val KEY_LICHESS_IMPORT_NAME = "lichess_import_name"
        private const val KEY_CHESSCOM_USERNAME = "chesscom_username"
        private const val KEY_IMPORTED = "imported_games"
        private const val KEY_PENDING_VERIFIER = "lichess_pkce_verifier"
        private const val KEY_PENDING_STATE = "lichess_pkce_state"
        private const val KEY_TIME_CONTROL = "online_time_control"
        private const val KEY_RATED = "online_rated"
        private const val KEY_OPPONENT = "online_opponent"
        private const val KEY_FRIEND = "online_friend"
        private const val KEY_AI_LEVEL = "online_ai_level"
        private const val KEY_VISIT = "lichess_visit_at"
    }
}
