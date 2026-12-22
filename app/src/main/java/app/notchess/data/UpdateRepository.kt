package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.update.AppRelease
import app.notchess.core.update.AppVersion
import app.notchess.core.update.ReleaseFeed
import app.notchess.core.update.ReleaseFile
import app.notchess.core.update.UpdatePolicy
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch

/** Gets the file of a new version and hands it to Android, which asks the player to confirm. */
interface UpdateInstaller {
    /** False in a build updated some other way (a store): the app then never looks for updates. */
    val isAvailable: Boolean

    /**
     * Bytes already on the phone of [source], the file to download for [release] (the whole
     * app, or a patch); its size when the app is complete, checked and ready to install.
     */
    suspend fun downloaded(release: AppRelease, source: ReleaseFile): Long

    /**
     * Downloads [source], going on from what is already there, checks it and makes
     * [release]'s app from it; [onProgress] gets the bytes on the phone. Throws an
     * [IOException] when the network fails, an [UpdateFileException] when the file is not
     * the published one or a patch does not fit the installed app.
     */
    suspend fun download(release: AppRelease, source: ReleaseFile, onProgress: (Long) -> Unit)

    /** Opens Android's own installation screen; false if the phone has none. */
    fun install(release: AppRelease): Boolean

    /** Deletes the files of earlier updates, but [keep]'s. */
    suspend fun clean(keep: AppRelease?)

    companion object {
        val NONE: UpdateInstaller = object : UpdateInstaller {
            override val isAvailable = false
            override suspend fun downloaded(release: AppRelease, source: ReleaseFile) = 0L
            override suspend fun download(release: AppRelease, source: ReleaseFile, onProgress: (Long) -> Unit) = throw IOException("no updates")
            override fun install(release: AppRelease) = false
            override suspend fun clean(keep: AppRelease?) = Unit
        }
    }
}

/** The downloaded file is not the one that was published, or cannot be used. */
class UpdateFileException(message: String) : Exception(message)

enum class UpdateStage {
    /** No newer version known. */
    NONE,

    /** A newer version is out; nothing is downloaded without the player's word. */
    AVAILABLE,
    DOWNLOADING,

    /** The file is on the phone and checked. */
    READY,

    /** The download or the installation did not work: it can be tried again. */
    FAILED,
}

/** How the last look for a new version, asked for in the settings, went. */
enum class UpdateCheck { IDLE, CHECKING, UP_TO_DATE, FAILED }

/**
 * New versions of the app: looks for them once a day (or when asked), tells the player, in
 * the app or by a notification when it is closed, then downloads and installs the one they
 * accept. Compose state.
 */
class UpdateRepository(
    private val store: KeyValueStore,
    private val http: HttpClient,
    private val installer: UpdateInstaller,
    installedVersion: String,
    private val scope: CoroutineScope,
    private val notices: UpdateNotices = UpdateNotices.NONE,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val installed = AppVersion.parse(installedVersion)

    /** Whether this build updates itself. */
    val isEnabled: Boolean = installer.isAvailable && installed != null

    /** Looks for a new version by itself, once a day. */
    var automatic by mutableStateOf(store.get(KEY_AUTOMATIC) != "off")
        private set

    /** Tells the player about it by a notification too, if the phone allows them. */
    var notifies by mutableStateOf(store.get(KEY_NOTIFIES) != "off")
        private set

    /** The newer version, once known. */
    var release by mutableStateOf<AppRelease?>(null)
        private set

    var stage by mutableStateOf(UpdateStage.NONE)
        private set

    /** What there is to download for it: only what changed when possible, else the whole app. */
    var source by mutableStateOf<ReleaseFile?>(null)
        private set

    /** Bytes of [source] already on the phone. */
    var received by mutableStateOf(0L)
        private set

    var check by mutableStateOf(UpdateCheck.IDLE)
        private set

    /** The player asked for the update: the tabs show how it goes. */
    var active by mutableStateOf(false)
        private set

    /** The new version is to be brought up now, without being asked for. */
    var prompt by mutableStateOf(false)
        private set

    val progress: Float get() = source?.let { (received.toFloat() / it.size).coerceIn(0f, 1f) } ?: 0f

    /** Bytes left to download. */
    val remaining: Long get() = source?.let { (it.size - received).coerceAtLeast(0) } ?: 0

    private var download: Job? = null
    private var refreshing: Job? = null
    private var restored = false

    /** The file has just been downloaded, and nothing was done with it yet. */
    private var fresh = false

    init {
        scheduleNotices()
    }

    /** To call when the tabs are shown: finds the version already known, and looks for a new one when a day has gone by. */
    fun refresh() {
        if (!isEnabled) return
        // The player may have changed their mind in the phone's settings.
        scheduleNotices()
        if (refreshing?.isActive == true) return
        refreshing = scope.launch {
            if (!restored) restore()
            if (automatic && UpdatePolicy.isCheckDue(store.get(KEY_CHECKED_AT)?.toLongOrNull(), clock())) look()
        }
    }

    private suspend fun restore() {
        val known = store.get(KEY_RELEASE)?.let(ReleaseFeed::parse)
        if (known != null && UpdatePolicy.isNewer(known, installed)) {
            show(known)
        } else {
            // Installed, or nothing under way: the files are no longer needed.
            if (known != null) {
                store.put(KEY_RELEASE, null)
                notices.cancel()
            }
            installer.clean(keep = null)
        }
        restored = true
    }

    /** "Check now", from the settings. */
    fun checkNow() {
        if (!isEnabled || check == UpdateCheck.CHECKING) return
        check = UpdateCheck.CHECKING
        scope.launch {
            refreshing?.join()
            if (!restored) restore()
            val found = look()
            check = when {
                !found -> UpdateCheck.FAILED
                release == null -> UpdateCheck.UP_TO_DATE
                else -> UpdateCheck.IDLE
            }
        }
    }

    /**
     * To call now and then while the app is closed: looks for a new version when a day has
     * gone by, and tells the player once about each.
     */
    fun checkInBackground(): Job {
        val previous = refreshing
        return scope.launch {
            if (!wantsNotices) return@launch
            previous?.join()
            if (!restored) restore()
            if (UpdatePolicy.isCheckDue(store.get(KEY_CHECKED_AT)?.toLongOrNull(), clock())) look()
            val found = release ?: return@launch
            // On screen, the app shows it itself.
            if (notices.isAppOpen) return@launch
            if (!UpdatePolicy.shouldAnnounce(found.version, AppVersion.parse(store.get(KEY_ANNOUNCED)))) return@launch
            store.put(KEY_ANNOUNCED, found.version.toString())
            val hour = Instant.ofEpochMilli(clock()).atZone(ZoneId.systemDefault()).hour
            notices.post(found, quiet = UpdatePolicy.isQuietHour(hour))
        }.also { refreshing = it }
    }

    /** The player tapped the notification: brings the new version up, even one put off before. */
    fun open() {
        if (!isEnabled) return
        val previous = refreshing
        refreshing = scope.launch {
            previous?.join()
            if (!restored) restore()
            if (release != null && stage != UpdateStage.DOWNLOADING) prompt = true
        }
    }

    /** To call when the app itself shows the new version: no notification is needed any more. */
    fun seen() {
        val version = release?.version ?: return
        store.put(KEY_ANNOUNCED, version.toString())
        notices.cancel()
    }

    private val wantsNotices: Boolean get() = isEnabled && automatic && notifies && notices.isAllowed

    private fun scheduleNotices() {
        if (isEnabled) notices.schedule(wantsNotices)
    }

    fun changeAutomatic(enabled: Boolean) {
        automatic = enabled
        store.put(KEY_AUTOMATIC, if (enabled) "on" else "off")
        scheduleNotices()
    }

    /** Notifications about new versions; they need the app to look for them by itself. */
    fun changeNotifies(enabled: Boolean) {
        notifies = enabled
        store.put(KEY_NOTIFIES, if (enabled) "on" else "off")
        if (enabled && !automatic) changeAutomatic(true) else scheduleNotices()
    }

    /** "Later": the same version is not brought up again for a few days. */
    fun later() {
        prompt = false
        active = false
        val version = release?.version ?: return
        store.put(KEY_SNOOZED, version.toString())
        store.put(KEY_SNOOZED_AT, clock().toString())
    }

    /** "Update": downloads the file (see [settle] for what follows), or installs the one already there. */
    fun update() {
        val target = release ?: return
        val file = source ?: return
        prompt = false
        active = true
        if (stage == UpdateStage.READY) {
            install()
            return
        }
        if (stage == UpdateStage.DOWNLOADING) return
        stage = UpdateStage.DOWNLOADING
        val previous = download
        download = scope.launch {
            // One writer at a time on the file.
            previous?.join()
            stage = try {
                installer.download(target, file) { received = it }
                received = file.size
                fresh = true
                UpdateStage.READY
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                // What has arrived stays: the next try goes on from there.
                UpdateStage.FAILED
            } catch (e: UpdateFileException) {
                // The whole app next time, whose size the player sees before trying again.
                store.put(KEY_WHOLE, target.version.toString())
                source = target.apk
                received = 0
                UpdateStage.FAILED
            }
        }
    }

    /**
     * To call once the file is ready: opens the installation at once if the player is still
     * [here], on the tabs; otherwise (a game, a lesson) nothing interrupts them, and the tabs
     * offer to install.
     */
    fun settle(here: Boolean) {
        if (stage != UpdateStage.READY || !fresh) return
        fresh = false
        if (here) install()
    }

    /** Opens Android's installation screen on the file downloaded. */
    fun install() {
        val target = release ?: return
        if (stage == UpdateStage.READY && !installer.install(target)) stage = UpdateStage.FAILED
    }

    /** Stops the download; what has arrived stays on the phone. */
    fun stop() {
        if (stage != UpdateStage.DOWNLOADING) return
        download?.cancel()
        stage = UpdateStage.AVAILABLE
        later()
    }

    /** Asks GitHub for the newest version; false if it could not be reached. */
    private suspend fun look(): Boolean {
        val answer = try {
            http.get(ReleaseFeed.LATEST_URL, mapOf("Accept" to "application/vnd.github+json"))
        } catch (e: IOException) {
            return false
        }
        val found = answer.takeIf { it.isSuccess }?.let { ReleaseFeed.parse(it.body) } ?: return false
        store.put(KEY_CHECKED_AT, clock().toString())
        // A download under way, or a file ready, is not dropped for the same version.
        if (UpdatePolicy.isNewer(found, installed) && found.version != release?.version) {
            download?.cancelAndJoin()
            store.put(KEY_RELEASE, answer.body)
            installer.clean(keep = found)
            show(found)
        }
        return true
    }

    private suspend fun show(found: AppRelease) {
        val whole = AppVersion.parse(store.get(KEY_WHOLE)) == found.version
        val file = found.patchFrom(installed).takeUnless { whole } ?: found.apk
        received = installer.downloaded(found, file)
        source = file
        release = found
        stage = if (received == file.size) UpdateStage.READY else UpdateStage.AVAILABLE
        prompt = UpdatePolicy.shouldPrompt(
            found.version,
            snoozed = AppVersion.parse(store.get(KEY_SNOOZED)),
            snoozedAt = store.get(KEY_SNOOZED_AT)?.toLongOrNull(),
            now = clock(),
        )
    }

    private companion object {
        const val KEY_AUTOMATIC = "update_automatic"
        const val KEY_NOTIFIES = "update_notifies"

        /** The last version the player was told about. */
        const val KEY_ANNOUNCED = "update_announced"
        const val KEY_CHECKED_AT = "update_checked_at"
        const val KEY_RELEASE = "update_release"

        /** The version whose patch did not fit this phone: only the whole app will do. */
        const val KEY_WHOLE = "update_whole"
        const val KEY_SNOOZED = "update_snoozed"
        const val KEY_SNOOZED_AT = "update_snoozed_at"
    }
}
