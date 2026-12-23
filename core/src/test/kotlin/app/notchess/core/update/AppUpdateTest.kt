package app.notchess.core.update

import app.notchess.core.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppUpdateTest {
    private val sha = "90d6019f354c8e1319b1bab99b41a2d1733056ef047eb31d215d82cd481095b4"

    private fun answer(
        tag: String = "v2.3.0",
        name: String = "notchess.apk",
        url: String = ReleaseFeed.DOWNLOADS + "v2.3.0/notchess.apk",
        size: String = "96206153",
        digest: String = "\"sha256:$sha\"",
        body: String = "",
        prerelease: Boolean = false,
        draft: Boolean = false,
    ) = """{"tag_name":"$tag","draft":$draft,"prerelease":$prerelease,"body":"$body",
        "assets":[{"name":"notes.txt","size":3,"browser_download_url":"https://example.com/x"},
        {"name":"notchess-from-2.2.0.patch","size":4000000,"digest":$digest,"browser_download_url":"${ReleaseFeed.DOWNLOADS}v2.3.0/notchess-from-2.2.0.patch"},
        {"name":"$name","size":$size,"digest":$digest,"browser_download_url":"$url"}]}"""

    @Test
    fun versionsAreReadAndCompared() {
        assertEquals(AppVersion(2, 3, 0), AppVersion.parse("v2.3.0"))
        assertEquals(AppVersion(2, 3, 0), AppVersion.parse("2.3"))
        assertEquals("2.10.1", AppVersion.parse(" 2.10.1 ").toString())
        assertTrue(AppVersion(2, 10, 0) > AppVersion(2, 9, 9))
        assertTrue(AppVersion(3) > AppVersion(2, 99, 99))
        for (text in listOf(null, "", "latest", "dev", "?", "2.3.0-beta", "2.3.0.1", "99999999999")) assertNull(AppVersion.parse(text), "$text")
    }

    @Test
    fun aReleaseIsReadFromGitHub() {
        val release = assertNotNull(ReleaseFeed.parse(answer()))
        assertEquals(AppVersion(2, 3, 0), release.version)
        assertEquals(ReleaseFile(ReleaseFeed.DOWNLOADS + "v2.3.0/notchess.apk", 96_206_153L, sha), release.apk)
        assertTrue(release.highlights.isEmpty())
        // No fingerprint given: the size and Android's own signature check remain.
        val unchecked = assertNotNull(ReleaseFeed.parse(answer(digest = "null")))
        assertNull(unchecked.apk.sha256)
        assertNull(unchecked.patchFrom(AppVersion(2, 2, 0)))
    }

    @Test
    fun aPatchFitsItsVersionAndTheLaterOnes() {
        val release = assertNotNull(ReleaseFeed.parse(answer()))
        assertEquals(4_000_000L, release.patchFrom(AppVersion(2, 2, 0))?.size)
        assertEquals(4_000_000L, release.patchFrom(AppVersion(2, 2, 9))?.size)
        assertNull(release.patchFrom(AppVersion(2, 1, 0)))
        assertNull(release.patchFrom(null))
        // With several, the closest one.
        val both = release.copy(patches = release.patches + (AppVersion(2, 2, 5) to ReleaseFile("x", 1_000L, null)))
        assertEquals(4_000_000L, both.patchFrom(AppVersion(2, 2, 4))?.size)
        assertEquals(1_000L, both.patchFrom(AppVersion(2, 2, 6))?.size)
    }

    @Test
    fun anythingElseIsNotAnUpdate() {
        assertNull(ReleaseFeed.parse(answer(tag = "latest")))
        assertNull(ReleaseFeed.parse(answer(prerelease = true)))
        assertNull(ReleaseFeed.parse(answer(draft = true)))
        assertNull(ReleaseFeed.parse(answer(name = "other.apk")))
        assertNull(ReleaseFeed.parse(answer(size = "0")))
        // A file from anywhere but the app's own releases.
        assertNull(ReleaseFeed.parse(answer(url = "https://example.com/notchess.apk")))
        assertNull(ReleaseFeed.parse(answer(url = "http://github.com/nambininasafidison/notchess/releases/download/v2.3.0/notchess.apk")))
        assertNull(ReleaseFeed.parse("""{"message":"Not Found"}"""))
        assertNull(ReleaseFeed.parse("<html>"))
        assertNull(ReleaseFeed.parse("[]"))
    }

    @Test
    fun highlightsComeInBothLanguages() {
        val body = """Notes.\r\n\r\n<!-- app:en\r\n- One\r\n- Two\r\n-->\r\n<!-- app:fr\r\n- Un\r\n- Deux\r\n-->\r\n\r\n## Rest\r\n- not this one"""
        val release = assertNotNull(ReleaseFeed.parse(answer(body = body)))
        assertEquals(mapOf(Language.ENGLISH to listOf("One", "Two"), Language.FRENCH to listOf("Un", "Deux")), release.highlights)
    }

    @Test
    fun oneLookADay() {
        val now = 1_000_000_000_000L
        assertTrue(UpdatePolicy.isCheckDue(null, now))
        assertFalse(UpdatePolicy.isCheckDue(now - 1, now))
        assertFalse(UpdatePolicy.isCheckDue(now - UpdatePolicy.CHECK_EVERY_MS + 1, now))
        assertTrue(UpdatePolicy.isCheckDue(now - UpdatePolicy.CHECK_EVERY_MS, now))
        assertTrue(UpdatePolicy.isCheckDue(now + 5, now))
    }

    @Test
    fun laterPutsTheVersionOffButNotTheNextOne() {
        val now = 1_000_000_000_000L
        val v = AppVersion(2, 3, 0)
        assertTrue(UpdatePolicy.shouldPrompt(v, null, null, now))
        assertFalse(UpdatePolicy.shouldPrompt(v, v, now, now + 1))
        assertTrue(UpdatePolicy.shouldPrompt(v, v, now, now + UpdatePolicy.SNOOZE_MS))
        assertTrue(UpdatePolicy.shouldPrompt(AppVersion(2, 3, 1), v, now, now + 1))
    }

    @Test
    fun oneNoticePerVersionAndSilentAtNight() {
        val v = AppVersion(2, 4, 0)
        assertTrue(UpdatePolicy.shouldAnnounce(v, null))
        assertFalse(UpdatePolicy.shouldAnnounce(v, v))
        assertTrue(UpdatePolicy.shouldAnnounce(AppVersion(2, 4, 1), v))
        assertFalse(UpdatePolicy.shouldAnnounce(AppVersion(2, 3, 9), v))
        assertEquals((9..20).toList(), (0..23).filterNot(UpdatePolicy::isQuietHour))
    }

    @Test
    fun onlyANewerVersionIsAnUpdate() {
        val release = assertNotNull(ReleaseFeed.parse(answer()))
        assertTrue(UpdatePolicy.isNewer(release, AppVersion(2, 2, 0)))
        assertFalse(UpdatePolicy.isNewer(release, AppVersion(2, 3, 0)))
        assertFalse(UpdatePolicy.isNewer(release, AppVersion(2, 4, 0)))
        // A build without a version of its own is left alone.
        assertFalse(UpdatePolicy.isNewer(release, null))
    }

    @Test
    fun sizesAreWrittenInBothLanguages() {
        assertEquals("96\u00A0MB", Language.ENGLISH.formatSize(96_206_153))
        assertEquals("4.2\u00A0MB", Language.ENGLISH.formatSize(4_240_000))
        assertEquals("4,2\u00A0Mo", Language.FRENCH.formatSize(4_240_000))
        assertEquals("10\u00A0Mo", Language.FRENCH.formatSize(9_970_000))
        assertEquals("0,1\u00A0Mo", Language.FRENCH.formatSize(900))
    }

    /** The notes of the version being prepared carry what the app shows. */
    @Test
    fun theReleaseNotesHaveTheirHighlights() {
        val root = generateSequence(java.io.File("").absoluteFile) { it.parentFile }.firstOrNull { java.io.File(it, "release-notes").isDirectory } ?: return
        val version = Regex("versionName = \"(.*)\"").find(java.io.File(root, "app/build.gradle.kts").readText())?.groupValues?.get(1) ?: return
        val notes = java.io.File(root, "release-notes/$version.md")
        assertTrue(notes.exists(), "release-notes/$version.md")
        val highlights = ReleaseFeed.highlights(notes.readText())
        for (language in Language.entries) {
            val lines = highlights[language].orEmpty()
            assertTrue(lines.isNotEmpty(), "$version: no highlights in ${language.code}")
            assertTrue(lines.all { it.length <= 90 }, "$version: highlights too long in ${language.code}")
        }
    }
}
