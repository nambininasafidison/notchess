package app.notchess.core.repertoire

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.review.Opening
import app.notchess.core.review.OpeningBook
import app.notchess.core.review.ReviewSchedule
import app.notchess.core.review.SpacedRepetition

/**
 * A line of the player's opening repertoire: moves from the starting position, played with
 * [side]. The player's moves along it are theirs to know; the opponent's are the replies
 * prepared.
 */
data class RepertoireLine(val side: Side, val moves: List<Move>, val addedAt: Long) {
    /** The positions along the line: the start, then one after each move (an illegal move ends it). */
    fun positions(): List<Position> {
        val list = arrayListOf(Position.START)
        for (move in moves) {
            val position = list.last()
            if (!position.isLegal(move)) break
            list += position.play(move)
        }
        return list
    }

    /** The last named opening along the line. */
    fun opening(book: OpeningBook = OpeningBook.standard): Opening? = book.follow(Position.START, moves).opening
}

/**
 * A position of the repertoire where the player is to move: a training card. Its [moves]
 * are the player's prepared moves there (one, unless two lines disagree); [path] reaches it.
 */
data class RepertoireCard(val side: Side, val key: String, val path: List<Move>, val moves: Set<Move>) {
    val id: String get() = cardId(side, key)

    companion object {
        fun cardId(side: Side, key: String): String = (if (side == Side.WHITE) "w|" else "b|") + key
    }
}

/** Where a game left the repertoire: at move [ply], by the player (another move than theirs) or by the opponent. */
data class RepertoireExit(
    val ply: Int,
    val byPlayer: Boolean,
    /** What the repertoire had there: the player's own move, or the replies prepared. */
    val expected: List<Move>,
)

/**
 * How a game went along the repertoire: the moves played from it ([followed]), then where
 * it was left ([exit]); no exit when the game stayed on it until the repertoire ran out,
 * or when it did not start from it.
 */
data class RepertoireMatch(val followed: Int, val exit: RepertoireExit?)

/**
 * The player's opening repertoire, for both colours: what they play and what they expect.
 * Positions are matched whatever the move order (placement, side to move and castling).
 */
class Repertoire(val lines: List<RepertoireLine> = emptyList()) {
    // By side, the moves of the lines from each position.
    private val tree: Map<Side, Map<String, LinkedHashSet<Move>>> = buildMap {
        for (side in Side.entries) {
            val nodes = LinkedHashMap<String, LinkedHashSet<Move>>()
            for (line in lines.filter { it.side == side }) {
                val positions = line.positions()
                for (ply in 0 until positions.size - 1) {
                    nodes.getOrPut(OpeningBook.keyOf(positions[ply])) { LinkedHashSet() } += line.moves[ply]
                }
            }
            put(side, nodes)
        }
    }

    val isEmpty: Boolean get() = lines.isEmpty()

    /** The lines played with [side], in the order they were added. */
    fun of(side: Side): List<RepertoireLine> = lines.filter { it.side == side }

    /** The repertoire's moves from [position] for the player with [side]: theirs if they are to move, else the replies prepared. */
    fun movesAt(side: Side, position: Position): Set<Move> = tree[side]?.get(OpeningBook.keyOf(position)).orEmpty()

    /**
     * Every position where the player with [side] is to move along their lines, each once,
     * in the order of the lines.
     */
    fun cards(side: Side): List<RepertoireCard> {
        val seen = LinkedHashMap<String, RepertoireCard>()
        for (line in of(side)) {
            val positions = line.positions()
            for (ply in 0 until positions.size - 1) {
                if (positions[ply].sideToMove != side) continue
                val key = OpeningBook.keyOf(positions[ply])
                if (key !in seen) seen[key] = RepertoireCard(side, key, line.moves.take(ply), movesAt(side, positions[ply]))
            }
        }
        return seen.values.toList()
    }

    /** The cards of [line]: the positions where its player is to move, in order, with their index in the line. */
    fun cardsOf(line: RepertoireLine): List<Pair<Int, RepertoireCard>> {
        val positions = line.positions()
        return (0 until positions.size - 1)
            .filter { positions[it].sideToMove == line.side }
            .map { ply ->
                val key = OpeningBook.keyOf(positions[ply])
                ply to RepertoireCard(line.side, key, line.moves.take(ply), movesAt(line.side, positions[ply]))
            }
    }

    /**
     * How a game of the player with [side], from [start], went along the repertoire. A game
     * that does not start from the usual position never meets it.
     */
    fun match(side: Side, start: Position, moves: List<Move>): RepertoireMatch {
        if (OpeningBook.keyOf(start) != OpeningBook.keyOf(Position.START) || tree[side].isNullOrEmpty()) return RepertoireMatch(0, null)
        var position = start
        for ((ply, move) in moves.withIndex()) {
            val prepared = movesAt(side, position)
            // The repertoire ends here: the game went on beyond the preparation.
            if (prepared.isEmpty()) return RepertoireMatch(ply, null)
            if (move !in prepared) return RepertoireMatch(ply, RepertoireExit(ply, byPlayer = position.sideToMove == side, expected = prepared.toList()))
            if (!position.isLegal(move)) return RepertoireMatch(ply, null)
            position = position.play(move)
        }
        return RepertoireMatch(moves.size, null)
    }

    /**
     * The repertoire with [line] added. A line already there, or the start of one, adds
     * nothing; the lines it extends are replaced by it.
     */
    fun with(line: RepertoireLine): Repertoire {
        if (line.moves.isEmpty()) return this
        if (of(line.side).any { it.moves.size >= line.moves.size && it.moves.subList(0, line.moves.size) == line.moves }) return this
        val kept = lines.filterNot { it.side == line.side && it.moves.size < line.moves.size && line.moves.subList(0, it.moves.size) == it.moves }
        return Repertoire(kept + line)
    }

    /** The repertoire without [line]. */
    fun without(line: RepertoireLine): Repertoire = Repertoire(lines.filterNot { it.side == line.side && it.moves == line.moves })
}

/** Which repertoire lines to train, from the schedule of their cards. */
object RepertoireTraining {
    /** Lines trained in one session at most. */
    const val SESSION_LINES = 5

    /**
     * The schedule of a card: the one saved, or a new card's, due from the time its first
     * line was added.
     */
    fun scheduleOf(card: RepertoireCard, saved: Map<String, ReviewSchedule>, addedAt: Long): ReviewSchedule =
        saved[card.id] ?: SpacedRepetition.new(addedAt)

    /** Cards of the repertoire due at [now], with [side] or both sides. */
    fun dueCards(repertoire: Repertoire, saved: Map<String, ReviewSchedule>, now: Long, side: Side? = null): Int =
        Side.entries.filter { side == null || it == side }.sumOf { s ->
            val firstAdded = firstAddedByCard(repertoire, s)
            repertoire.cards(s).count { scheduleOf(it, saved, firstAdded[it.id] ?: 0L).isDue(now) }
        }

    /**
     * The lines to train now: those with a card due, the longest overdue first, at most
     * [max]; with [all], every line, the ones due first.
     */
    fun plan(
        repertoire: Repertoire,
        saved: Map<String, ReviewSchedule>,
        now: Long,
        side: Side? = null,
        all: Boolean = false,
        max: Int = SESSION_LINES,
    ): List<RepertoireLine> {
        val firstAdded = Side.entries.flatMap { firstAddedByCard(repertoire, it).entries }.associate { it.key to it.value }
        val ranked = repertoire.lines
            .filter { side == null || it.side == side }
            .map { line ->
                val dues = repertoire.cardsOf(line).map { (_, card) -> scheduleOf(card, saved, firstAdded[card.id] ?: line.addedAt) }
                    .filter { it.isDue(now) }
                line to dues.minOfOrNull { it.dueAt }
            }
            .filter { all || it.second != null }
            .sortedWith(compareBy({ it.second ?: Long.MAX_VALUE }, { it.first.addedAt }))
        // Two lines sharing all their due cards would ask the same questions twice: one is enough.
        val asked = HashSet<String>()
        val chosen = ArrayList<RepertoireLine>()
        for ((line, due) in ranked) {
            if (chosen.size >= max) break
            val ids = repertoire.cardsOf(line).map { it.second.id }
            if (!all && due != null && ids.all { it in asked }) continue
            asked += ids
            chosen += line
        }
        return chosen
    }

    private fun firstAddedByCard(repertoire: Repertoire, side: Side): Map<String, Long> {
        val first = HashMap<String, Long>()
        for (line in repertoire.of(side)) {
            for ((_, card) in repertoire.cardsOf(line)) first.merge(card.id, line.addedAt, ::minOf)
        }
        return first
    }
}
