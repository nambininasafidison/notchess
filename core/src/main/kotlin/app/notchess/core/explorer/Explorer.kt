package app.notchess.core.explorer

import app.notchess.core.Move
import app.notchess.core.Outcome
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.online.Json
import app.notchess.core.online.array
import app.notchess.core.online.asObject
import app.notchess.core.online.int
import app.notchess.core.online.long
import app.notchess.core.online.obj
import app.notchess.core.online.string
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.core.review.Opening
import app.notchess.core.review.OpeningBook
import java.net.URLEncoder
import kotlin.math.roundToInt

/** How the games through a position ended: White's wins, draws, Black's wins. */
data class Results(val white: Long = 0, val draws: Long = 0, val black: Long = 0) {
    val total: Long get() = white + draws + black

    /** Shares in whole percents that add up to 100 (none without games). */
    fun percents(): Triple<Int, Int, Int> {
        if (total == 0L) return Triple(0, 0, 0)
        val w = (white * 100.0 / total).roundToInt()
        val b = (black * 100.0 / total).roundToInt()
        return Triple(w, (100 - w - b).coerceAtLeast(0), b)
    }

    /** The score of [side] (wins plus half the draws) over the games, from 0 to 1; null without games. */
    fun scoreOf(side: Side): Double? {
        if (total == 0L) return null
        val wins = if (side == Side.WHITE) white else black
        return (wins + draws / 2.0) / total
    }

    operator fun plus(other: Results) = Results(white + other.white, draws + other.draws, black + other.black)

    companion object {
        fun of(outcome: Outcome): Results = when (outcome) {
            Outcome.WHITE_WINS -> Results(white = 1)
            Outcome.DRAW -> Results(draws = 1)
            Outcome.BLACK_WINS -> Results(black = 1)
        }
    }
}

/** A move played from a position, with the results of the games that went on with it. */
data class ExplorerMove(
    val move: Move,
    val results: Results,
    /** Average rating of the players who chose it, when the database knows it. */
    val averageRating: Int? = null,
)

/** What a database knows of a position: the results of its games, the moves played from it (the most played first), its opening. */
data class PositionStats(
    val results: Results,
    val moves: List<ExplorerMove>,
    val opening: Opening? = null,
) {
    val isEmpty: Boolean get() = results.total == 0L && moves.isEmpty()

    companion object {
        val EMPTY = PositionStats(Results(), emptyList())
    }
}

/**
 * The masters database of the Lichess opening explorer (https://lichess.org/api#tag/Opening-Explorer):
 * over-the-board games between titled and strong rated players since 1952. Lichess asks
 * for a signed-in account: the request carries the player's Lichess token.
 */
object MastersExplorer {
    const val HOST = "https://explorer.lichess.org"

    /** Most played moves asked for. */
    const val MOVES = 10

    fun url(position: Position, moves: Int = MOVES): String =
        "$HOST/masters?fen=${URLEncoder.encode(position.toFen(), "UTF-8")}&moves=$moves&topGames=0"

    /** The answer of [url] for [position]; null if it cannot be read. Moves that are not legal there are left out. */
    fun parse(json: String, position: Position): PositionStats? {
        val root = Json.parseObject(json) ?: return null
        val moves = root.array("moves").orEmpty().mapNotNull { entry ->
            val m = entry.asObject() ?: return@mapNotNull null
            val move = m.string("uci")?.let { runCatching { Move.fromUci(it) }.getOrNull() } ?: return@mapNotNull null
            val legal = position.legalMoves.firstOrNull { it == move } ?: castlingFromKingTakesRook(position, move) ?: return@mapNotNull null
            ExplorerMove(legal, results(m), m.int("averageRating")?.takeIf { it > 0 })
        }
        val opening = root.obj("opening")?.let { o ->
            val eco = o.string("eco")
            val name = o.string("name")
            if (eco != null && name != null) Opening(eco, name) else null
        }
        return PositionStats(results(root), moves, opening)
    }

    private fun results(o: Map<String, Any?>) = Results(o.long("white") ?: 0, o.long("draws") ?: 0, o.long("black") ?: 0)

    // Lichess writes castling as the king taking its rook (e1h1); the board knows it as e1g1.
    private fun castlingFromKingTakesRook(position: Position, move: Move): Move? {
        val from = move.uci.substring(0, 2)
        val to = move.uci.substring(2, 4)
        val replacement = when ("$from$to") {
            "e1h1" -> "e1g1"
            "e1a1" -> "e1c1"
            "e8h8" -> "e8g8"
            "e8a8" -> "e8c8"
            else -> return null
        }
        return position.legalMoves.firstOrNull { it.uci == replacement }
    }
}

/**
 * The player's own games by position, for the explorer: which of them went through a
 * position, how they ended and how they went on. Positions are matched whatever the move
 * order (placement, side to move and castling); the free board, where the phone's owner
 * plays both sides, is left out.
 */
class OwnGames(games: List<GameRecord>, private val maxPlies: Int = MAX_PLIES) {
    private class Step(val record: GameRecord, val next: Move?)

    private val byPosition = HashMap<String, MutableList<Step>>()

    init {
        for (record in games) {
            if (record.kind == GameKind.FREE_BOARD) continue
            val positions = record.positions()
            val last = minOf(positions.size - 1, maxPlies)
            for (ply in 0..last) {
                byPosition.getOrPut(OpeningBook.keyOf(positions[ply])) { ArrayList() } += Step(record, record.moves.getOrNull(ply).takeIf { ply < positions.size - 1 })
            }
        }
    }

    /** The player's games through [position]: their results and the moves played next, the most played first. */
    fun stats(position: Position): PositionStats {
        val steps = byPosition[OpeningBook.keyOf(position)].orEmpty()
        // A game going twice through the same position counts once.
        val games = steps.distinctBy { it.record.id }
        val results = games.fold(Results()) { sum, step -> sum + Results.of(step.record.result.outcome) }
        val moves = games.filter { it.next != null }
            .groupBy { it.next!! }
            .map { (move, list) -> ExplorerMove(move, list.fold(Results()) { sum, step -> sum + Results.of(step.record.result.outcome) }) }
            .filter { position.isLegal(it.move) }
            .sortedByDescending { it.results.total }
        return PositionStats(results, moves, OpeningBook.standard.nameOf(position))
    }

    /** The player's games with [side], for building a repertoire from them. */
    fun gamesWith(side: Side): List<GameRecord> =
        byPosition[OpeningBook.keyOf(Position.START)].orEmpty().map { it.record }.distinctBy { it.id }.filter { it.playerSide == side }

    companion object {
        /** Positions indexed in each game: the opening and the start of the middlegame. */
        const val MAX_PLIES = 30
    }
}
