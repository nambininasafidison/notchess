package app.notchess.core.update

import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.system.exitProcess

/**
 * Run by CI (`./gradlew :core:apkPatch`) for each release: writes the patch from any of the
 * old APKs (separated by ":") to a new one, after checking that each gives the new one back.
 */
fun main(args: Array<String>) {
    val olds = args[0].split(File.pathSeparator).map(::File)
    val (new, patch) = args.drop(1).map(::File)
    patch.outputStream().buffered().use { ApkPatch.create(olds, new, it) }
    val expected = new.readBytes()
    for (old in olds) {
        val rebuilt = ByteArrayOutputStream(expected.size)
        patch.inputStream().buffered().use { ApkPatch.apply(old, it, rebuilt) }
        if (!rebuilt.toByteArray().contentEquals(expected)) {
            System.err.println("From ${old.name}, the patch does not give ${new.name} back")
            patch.delete()
            exitProcess(1)
        }
    }
    println("${patch.name}: ${patch.length() / 1000} kB instead of ${new.length() / 1000} kB, from ${olds.joinToString { it.name }}")
}
