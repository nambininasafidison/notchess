package app.notchess.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import app.notchess.BuildConfig
import app.notchess.core.update.ApkPatch
import app.notchess.core.update.AppRelease
import app.notchess.core.update.ReleaseFile
import app.notchess.data.HttpStatusException
import app.notchess.data.UpdateFileException
import app.notchess.data.UpdateInstaller
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Updates from the app's GitHub releases (the "github" flavor; the Play Store updates its
 * own). The file goes to the app's cache; Android installs it, after asking the player,
 * and only if it is signed with the key of the version already on the phone.
 */
class AndroidUpdateInstaller(private val context: Context) : UpdateInstaller {
    override val isAvailable: Boolean = BuildConfig.SELF_UPDATE

    private val folder = File(context.cacheDir, FOLDER)

    /** Complete and checked: what Android installs. */
    private fun app(release: AppRelease) = File(folder, "notchess-${release.version}.apk")

    /** Being rebuilt from a patch. */
    private fun draft(release: AppRelease) = File(folder, "notchess-${release.version}.draft")

    /** [source], still coming in. */
    private fun part(release: AppRelease, source: ReleaseFile) =
        File(folder, "notchess-${release.version}.${if (source == release.apk) "apk" else "patch"}.part")

    override suspend fun downloaded(release: AppRelease, source: ReleaseFile): Long = withContext(Dispatchers.IO) {
        if (matches(app(release), release.apk)) return@withContext source.size
        // One byte short at most: the source's size means that the app is ready.
        part(release, source).length().coerceIn(0, source.size - 1)
    }

    override suspend fun download(release: AppRelease, source: ReleaseFile, onProgress: (Long) -> Unit) = withContext(Dispatchers.IO) {
        folder.mkdirs()
        val part = part(release, source)
        if (part.length() > source.size) part.delete()
        if (part.length() < source.size) receive(source, part, onProgress)
        if (part.length() != source.size) throw IOException("The file is cut short: ${part.length()} of ${source.size} bytes")
        if (!matches(part, source)) {
            part.delete()
            throw UpdateFileException("Not the published file")
        }
        val complete = if (source == release.apk) part else rebuild(release, part)
        if (!complete.renameTo(app(release))) throw IOException("The file could not be kept")
        part.delete()
        Unit
    }

    /** The new version, from the installed one and [patch]. */
    private fun rebuild(release: AppRelease, patch: File): File {
        val draft = draft(release)
        try {
            draft.outputStream().buffered(BUFFER).use { output ->
                patch.inputStream().buffered(BUFFER).use { ApkPatch.apply(File(context.applicationInfo.sourceDir), it, output) }
            }
        } catch (e: IOException) {
            draft.delete()
            patch.delete()
            throw UpdateFileException("The patch does not fit: ${e.message}")
        }
        if (!matches(draft, release.apk)) {
            draft.delete()
            patch.delete()
            throw UpdateFileException("The patch gives another file")
        }
        return draft
    }

    private suspend fun receive(source: ReleaseFile, part: File, onProgress: (Long) -> Unit) {
        val start = part.length()
        val connection = URL(source.url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.useCaches = false
            connection.setRequestProperty("Accept-Encoding", "identity")
            if (start > 0) connection.setRequestProperty("Range", "bytes=$start-")
            val status = connection.responseCode
            if (status !in 200..299) throw HttpStatusException(status)
            // The site may ignore the range and send the whole file again.
            val resumed = status == HttpURLConnection.HTTP_PARTIAL
            var received = if (resumed) start else 0L
            onProgress(received)
            var shown = received
            FileOutputStream(part, resumed).use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(BUFFER)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        received += count
                        if (received > source.size) throw IOException("More than the ${source.size} bytes published")
                        output.write(buffer, 0, count)
                        if (received - shown >= PROGRESS_STEP) {
                            shown = received
                            onProgress(received)
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Whether [file] is the [published] one: its size, and its fingerprint when known. */
    private fun matches(file: File, published: ReleaseFile): Boolean {
        if (file.length() != published.size) return false
        val expected = published.sha256 ?: return true
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) } == expected
    }

    override fun install(release: AppRelease): Boolean {
        val file = app(release)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    override suspend fun clean(keep: AppRelease?): Unit = withContext(Dispatchers.IO) {
        val kept = keep?.let { "notchess-${it.version}." }
        folder.listFiles().orEmpty().filter { kept == null || !it.name.startsWith(kept) }.forEach { it.delete() }
    }

    private companion object {
        const val FOLDER = "updates"
        const val TIMEOUT_MS = 30_000
        const val BUFFER = 64 * 1024
        const val PROGRESS_STEP = 128 * 1024
    }
}
