package app.notchess.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException

/** An HTTP answer: its status and its body as text. */
data class HttpResponse(val status: Int, val body: String) {
    val isSuccess: Boolean get() = status in 200..299
}

/** A stream answered with an error status (401 when the token is no longer valid…). */
class HttpStatusException(val status: Int) : IOException("HTTP $status")

/**
 * What the app needs from the network. A failed connection throws an [IOException];
 * an error status is returned as is (except by [stream], which throws [HttpStatusException]).
 */
interface HttpClient {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): HttpResponse

    /** POST with an `application/x-www-form-urlencoded` body. */
    suspend fun post(url: String, form: Map<String, String> = emptyMap(), headers: Map<String, String> = emptyMap()): HttpResponse

    suspend fun delete(url: String, headers: Map<String, String> = emptyMap()): HttpResponse

    /**
     * Opens a long answer and emits its lines as they arrive (ndjson streams); GET, or POST
     * when [form] is given. The connection closes when the collection stops.
     */
    fun stream(url: String, headers: Map<String, String> = emptyMap(), form: Map<String, String>? = null): Flow<String>

    companion object {
        /** No network at all: every request fails as if the phone were offline. */
        val OFFLINE: HttpClient = object : HttpClient {
            override suspend fun get(url: String, headers: Map<String, String>) = throw IOException("offline")
            override suspend fun post(url: String, form: Map<String, String>, headers: Map<String, String>) = throw IOException("offline")
            override suspend fun delete(url: String, headers: Map<String, String>) = throw IOException("offline")
            override fun stream(url: String, headers: Map<String, String>, form: Map<String, String>?): Flow<String> =
                flow { throw IOException("offline") }
        }
    }
}

/** Opens a web page in the phone's browser (the Lichess login). */
fun interface UrlOpener {
    /** False if no browser could open it. */
    fun open(url: String): Boolean

    companion object {
        val NONE = UrlOpener { false }
    }
}
