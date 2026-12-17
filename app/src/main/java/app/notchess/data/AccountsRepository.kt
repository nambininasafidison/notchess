package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
        get() = TimeControl.parse(store.get(KEY_TIME_CONTROL))?.takeIf { it in TimeControl.BOARD_CHOICES } ?: TimeControl.BOARD_CHOICES.first()
        set(value) = store.put(KEY_TIME_CONTROL, value.label)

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
    }
}
