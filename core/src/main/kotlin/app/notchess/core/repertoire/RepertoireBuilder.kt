package app.notchess.core.repertoire

import app.notchess.core.Move
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.core.review.OpeningBook

/**
 * A repertoire drawn from the player's own games: what they played most often in each
 * position with a colour, against the replies they met at least [minGames] times.
 */
object RepertoireBuilder {
    /** Moves of each side in a suggested line, at most. */
    const val DEPTH_PLIES = 12

    /** Lines suggested for one colour, at most. */
    const val MAX_LINES = 8

    /** Games a reply must have been met in to get its line. */
    const val MIN_GAMES = 2

    /**
     * The lines of the player's games with [side]: from the start, their most played move
     * whenever they were to move, and each reply met in [minGames] games or more. Lines
     * already in [existing] are left out.
     */
    fun fromGames(
        games: List<GameRecord>,
        side: Side,
        now: Long,
        existing: Repertoire = Repertoire(),
        depth: Int = DEPTH_PLIES,
        minGames: Int = MIN_GAMES,
        maxLines: Int = MAX_LINES,
    ): List<RepertoireLine> {
        // Every game with [side] from the usual start, as positions with the move played from each.
        val start = OpeningBook.keyOf(Position.START)
        val played = HashMap<String, LinkedHashMap<Move, Int>>()
        for (record in games) {
            if (record.playerSide != side || record.kind == GameKind.FREE_BOARD) continue
            if (OpeningBook.keyOf(record.startPosition) != start) continue
            val positions = record.positions()
            for (ply in 0 until minOf(depth, positions.size - 1)) {
                val counts = played.getOrPut(OpeningBook.keyOf(positions[ply])) { LinkedHashMap() }
                counts[record.moves[ply]] = (counts[record.moves[ply]] ?: 0) + 1
            }
        }
        val lines = ArrayList<List<Move>>()
        fun walk(position: Position, path: List<Move>) {
            if (lines.size >= maxLines) return
            val counts = played[OpeningBook.keyOf(position)].orEmpty()
            val next: List<Move> = if (path.size >= depth) {
                emptyList()
            } else if (position.sideToMove == side) {
                // The player's habit: their most played move, if they played it twice.
                listOfNotNull(counts.entries.filter { it.value >= minGames }.maxByOrNull { it.value }?.key)
            } else {
                counts.entries.filter { it.value >= minGames }.sortedByDescending { it.value }.map { it.key }
            }.filter { position.isLegal(it) }
            if (next.isEmpty()) {
                // A line ends with the player's own move: it has something to train.
                val trimmed = if (path.isNotEmpty() && path.size % 2 == (if (side == Side.WHITE) 0 else 1)) path.dropLast(1) else path
                if (trimmed.isNotEmpty() && lines.none { it.size >= trimmed.size && it.subList(0, trimmed.size) == trimmed }) lines += trimmed
                return
            }
            for (move in next) walk(position.play(move), path + move)
        }
        walk(Position.START, emptyList())
        var repertoire = existing
        val found = ArrayList<RepertoireLine>()
        for (moves in lines) {
            val line = RepertoireLine(side, moves, now)
            val with = repertoire.with(line)
            if (with === repertoire) continue
            repertoire = with
            found += line
        }
        return found
    }
}
