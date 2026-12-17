package app.notchess.platform

import android.content.Context
import app.notchess.core.LocalizedText
import app.notchess.core.engine.ChessEngine
import app.notchess.core.engine.EngineException
import app.notchess.core.engine.EngineFactory
import app.notchess.core.engine.UciEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Stockfish on the phone. The binary ships as a native library (libstockfish.so,
 * extracted at install time into an executable folder); its NNUE network is copied
 * once from the assets to the app's private folder, where the engine is launched
 * so that it finds it.
 */
class AndroidStockfish(context: Context) : EngineFactory {
    private val appContext = context.applicationContext
    private val prepareLock = Mutex()

    override suspend fun start(): ChessEngine = withContext(Dispatchers.IO) {
        val binary = File(appContext.applicationInfo.nativeLibraryDir, BINARY)
        if (!binary.exists()) {
            throw EngineException(
                LocalizedText("Stockfish isn't included in this version of the app", "Stockfish n'est pas inclus dans cette version de l'app"),
            )
        }
        val netDir = prepareLock.withLock { prepareNetwork() }
        val cores = Runtime.getRuntime().availableProcessors()
        UciEngine.start(
            command = listOf(binary.path),
            workingDir = netDir,
            options = mapOf(
                "Threads" to (cores / 2).coerceIn(1, 4).toString(),
                "Hash" to "64",
            ),
        )
    }

    /** Copies the NNUE network from the assets if it is not there yet (once, ~100 MB). */
    private fun prepareNetwork(): File {
        val dir = File(appContext.noBackupFilesDir, "nnue").apply { mkdirs() }
        val names = appContext.assets.list("nnue").orEmpty().filter { it.endsWith(".nnue") }
        if (names.isEmpty()) {
            throw EngineException(
                LocalizedText("Stockfish's neural network is missing from the app", "Le réseau de neurones de Stockfish manque dans l'app"),
            )
        }
        for (name in names) {
            val target = File(dir, name)
            val marker = File(dir, "$name.ok")
            if (target.exists() && marker.exists()) continue
            val partial = File(dir, "$name.part")
            try {
                appContext.assets.open("nnue/$name").use { input ->
                    partial.outputStream().use { output -> input.copyTo(output, bufferSize = 1 shl 16) }
                }
            } catch (e: java.io.IOException) {
                partial.delete()
                throw EngineException(
                    LocalizedText(
                        "Couldn't set up Stockfish's neural network (${e.message})",
                        "Impossible de préparer le réseau de Stockfish (${e.message})",
                    ),
                    e,
                )
            }
            if (!partial.renameTo(target)) {
                throw EngineException(
                    LocalizedText("Couldn't set up Stockfish's neural network", "Impossible de préparer le réseau de Stockfish"),
                )
            }
            marker.writeText("ok")
        }
        // Networks from older app versions are no longer needed.
        dir.listFiles().orEmpty()
            .filter { file -> names.none { file.name == it || file.name == "$it.ok" } }
            .forEach { it.delete() }
        return dir
    }

    companion object {
        const val BINARY = "libstockfish.so"
    }
}
