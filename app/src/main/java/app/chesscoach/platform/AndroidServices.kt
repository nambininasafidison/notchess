package app.chesscoach.platform

import android.content.Context
import android.content.SharedPreferences
import app.chesscoach.data.AppServices
import app.chesscoach.data.KeyValueStore
import app.chesscoach.data.ProfileRepository
import app.chesscoach.data.PuzzleRepository
import app.chesscoach.core.puzzle.PuzzleLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The app's services, created once for the whole process. */
object AndroidServices {
    @Volatile
    private var instance: AppServices? = null

    fun get(context: Context): AppServices = instance ?: synchronized(this) {
        instance ?: run {
            val app = context.applicationContext
            val store = PreferencesStore(app.getSharedPreferences("chess_coach", Context.MODE_PRIVATE))
            AppServices(
                engines = AndroidStockfish(app),
                profiles = ProfileRepository(store),
                puzzles = PuzzleRepository(store, loadPack = { loadPuzzles(app) }),
            )
        }.also { instance = it }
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
