package app.notchess.platform

import android.content.Context
import android.content.SharedPreferences
import app.notchess.core.puzzle.PuzzleLibrary
import app.notchess.data.AccountsRepository
import app.notchess.data.ActivityRepository
import app.notchess.data.AppServices
import app.notchess.data.GameHistoryRepository
import app.notchess.data.KeyValueStore
import app.notchess.data.NoticeRepository
import app.notchess.data.ProfileRepository
import app.notchess.data.PuzzleRepository
import app.notchess.data.RepertoireRepository
import app.notchess.data.SettingsRepository
import app.notchess.data.UpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.withContext

/** The app's services, created once for the whole process. */
object AndroidServices {
    @Volatile
    private var instance: AppServices? = null

    fun get(context: Context): AppServices = instance ?: synchronized(this) {
        instance ?: run {
            val app = context.applicationContext
            val store = PreferencesStore(app.getSharedPreferences("notchess", Context.MODE_PRIVATE))
            val settings = SettingsRepository(store)
            val version = runCatching { app.packageManager.getPackageInfo(app.packageName, 0).versionName }.getOrNull() ?: "?"
            val http = AndroidHttp(userAgent = "Notchess/$version (Android chess coach)")
            val profiles = ProfileRepository(store)
            val history = GameHistoryRepository(store)
            val activity = ActivityRepository(store)
            AppServices(
                engines = AndroidStockfish(app),
                profiles = profiles,
                puzzles = PuzzleRepository(store, loadPack = { loadPuzzles(app) }),
                settings = settings,
                sounds = AndroidSounds(settings),
                notifications = AndroidNotifications(app),
                version = version,
                http = http,
                accounts = AccountsRepository(store),
                browser = AndroidUrlOpener(app),
                history = history,
                activity = activity,
                notices = NoticeRepository(store, profiles, activity, history, AndroidNotices(app) { settings.language }),
                repertoire = RepertoireRepository(store),
                updates = UpdateRepository(
                    store,
                    http,
                    AndroidUpdateInstaller(app),
                    version,
                    MainScope(),
                    AndroidUpdateNotices(app) { settings.language },
                ),
            )
        }.also { instance = it }
    }

    /** Tests only: forget the services, so the next [get] reads the stored data again. */
    internal fun resetForTests() {
        instance = null
    }
}

/** Reads the puzzle pack from the assets; null if this build has none. */
private suspend fun loadPuzzles(context: Context): PuzzleLibrary? = withContext(Dispatchers.IO) {
    runCatching {
        context.assets.open("puzzles/puzzles.csv").bufferedReader().useLines { PuzzleLibrary.parse(it) }
    }.getOrNull()?.takeIf { it.size > 0 }
}

private class PreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun get(key: String): String? = prefs.getString(key, null)

    override fun put(key: String, value: String?) {
        prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
}
