package app.chesscoach.platform

import android.content.Context
import app.chesscoach.core.engine.ChessEngine
import app.chesscoach.core.engine.EngineException
import app.chesscoach.core.engine.EngineFactory
import app.chesscoach.core.engine.UciEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Stockfish sur le téléphone. Le binaire est livré comme bibliothèque native
 * (libstockfish.so, extraite à l'installation dans un dossier exécutable) ; son réseau
 * NNUE est copié une fois des assets vers le dossier privé de l'app, d'où on lance
 * le moteur pour qu'il le trouve.
 */
class AndroidStockfish(context: Context) : EngineFactory {
    private val appContext = context.applicationContext
    private val prepareLock = Mutex()

    override suspend fun start(): ChessEngine = withContext(Dispatchers.IO) {
        val binary = File(appContext.applicationInfo.nativeLibraryDir, BINARY)
        if (!binary.exists()) throw EngineException("Stockfish n'est pas inclus dans cette version de l'app")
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

    /** Copie le réseau NNUE des assets s'il n'est pas déjà là (une fois, ~100 Mo). */
    private fun prepareNetwork(): File {
        val dir = File(appContext.noBackupFilesDir, "nnue").apply { mkdirs() }
        val names = appContext.assets.list("nnue").orEmpty().filter { it.endsWith(".nnue") }
        if (names.isEmpty()) throw EngineException("Le réseau de neurones de Stockfish manque dans l'app")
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
                throw EngineException("Impossible de préparer le réseau de Stockfish (${e.message})", e)
            }
            if (!partial.renameTo(target)) throw EngineException("Impossible de préparer le réseau de Stockfish")
            marker.writeText("ok")
        }
        // Les réseaux d'anciennes versions de l'app ne servent plus.
        dir.listFiles().orEmpty()
            .filter { file -> names.none { file.name == it || file.name == "$it.ok" } }
            .forEach { it.delete() }
        return dir
    }

    companion object {
        const val BINARY = "libstockfish.so"
    }
}
