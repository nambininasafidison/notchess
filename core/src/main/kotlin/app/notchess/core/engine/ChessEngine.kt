package app.notchess.core.engine

import app.notchess.core.LocalizedText
import app.notchess.core.Move
import app.notchess.core.coach.Score

/** Search limits: the first one reached stops the engine. */
data class SearchLimits(
    val depth: Int? = null,
    val moveTimeMs: Int? = null,
    val nodes: Long? = null,
) {
    init {
        require(depth != null || moveTimeMs != null || nodes != null) { "A search needs at least one limit" }
    }

    /** The matching UCI "go" command. */
    fun goCommand(): String = buildString {
        append("go")
        depth?.let { append(" depth ").append(it) }
        nodes?.let { append(" nodes ").append(it) }
        moveTimeMs?.let { append(" movetime ").append(it) }
    }
}

/**
 * A search to run: the position (start FEN + UCI moves), the limits and the UCI
 * options wanted during this search (the engine only sends the ones that change).
 */
data class SearchRequest(
    val startFen: String?,
    val moves: List<String>,
    val limits: SearchLimits,
    val options: Map<String, String> = emptyMap(),
)

/** A line found by the engine; the score is from the point of view of the side to move. */
data class PvLine(val rank: Int, val depth: Int, val score: Score, val moves: List<Move>) {
    val firstMove: Move? get() = moves.firstOrNull()
}

/** Result of a search: the chosen move and the lines, from best to worst. */
data class SearchResult(val bestMove: Move?, val lines: List<PvLine>) {
    val best: PvLine? get() = lines.firstOrNull()
    val score: Score? get() = best?.score
    val depth: Int get() = best?.depth ?: 0
}

/**
 * Stops a running search from another thread: the engine then immediately returns
 * its best move and the lines found so far.
 */
class StopSignal {
    private var requested = false
    private var action: (() -> Unit)? = null

    val isRequested: Boolean get() = synchronized(this) { requested }

    fun request() {
        val run = synchronized(this) {
            if (requested) null else {
                requested = true
                action
            }
        }
        run?.invoke()
    }

    internal fun attach(onStop: () -> Unit) {
        val already = synchronized(this) {
            action = onStop
            requested
        }
        if (already) onStop()
    }

    internal fun detach() {
        synchronized(this) { action = null }
    }
}

/** What the coach needs from a chess engine. */
interface ChessEngine : AutoCloseable {
    val name: String

    /** Runs a search and waits for the best move. Cancelling the coroutine stops the engine. */
    suspend fun search(request: SearchRequest, stop: StopSignal? = null): SearchResult

    /** Tells the engine a new game starts (clears its hash table). */
    suspend fun newGame()
}

/** Starts an engine ready to search. */
fun interface EngineFactory {
    suspend fun start(): ChessEngine
}

/**
 * The engine could not start or stopped working. [text] tells the player why, in
 * every language; the exception's message is the English text, for logs.
 */
class EngineException(val text: LocalizedText, cause: Throwable? = null) : Exception(text.english, cause)
