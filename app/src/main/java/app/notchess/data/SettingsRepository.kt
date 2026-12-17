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

    /** Board and coach sounds. */
    var soundsEnabled by mutableStateOf(store.get(KEY_SOUNDS) != "off")
        private set

    /** Daily training reminder. */
    var reminderEnabled by mutableStateOf(store.get(KEY_REMINDER) == "on")
        private set

    /** Hour of the daily reminder (0 to 23, local time). */
    var reminderHour by mutableStateOf(store.get(KEY_REMINDER_HOUR)?.toIntOrNull()?.coerceIn(0, 23) ?: DEFAULT_REMINDER_HOUR)
        private set

    /** Letters and numbers along the board's edges. */
    var showCoordinates by mutableStateOf(store.get(KEY_COORDINATES) != "off")
        private set

    /** The first-launch welcome (language, level) is done. */
    var onboarded by mutableStateOf(store.get(KEY_ONBOARDED) == "yes")
        private set

    fun completeOnboarding() {
        onboarded = true
        store.put(KEY_ONBOARDED, "yes")
    }

    fun selectLanguage(value: Language) {
        language = value
        store.put(KEY_LANGUAGE, value.code)
    }

    fun setSounds(enabled: Boolean) {
        soundsEnabled = enabled
        store.put(KEY_SOUNDS, if (enabled) "on" else "off")
    }

    fun setReminder(enabled: Boolean, hour: Int = reminderHour) {
        reminderEnabled = enabled
        reminderHour = hour.coerceIn(0, 23)
        store.put(KEY_REMINDER, if (enabled) "on" else "off")
        store.put(KEY_REMINDER_HOUR, reminderHour.toString())
    }

    fun setCoordinates(visible: Boolean) {
        showCoordinates = visible
        store.put(KEY_COORDINATES, if (visible) "on" else "off")
    }

    companion object {
        const val DEFAULT_REMINDER_HOUR = 18
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SOUNDS = "sounds"
        private const val KEY_REMINDER = "reminder"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_COORDINATES = "coordinates"
        private const val KEY_ONBOARDED = "onboarded"
    }
}
