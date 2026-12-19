package app.notchess.data

import app.notchess.core.Position
import app.notchess.core.explorer.MastersExplorer
import app.notchess.core.explorer.PositionStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

/**
 * The masters games of the Lichess opening explorer, asked with the linked Lichess account
 * (Lichess serves its explorer to signed-in players only): one request at a time, the
 * positions already seen kept in memory.
 */
class MastersDatabase(private val http: HttpClient, private val accounts: AccountsRepository) {
    private val lock = Mutex()
    private val cache = object : LinkedHashMap<String, PositionStats>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PositionStats>?) = size > CACHE_SIZE
    }

    /** A Lichess account is linked: the database can be asked. */
    val available: Boolean get() = accounts.lichessToken != null

    /** What the masters played from [position], from the cache when it was asked already. */
    suspend fun stats(position: Position): PositionStats {
        val fen = position.toFen()
        synchronized(cache) { cache[fen] }?.let { return it }
        return lock.withLock {
            synchronized(cache) { cache[fen] }?.let { return@withLock it }
            val token = accounts.lichessToken ?: throw NetException(NetError.EXPIRED)
            val response = try {
                http.get(MastersExplorer.url(position), mapOf("Authorization" to "Bearer $token"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                throw NetException(NetError.OFFLINE, e)
            }
            if (!response.isSuccess) {
                throw NetException(
                    when {
                        response.status == 401 -> NetError.EXPIRED
                        response.status == 429 -> NetError.RATE_LIMITED
                        response.status >= 500 -> NetError.SERVER
                        else -> NetError.REFUSED
                    },
                )
            }
            val stats = MastersExplorer.parse(response.body, position) ?: throw NetException(NetError.SERVER)
            synchronized(cache) { cache[fen] = stats }
            stats
        }
    }

    private companion object {
        const val CACHE_SIZE = 200
    }
}
