package app.notchess.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.notchess.data.HttpClient
import app.notchess.data.HttpResponse
import app.notchess.data.HttpStatusException
import app.notchess.data.UrlOpener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** [HttpClient] with [HttpURLConnection], on the IO threads (no extra library). */
class AndroidHttp(
    private val userAgent: String = "Notchess (Android chess coach)",
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 30_000,
) : HttpClient {
    override suspend fun get(url: String, headers: Map<String, String>): HttpResponse = request("GET", url, headers, null)

    override suspend fun post(url: String, form: Map<String, String>, headers: Map<String, String>): HttpResponse =
        request("POST", url, headers, encode(form))

    override suspend fun delete(url: String, headers: Map<String, String>): HttpResponse = request("DELETE", url, headers, null)

    override fun stream(url: String, headers: Map<String, String>, form: Map<String, String>?): Flow<String> = flow {
        coroutineScope {
            // No read timeout: a stream can stay quiet for a long time between two lines.
            // Plain bytes: a compressed stream could hold lines back.
            val connection = withContext(Dispatchers.IO) {
                open(if (form != null) "POST" else "GET", url, headers + ("Accept-Encoding" to "identity"), form?.let(::encode), readTimeout = 0)
            }
            // A read waiting for the next line does not see the coroutine being cancelled:
            // closing the connection from here unblocks it (off the main thread).
            val closer = launch(Dispatchers.IO) {
                try {
                    awaitCancellation()
                } finally {
                    connection.disconnect()
                }
            }
            try {
                val reader: BufferedReader = withContext(Dispatchers.IO) {
                    val status = connection.responseCode
                    if (status !in 200..299) throw HttpStatusException(status)
                    connection.inputStream.bufferedReader()
                }
                while (true) {
                    val line = withContext(Dispatchers.IO) { reader.readLine() } ?: break
                    emit(line)
                }
            } finally {
                closer.cancel()
            }
        }
    }

    private suspend fun request(method: String, url: String, headers: Map<String, String>, body: String?): HttpResponse =
        withContext(Dispatchers.IO) {
            val connection = open(method, url, headers, body, readTimeoutMs)
            try {
                val status = connection.responseCode
                val stream = if (status >= 400) connection.errorStream else connection.inputStream
                HttpResponse(status, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
            } finally {
                connection.disconnect()
            }
        }

    private fun open(method: String, url: String, headers: Map<String, String>, body: String?, readTimeout: Int): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeout
        connection.useCaches = false
        connection.setRequestProperty("User-Agent", userAgent)
        for ((name, value) in headers) connection.setRequestProperty(name, value)
        if (body != null) {
            val bytes = body.toByteArray(Charsets.UTF_8)
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
        }
        return connection
    }

    private fun encode(form: Map<String, String>): String =
        form.entries.joinToString("&") { (name, value) -> URLEncoder.encode(name, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8") }
}

/** Opens a page in the phone's browser, in its own task: the login comes back on `LichessApi.REDIRECT_URI`. */
class AndroidUrlOpener(private val context: Context) : UrlOpener {
    override fun open(url: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
