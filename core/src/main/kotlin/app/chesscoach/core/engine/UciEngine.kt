package app.chesscoach.core.engine

import app.chesscoach.core.uci.Uci
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.io.Writer
import java.util.concurrent.TimeUnit

/**
 * Un moteur UCI lancé comme processus séparé (Stockfish), piloté par son entrée et sa
 * sortie standard. Une seule recherche à la fois ; les options ne sont renvoyées que
 * lorsqu'elles changent.
 */
class UciEngine private constructor(private val process: Process) : ChessEngine {
    private val output = Channel<String>(Channel.UNLIMITED)
    private val writer: Writer = process.outputStream.bufferedWriter()
    private val writeLock = Any()
    private val mutex = Mutex()
    private val optionNames = HashSet<String>()
    private val sentOptions = HashMap<String, String>()
    private val recent = ArrayDeque<String>()

    @Volatile
    private var broken = false

    override var name: String = "Moteur UCI"
        private set

    init {
        Thread({
            try {
                process.inputStream.bufferedReader().forEachLine { output.trySend(it) }
            } catch (_: IOException) {
                // Le processus s'est arrêté.
            } finally {
                output.close()
            }
        }, "uci-reader").apply {
            isDaemon = true
            start()
        }
    }

    override suspend fun search(request: SearchRequest, stop: StopSignal?): SearchResult = mutex.withLock {
        withContext(Dispatchers.IO) { searchLocked(request, stop) }
    }

    override suspend fun newGame() = mutex.withLock {
        withContext(Dispatchers.IO) {
            send("ucinewgame")
            sync()
        }
    }

    override fun close() {
        broken = true
        try {
            send("quit")
        } catch (_: Exception) {
        }
        try {
            if (!process.waitFor(500, TimeUnit.MILLISECONDS)) {
                process.destroy()
                if (!process.waitFor(500, TimeUnit.MILLISECONDS)) process.destroyForcibly()
            }
        } catch (_: InterruptedException) {
            process.destroyForcibly()
        }
        output.cancel()
    }

    /** Dernières lignes écrites par le moteur, pour expliquer une panne. */
    fun lastOutput(): String = synchronized(recent) { recent.joinToString(" / ") }

    private suspend fun handshake(options: Map<String, String>) {
        send("uci")
        while (true) {
            val line = next()
            when {
                line.startsWith("id name ") -> name = line.removePrefix("id name ").trim()
                line.startsWith("option name ") ->
                    optionNames += line.removePrefix("option name ").substringBefore(" type ").trim()
                line.trim() == "uciok" -> break
            }
        }
        applyOptions(options)
        sync()
        // Une recherche minuscule vérifie que l'évaluation (réseau NNUE) est bien chargée.
        val probe = searchLocked(SearchRequest(null, emptyList(), SearchLimits(depth = 1)), null)
        if (probe.bestMove == null) throw EngineException("Le moteur ne trouve aucun coup dans la position initiale")
    }

    private suspend fun searchLocked(request: SearchRequest, stop: StopSignal?): SearchResult {
        if (broken) throw EngineException("Le moteur est arrêté")
        applyOptions(request.options)
        send(Uci.positionCommand(request.startFen, request.moves))
        val lines = sortedMapOf<Int, PvLine>()
        var bestMove: app.chesscoach.core.Move? = null
        var finished = false
        send(request.limits.goCommand())
        stop?.attach { sendQuietly("stop") }
        try {
            val budget = (request.limits.moveTimeMs?.toLong() ?: DEPTH_ONLY_BUDGET_MS) + GRACE_MS
            try {
                withTimeout(budget) {
                    while (true) {
                        val line = next()
                        if (line.startsWith("bestmove")) {
                            bestMove = Uci.parseBestMove(line)?.move
                            break
                        }
                        val info = Uci.parseInfo(line) ?: continue
                        val score = info.score ?: continue
                        val depth = info.depth ?: continue
                        if (info.isBound || info.pv.isEmpty()) continue
                        lines[info.multiPv] = PvLine(info.multiPv, depth, score, info.pv)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                throw EngineException("Le moteur ne répond plus", e)
            }
            finished = true
        } finally {
            stop?.detach()
            if (!finished) withContext(NonCancellable) { abortSearch() }
        }
        return SearchResult(bestMove, lines.values.toList())
    }

    /** Arrête une recherche interrompue et lit sa fin, pour que le moteur reste synchronisé. */
    private suspend fun abortSearch() {
        sendQuietly("stop")
        val drained = withTimeoutOrNull(STOP_TIMEOUT_MS) {
            while (true) {
                val line = output.receiveCatching().getOrNull() ?: break
                if (line.startsWith("bestmove")) break
            }
            true
        }
        if (drained == null) {
            broken = true
            process.destroyForcibly()
        }
    }

    private suspend fun applyOptions(options: Map<String, String>) {
        var changed = false
        for ((key, value) in options) {
            if (sentOptions[key] == value) continue
            if (optionNames.isNotEmpty() && key !in optionNames) continue
            send("setoption name $key value $value")
            sentOptions[key] = value
            changed = true
        }
        if (changed) sync()
    }

    private suspend fun sync() {
        send("isready")
        while (next().trim() != "readyok") {
            // On ignore tout ce qui précède « readyok ».
        }
    }

    private suspend fun next(): String {
        val line = output.receiveCatching().getOrNull()
        if (line == null) {
            broken = true
            throw EngineException("Le moteur s'est arrêté (${lastOutput().ifEmpty { "sans message" }})")
        }
        synchronized(recent) {
            recent.addLast(line)
            while (recent.size > 12) recent.removeFirst()
        }
        return line
    }

    private fun send(command: String) {
        try {
            synchronized(writeLock) {
                writer.write(command)
                writer.write("\n")
                writer.flush()
            }
        } catch (e: IOException) {
            broken = true
            throw EngineException("Le moteur ne reçoit plus les commandes", e)
        }
    }

    private fun sendQuietly(command: String) {
        try {
            send(command)
        } catch (_: EngineException) {
        }
    }

    companion object {
        private const val GRACE_MS = 15_000L
        private const val DEPTH_ONLY_BUDGET_MS = 120_000L
        private const val STOP_TIMEOUT_MS = 5_000L

        /**
         * Lance le moteur [command] (dans [workingDir], où il trouvera son réseau NNUE),
         * fait la poignée de main UCI et règle [options] (Threads, Hash…).
         */
        suspend fun start(
            command: List<String>,
            workingDir: File? = null,
            options: Map<String, String> = emptyMap(),
            startTimeoutMs: Long = 20_000,
        ): UciEngine = withContext(Dispatchers.IO) {
            val process = try {
                ProcessBuilder(command).directory(workingDir).redirectErrorStream(true).start()
            } catch (e: IOException) {
                throw EngineException("Impossible de lancer le moteur : ${e.message}", e)
            }
            val engine = UciEngine(process)
            try {
                withTimeout(startTimeoutMs) { engine.mutex.withLock { engine.handshake(options) } }
                engine
            } catch (e: TimeoutCancellationException) {
                engine.close()
                throw EngineException("Le moteur ne répond pas (${engine.lastOutput()})", e)
            } catch (e: CancellationException) {
                engine.close()
                throw e
            } catch (e: EngineException) {
                engine.close()
                if ("Network evaluation" in engine.lastOutput() || "network file" in engine.lastOutput()) {
                    throw EngineException("Le réseau de neurones de Stockfish (fichier .nnue) est introuvable", e)
                }
                throw e
            } catch (e: Exception) {
                engine.close()
                throw EngineException("Le moteur n'a pas démarré : ${e.message}", e)
            }
        }
    }
}
