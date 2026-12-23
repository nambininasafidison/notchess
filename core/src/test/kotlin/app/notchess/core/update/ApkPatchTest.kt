package app.notchess.core.update

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ApkPatchTest {
    private val network = Random(1).nextBytes(300_000)

    /** [stored] files are not compressed, as an APK keeps some. */
    private fun apk(files: Map<String, ByteArray>, stored: Set<String> = emptySet(), comment: String? = null): File {
        val file = File.createTempFile("notchess", ".apk").apply { deleteOnExit() }
        ZipOutputStream(file.outputStream()).use { zip ->
            comment?.let(zip::setComment)
            for ((name, bytes) in files) {
                val entry = ZipEntry(name).apply { time = 0 }
                if (name in stored) {
                    entry.method = ZipEntry.STORED
                    entry.size = bytes.size.toLong()
                    entry.crc = CRC32().apply { update(bytes) }.value
                }
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return file
    }

    private fun patch(old: File, new: File) = ByteArrayOutputStream().also { ApkPatch.create(listOf(old), new, it) }.toByteArray()

    private fun apply(old: File, patch: ByteArray) = ByteArrayOutputStream().also { ApkPatch.apply(old, patch.inputStream(), it) }.toByteArray()

    @Test
    fun onlyWhatChangedIsCarried() {
        val old = apk(mapOf("classes.dex" to Random(2).nextBytes(20_000), "nnue" to network, "font" to Random(3).nextBytes(9_000)), stored = setOf("font"))
        val new = apk(
            mapOf("a-new-file" to Random(4).nextBytes(5_000), "font" to Random(3).nextBytes(9_000), "classes.dex" to Random(5).nextBytes(21_000), "nnue" to network),
            stored = setOf("font"),
            comment = "a comment at the end",
        )
        val patch = patch(old, new)
        assertContentEquals(new.readBytes(), apply(old, patch))
        assertTrue(patch.size < 30_000, "${patch.size} bytes")
    }

    @Test
    fun onePatchServesSeveralVersions() {
        val font = Random(3).nextBytes(9_000)
        val first = apk(mapOf("nnue" to network, "classes.dex" to Random(2).nextBytes(20_000)))
        val second = apk(mapOf("font" to font, "classes.dex" to Random(5).nextBytes(21_000), "nnue" to network))
        val new = apk(mapOf("classes.dex" to Random(6).nextBytes(22_000), "font" to font, "nnue" to network))
        val patch = ByteArrayOutputStream().also { ApkPatch.create(listOf(second, first), new, it) }.toByteArray()
        for (old in listOf(first, second)) assertContentEquals(new.readBytes(), apply(old, patch))
        // What only one of them has is carried; what they share is not.
        assertTrue(patch.size in 31_000..40_000, "${patch.size} bytes")
    }

    @Test
    fun nothingInCommonStillWorks() {
        val old = apk(mapOf("x" to Random(6).nextBytes(4_000)))
        val new = apk(mapOf("nnue" to network))
        assertContentEquals(new.readBytes(), apply(old, patch(old, new)))
    }

    @Test
    fun aPatchForAnotherVersionIsRefused() {
        val old = apk(mapOf("nnue" to network, "code" to Random(7).nextBytes(3_000)))
        val new = apk(mapOf("nnue" to network, "code" to Random(8).nextBytes(3_000)))
        val patch = patch(old, new)
        val other = apk(mapOf("nnue" to Random(9).nextBytes(300_000)))
        assertFailsWith<IOException> { apply(other, patch) }
        assertFailsWith<IOException> { apply(old, patch.copyOf(patch.size - 10)) }
        assertFailsWith<IOException> { apply(old, "something else".toByteArray()) }
    }
}
