package app.notchess.core.update

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile

/**
 * What changed in a new version of the app. Most of an APK is Stockfish's network, the
 * same from one version to the next: the patch only says to take such files from the
 * version already on the phone, and carries the other bytes as they are. It fits every
 * version that has these files: one patch serves all the recent ones.
 *
 * The result is the published file, byte for byte; who applies a patch checks its SHA-256.
 *
 * Format: [MAGIC], the size of the new file (long), then pieces until that size is reached:
 * [DATA], a length (int) and that many bytes; or [COPY], a file's name in the old APK
 * (UTF), its packed size (long) and its CRC-32 (long).
 */
object ApkPatch {
    private const val MAGIC = 0x4E435031 // "NCP1"
    private const val DATA = 0
    private const val COPY = 1

    /** Smaller files are not worth a piece of their own. */
    private const val MIN_COPY = 1024L
    private const val BUFFER = 64 * 1024

    /** Writes to [out] the patch that turns any of the [olds] into [new]. */
    fun create(olds: List<File>, new: File, out: OutputStream) {
        RandomAccessFile(new, "r").use { file ->
            var kept = Archive(file).entries.filter { it.packedSize >= MIN_COPY }.sortedBy { it.dataOffset }
            if (olds.isEmpty()) kept = emptyList()
            for (old in olds) RandomAccessFile(old, "r").use { source ->
                val before = Archive(source).entries.associateBy { it.name }
                kept = kept.filter { entry ->
                    val twin = before[entry.name]
                    twin != null && twin.packedSize == entry.packedSize && twin.crc == entry.crc &&
                        sameBytes(source, twin.dataOffset, file, entry.dataOffset, entry.packedSize)
                }
            }
            val output = DataOutputStream(out)
            output.writeInt(MAGIC)
            output.writeLong(file.length())
            var position = 0L
            for (entry in kept) {
                writeData(file, position, entry.dataOffset, output)
                output.writeByte(COPY)
                output.writeUTF(entry.name)
                output.writeLong(entry.packedSize)
                output.writeLong(entry.crc)
                position = entry.dataOffset + entry.packedSize
            }
            writeData(file, position, file.length(), output)
            output.flush()
        }
    }

    /**
     * Rebuilds the new file from the [old] one and the [patch]. Throws an [IOException]
     * when the two do not go together; the caller still checks the result.
     */
    fun apply(old: File, patch: InputStream, out: OutputStream) {
        RandomAccessFile(old, "r").use { source ->
            val entries = Archive(source).entries.associateBy { it.name }
            val input = DataInputStream(patch)
            if (input.readInt() != MAGIC) throw IOException("Not a patch")
            val size = input.readLong()
            val buffer = ByteArray(BUFFER)
            var written = 0L
            while (written < size) {
                val length = when (val kind = input.readUnsignedByte()) {
                    DATA -> {
                        val length = input.readInt()
                        if (length <= 0) throw IOException("Broken patch")
                        copy(length.toLong(), buffer, out) { count -> input.read(buffer, 0, count) }
                        length.toLong()
                    }
                    COPY -> {
                        val name = input.readUTF()
                        val packedSize = input.readLong()
                        val crc = input.readLong()
                        val entry = entries[name]?.takeIf { it.packedSize == packedSize && it.crc == crc }
                            ?: throw IOException("Not in the installed version: $name")
                        source.seek(entry.dataOffset)
                        copy(packedSize, buffer, out) { count -> source.read(buffer, 0, count) }
                        packedSize
                    }
                    else -> throw IOException("Broken patch: piece $kind")
                }
                written += length
            }
            if (written != size) throw IOException("Broken patch: $written of $size bytes")
        }
    }

    private fun writeData(from: RandomAccessFile, start: Long, end: Long, output: DataOutputStream) {
        val buffer = ByteArray(BUFFER)
        var position = start
        while (position < end) {
            val length = minOf(end - position, Int.MAX_VALUE.toLong())
            output.writeByte(DATA)
            output.writeInt(length.toInt())
            from.seek(position)
            copy(length, buffer, output) { count -> from.read(buffer, 0, count) }
            position += length
        }
    }

    private inline fun copy(length: Long, buffer: ByteArray, out: OutputStream, read: (Int) -> Int) {
        var left = length
        while (left > 0) {
            val count = read(minOf(left, buffer.size.toLong()).toInt())
            if (count < 0) throw EOFException("$left bytes missing")
            out.write(buffer, 0, count)
            left -= count
        }
    }

    private fun sameBytes(a: RandomAccessFile, aOffset: Long, b: RandomAccessFile, bOffset: Long, length: Long): Boolean {
        val left = ByteArray(BUFFER)
        val right = ByteArray(BUFFER)
        a.seek(aOffset)
        b.seek(bOffset)
        var remaining = length
        while (remaining > 0) {
            val count = minOf(remaining, BUFFER.toLong()).toInt()
            a.readFully(left, 0, count)
            b.readFully(right, 0, count)
            for (i in 0 until count) if (left[i] != right[i]) return false
            remaining -= count
        }
        return true
    }

    /** A file in the archive: where its packed bytes are. */
    private class Entry(val name: String, val packedSize: Long, val crc: Long, val dataOffset: Long)

    /** Reads the table of a zip archive (an APK), which java.util.zip does without giving the offsets. */
    private class Archive(private val file: RandomAccessFile) {
        val entries: List<Entry> = read()

        private fun read(): List<Entry> {
            val end = findEnd()
            val count = short(end + 10)
            var at = int(end + 16)
            return List(count) {
                if (int(at) != TABLE_ENTRY) throw IOException("Not an archive")
                val crc = int(at + 16)
                val packedSize = int(at + 20)
                val nameLength = short(at + 28)
                val header = int(at + 42)
                val name = ByteArray(nameLength).also { file.seek(at + 46); file.readFully(it) }.toString(Charsets.UTF_8)
                at += 46L + nameLength + short(at + 30) + short(at + 32)
                Entry(name, packedSize, crc, header + 30 + short(header + 26) + short(header + 28))
            }
        }

        /** The end record is last, before a comment of 64 KB at most. */
        private fun findEnd(): Long {
            val last = file.length() - 22
            var at = last
            while (at >= 0 && at >= last - 0xFFFF) {
                if (int(at) == END) return at
                at--
            }
            throw IOException("Not an archive")
        }

        private fun short(at: Long): Int {
            file.seek(at)
            val a = file.read()
            val b = file.read()
            if (b < 0) throw EOFException()
            return a or (b shl 8)
        }

        private fun int(at: Long): Long {
            val low = short(at)
            return low.toLong() or (short(at + 2).toLong() shl 16)
        }

        private companion object {
            const val END = 0x06054b50L
            const val TABLE_ENTRY = 0x02014b50L
        }
    }
}
