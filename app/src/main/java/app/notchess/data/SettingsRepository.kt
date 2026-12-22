package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.Language
import app.notchess.core.online.TimeControl
import app.notchess.core.play.GameSetup
import app.notchess.core.play.PremoveMode

/** The journey's page: as the phone's setting, light or dark. */
enum class Appearance(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): Appearance = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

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

    /** Moves queued while the opponent thinks: off, one, or several. */
    var premoveMode by mutableStateOf(PremoveMode.fromKey(store.get(KEY_PREMOVE)))
        private set

    /** How the next game against Stockfish is set up (clock, colour, strength). */
    var gameSetup by mutableStateOf(GameSetup.decode(store.get(KEY_GAME_SETUP)))
        private set

    /** The clock last chosen for the free board, null for none. */
    var freeBoardClock by mutableStateOf(TimeControl.parse(store.get(KEY_FREE_CLOCK)))
        private set

    /** The first-launch welcome (language, level) is done. */
    var onboarded by mutableStateOf(store.get(KEY_ONBOARDED) == "yes")
        private set

    /** The app has proposed its notifications once; afterwards they are found in the settings. */
    var notificationsProposed by mutableStateOf(store.get(KEY_NOTIFICATIONS_PROPOSED) == "yes")
        private set

    fun markNotificationsProposed() {
        notificationsProposed = true
        store.put(KEY_NOTIFICATIONS_PROPOSED, "yes")
    }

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

    fun selectPremoveMode(mode: PremoveMode) {
        premoveMode = mode
        store.put(KEY_PREMOVE, mode.key)
    }

    fun updateGameSetup(setup: GameSetup) {
        gameSetup = setup
        store.put(KEY_GAME_SETUP, setup.encode())
    }

    fun selectFreeBoardClock(clock: TimeControl?) {
        freeBoardClock = clock
        store.put(KEY_FREE_CLOCK, clock?.label)
    }

    /** The journey's page, light or dark. */
    var appearance by mutableStateOf(Appearance.fromKey(store.get(KEY_APPEARANCE)))
        private set

    fun selectAppearance(value: Appearance) {
        appearance = value
        store.put(KEY_APPEARANCE, value.key)
    }

    companion object {
        const val DEFAULT_REMINDER_HOUR = 18
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SOUNDS = "sounds"
        private const val KEY_REMINDER = "reminder"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_COORDINATES = "coordinates"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_NOTIFICATIONS_PROPOSED = "notifications_proposed"
        private const val KEY_PREMOVE = "premove"
        private const val KEY_GAME_SETUP = "game_setup"
        private const val KEY_FREE_CLOCK = "free_board_clock"
        private const val KEY_APPEARANCE = "appearance"
    }
}
