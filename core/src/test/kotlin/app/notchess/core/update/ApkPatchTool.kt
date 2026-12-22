package app.notchess.core.update

import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.system.exitProcess

/**
 * Run by CI (`./gradlew :core:apkPatch`) for each recent release: writes the patch from an
 * old APK to a new one, after checking that it gives the new one back.
 */
fun main(args: Array<String>) {
    val (old, new, patch) = args.map(::File)
    patch.outputStream().buffered().use { ApkPatch.create(old, new, it) }
    val rebuilt = ByteArrayOutputStream(new.length().toInt())
    patch.inputStream().buffered().use { ApkPatch.apply(old, it, rebuilt) }
    if (!rebuilt.toByteArray().contentEquals(new.readBytes())) {
        System.err.println("The patch does not give ${new.name} back")
        patch.delete()
        exitProcess(1)
    }
    println("${patch.name}: ${patch.length() / 1000} kB instead of ${new.length() / 1000} kB")
}
