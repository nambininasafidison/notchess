package app.chesscoach.data

/** Petit stockage clé → texte (SharedPreferences sur Android). */
interface KeyValueStore {
    fun get(key: String): String?

    /** Enregistre [value], ou efface la clé si elle est null. */
    fun put(key: String, value: String?)
}

/** Stockage en mémoire, pour les tests et les aperçus. */
class InMemoryStore : KeyValueStore {
    private val values = HashMap<String, String>()
    override fun get(key: String): String? = values[key]
    override fun put(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }
}
