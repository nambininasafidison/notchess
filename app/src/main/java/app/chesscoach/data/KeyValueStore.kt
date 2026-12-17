package app.chesscoach.data

/** Small key → text store (SharedPreferences on Android). */
interface KeyValueStore {
    fun get(key: String): String?

    /** Stores [value], or removes the key if it is null. */
    fun put(key: String, value: String?)
}

/** In-memory store, for tests and previews. */
class InMemoryStore : KeyValueStore {
    private val values = HashMap<String, String>()
    override fun get(key: String): String? = values[key]
    override fun put(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }
}
