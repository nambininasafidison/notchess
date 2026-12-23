package app.notchess.core.update

import app.notchess.core.Language
import app.notchess.core.online.Json
import app.notchess.core.online.array
import app.notchess.core.online.asObject
import app.notchess.core.online.bool
import app.notchess.core.online.long
import app.notchess.core.online.string

/** A version of the app, such as 2.3.0; a missing part counts as zero. */
data class AppVersion(val major: Int, val minor: Int = 0, val patch: Int = 0) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val PATTERN = Regex("""v?(\d{1,4})(?:\.(\d{1,4}))?(?:\.(\d{1,4}))?""")

        /** Reads "2.3.0", "2.3" or a tag such as "v2.3.0"; null for anything else. */
        fun parse(text: String?): AppVersion? {
            val match = PATTERN.matchEntire(text?.trim() ?: return null) ?: return null
            val (major, minor, patch) = match.destructured
            return AppVersion(major.toInt(), minor.toIntOrNull() ?: 0, patch.toIntOrNull() ?: 0)
        }
    }
}

/** A file of a release. */
data class ReleaseFile(
    val url: String,
    /** In bytes. */
    val size: Long,
    /** SHA-256 in lowercase hexadecimal, when the site gives it. */
    val sha256: String?,
)

/** A published version of the app. */
data class AppRelease(
    val version: AppVersion,
    /** The whole app. */
    val apk: ReleaseFile,
    /** Only what changed ([ApkPatch]), by the oldest version each patch fits. */
    val patches: Map<AppVersion, ReleaseFile> = emptyMap(),
    /** What is new, a few short lines per language; empty when the notes give none. */
    val highlights: Map<Language, List<String>> = emptyMap(),
) {
    /** The patch that fits [installed]; none when the file it gives could not be checked. */
    fun patchFrom(installed: AppVersion?): ReleaseFile? {
        if (apk.sha256 == null || installed == null) return null
        return patches.filterKeys { it <= installed }.maxByOrNull { it.key }?.value
    }
}

/** The app's releases, as GitHub publishes them. */
object ReleaseFeed {
    /** The newest full release: drafts and pre-releases are left out by GitHub. */
    const val LATEST_URL = "https://api.github.com/repos/nambininasafidison/notchess/releases/latest"

    /** Every file to install comes from here, and from nowhere else. */
    const val DOWNLOADS = "https://github.com/nambininasafidison/notchess/releases/download/"

    private const val APK_NAME = "notchess.apk"

    /** The oldest version a patch fits is in its name; it fits the later ones too. */
    private val PATCH_NAME = Regex("notchess-from-(.+)\\.patch")
    private const val MAX_HIGHLIGHTS = 4
    private val SHA256 = Regex("sha256:([0-9a-f]{64})")

    /** Reads GitHub's answer; null if it is not a release with an app to install. */
    fun parse(json: String): AppRelease? {
        val release = Json.parseObject(json) ?: return null
        if (release.bool("draft") == true || release.bool("prerelease") == true) return null
        val version = AppVersion.parse(release.string("tag_name")) ?: return null
        val files = release.array("assets").orEmpty().mapNotNull { it.asObject() }
            .mapNotNull { asset -> file(asset)?.let { (asset.string("name") ?: "") to it } }
            .toMap()
        return AppRelease(
            version = version,
            apk = files[APK_NAME] ?: return null,
            patches = buildMap {
                for ((name, file) in files) AppVersion.parse(PATCH_NAME.matchEntire(name)?.groupValues?.get(1))?.let { put(it, file) }
            },
            highlights = highlights(release.string("body").orEmpty()),
        )
    }

    private fun file(asset: Map<String, Any?>): ReleaseFile? {
        val url = asset.string("browser_download_url")?.takeIf { it.startsWith(DOWNLOADS) } ?: return null
        val size = asset.long("size")?.takeIf { it > 0 } ?: return null
        return ReleaseFile(url, size, asset.string("digest")?.let { SHA256.matchEntire(it.lowercase())?.groupValues?.get(1) })
    }

    /**
     * What is new, for the app: the release notes carry a comment per language, which
     * GitHub's page does not show:
     *
     * ```
     * <!-- app:en
     * - A line in English
     * -->
     * ```
     */
    fun highlights(notes: String): Map<Language, List<String>> = buildMap {
        for (language in Language.entries) {
            val block = Regex("""<!--\s*app:${language.code}\s*\n(.*?)-->""", RegexOption.DOT_MATCHES_ALL).find(notes) ?: continue
            val lines = block.groupValues[1].lines()
                .map { it.trim() }
                .filter { it.startsWith("- ") }
                .map { it.removePrefix("- ").trim() }
                .filter { it.isNotEmpty() }
                .take(MAX_HIGHLIGHTS)
            if (lines.isNotEmpty()) put(language, lines)
        }
    }
}

/** When to look for a new version, and when to tell the player about it. Times in milliseconds. */
object UpdatePolicy {
    /** Looks at most once a day by itself. */
    const val CHECK_EVERY_MS = 24L * 60 * 60 * 1000

    /** After "Later", the same version is not brought up again for this long. */
    const val SNOOZE_MS = 3L * 24 * 60 * 60 * 1000

    /** A clock set back counts as due: the last look would otherwise stay in the future. */
    fun isCheckDue(lastCheckAt: Long?, now: Long): Boolean =
        lastCheckAt == null || now < lastCheckAt || now - lastCheckAt >= CHECK_EVERY_MS

    fun isNewer(release: AppRelease, installed: AppVersion?): Boolean = installed != null && release.version > installed

    /** Whether to bring [version] up by itself, given the version the player put off, and when. */
    fun shouldPrompt(version: AppVersion, snoozed: AppVersion?, snoozedAt: Long?, now: Long): Boolean {
        if (snoozed == null || snoozedAt == null || version > snoozed) return true
        return now < snoozedAt || now - snoozedAt >= SNOOZE_MS
    }

    /** One notification per version, the last one the player was told about being [announced]. */
    fun shouldAnnounce(version: AppVersion, announced: AppVersion?): Boolean = announced == null || version > announced

    /** The hours (0 to 23) when a notification about a new version comes without a sound. */
    fun isQuietHour(hour: Int): Boolean = hour !in 9..20
}
