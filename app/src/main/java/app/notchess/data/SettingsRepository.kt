package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.Language

/** The player's settings, read from and written to a [KeyValueStore] (Compose state). */
class SettingsRepository(private val store: KeyValueStore) {
    /** Language of the app: English unless the player chose otherwise. */
    var language by mutableStateOf(Language.fromCode(store.get(KEY_LANGUAGE)))
        private set

    fun selectLanguage(value: Language) {
        language = value
        store.put(KEY_LANGUAGE, value.code)
    }

    private companion object {
        const val KEY_LANGUAGE = "language"
    }
}
