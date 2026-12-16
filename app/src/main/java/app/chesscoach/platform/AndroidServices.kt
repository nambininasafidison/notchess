package app.chesscoach.platform

import android.content.Context
import android.content.SharedPreferences
import app.chesscoach.data.AppServices
import app.chesscoach.data.KeyValueStore
import app.chesscoach.data.ProfileRepository

/** Les services de l'app, créés une seule fois pour tout le processus. */
object AndroidServices {
    @Volatile
    private var instance: AppServices? = null

    fun get(context: Context): AppServices = instance ?: synchronized(this) {
        instance ?: AppServices(
            engines = AndroidStockfish(context),
            profiles = ProfileRepository(PreferencesStore(context.getSharedPreferences("chess_coach", Context.MODE_PRIVATE))),
        ).also { instance = it }
    }
}

private class PreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun get(key: String): String? = prefs.getString(key, null)

    override fun put(key: String, value: String?) {
        prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
}
