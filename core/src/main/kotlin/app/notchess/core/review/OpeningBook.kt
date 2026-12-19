package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.Position

/** A named opening: its ECO code and name ("C50", "Italian Game"). */
data class Opening(val eco: String, val name: String)

/**
 * The known opening positions, from the Lichess opening list (lichess-org/chess-openings,
 * CC0): every position along the named lines. A move is theory while the game stays on
 * them; the game's opening is the last named position it went through.
 */
class OpeningBook(lines: Sequence<String>) {
    private val positions = HashMap<String, Opening?>()

    init {
        for (line in lines) {
            if (line.isBlank() || line.startsWith("#")) continue
            val parts = line.split('\t')
            positions[parts[0]] = if (parts.size >= 3) Opening(parts[1], parts[2]) else null
        }
    }

    val size: Int get() = positions.size

    /** True if [position] lies on a known opening line. */
    fun contains(position: Position): Boolean = keyOf(position) in positions

    /** The opening named after [position] itself, if it has a name. */
    fun nameOf(position: Position): Opening? = positions[keyOf(position)]

    /** The moves from [position] that stay on a known opening line, with the opening each one reaches when it has a name. */
    fun theoryMoves(position: Position): List<Pair<Move, Opening?>> =
        position.legalMoves.mapNotNull { move ->
            val next = position.play(move)
            if (contains(next)) move to nameOf(next) else null
        }

    /**
     * How many of the first [moves] played from [start] stay in the book (each position
     * after them is a known one), and the last opening named along the way.
     */
    fun follow(start: Position, moves: List<Move>): BookLine {
        if (start.toFen() != Position.START.toFen()) return BookLine(0, null)
        var position = start
        var plies = 0
        var opening: Opening? = null
        for (move in moves) {
            if (!position.isLegal(move)) break
            position = position.play(move)
            if (!contains(position)) break
            plies++
            nameOf(position)?.let { opening = it }
        }
        return BookLine(plies, opening)
    }

    companion object {
        /** The book shipped with the app (loaded once, on first use). */
        val standard: OpeningBook by lazy {
            val stream = OpeningBook::class.java.getResourceAsStream("openings.tsv")
            stream?.bufferedReader()?.useLines { OpeningBook(it.toList().asSequence()) } ?: OpeningBook(emptySequence())
        }

        /** Placement, side to move and castling rights: move counters and en passant do not matter. */
        fun keyOf(position: Position): String = position.toFen().split(' ').take(3).joinToString(" ")
    }
}

/** How a game followed the book: the number of opening moves known to theory, and the opening's name. */
data class BookLine(val plies: Int, val opening: Opening?)
