package app.chesscoach.core.engine

import app.chesscoach.core.Move
import app.chesscoach.core.coach.Score

/** Limites d'une recherche : la première atteinte arrête le moteur. */
data class SearchLimits(
    val depth: Int? = null,
    val moveTimeMs: Int? = null,
    val nodes: Long? = null,
) {
    init {
        require(depth != null || moveTimeMs != null || nodes != null) { "Une recherche a besoin d'au moins une limite" }
    }

    /** Commande UCI « go » correspondante. */
    fun goCommand(): String = buildString {
        append("go")
        depth?.let { append(" depth ").append(it) }
        nodes?.let { append(" nodes ").append(it) }
        moveTimeMs?.let { append(" movetime ").append(it) }
    }
}

/**
 * Une recherche à lancer : la position (FEN de départ + coups UCI), les limites et les
 * options UCI voulues pendant cette recherche (le moteur n'envoie que celles qui changent).
 */
data class SearchRequest(
    val startFen: String?,
    val moves: List<String>,
    val limits: SearchLimits,
    val options: Map<String, String> = emptyMap(),
)

/** Une variante trouvée par le moteur ; le score est du point de vue du camp au trait. */
data class PvLine(val rank: Int, val depth: Int, val score: Score, val moves: List<Move>) {
    val firstMove: Move? get() = moves.firstOrNull()
}

/** Résultat d'une recherche : le coup choisi et les variantes, de la meilleure à la moins bonne. */
data class SearchResult(val bestMove: Move?, val lines: List<PvLine>) {
    val best: PvLine? get() = lines.firstOrNull()
    val score: Score? get() = best?.score
    val depth: Int get() = best?.depth ?: 0
}

/**
 * Permet d'arrêter une recherche en cours depuis un autre fil : le moteur renvoie alors
 * aussitôt son meilleur coup et les variantes trouvées jusque-là.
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

/** Ce dont le coach a besoin d'un moteur d'échecs. */
interface ChessEngine : AutoCloseable {
    val name: String

    /** Lance une recherche et attend le meilleur coup. Annuler la coroutine arrête le moteur. */
    suspend fun search(request: SearchRequest, stop: StopSignal? = null): SearchResult

    /** Prévient le moteur qu'une nouvelle partie commence (vide sa table de hachage). */
    suspend fun newGame()
}

/** Démarre un moteur prêt à chercher. */
fun interface EngineFactory {
    suspend fun start(): ChessEngine
}

class EngineException(message: String, cause: Throwable? = null) : Exception(message, cause)
