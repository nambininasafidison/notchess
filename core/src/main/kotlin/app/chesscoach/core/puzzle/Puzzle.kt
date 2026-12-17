package app.chesscoach.core.puzzle

import app.chesscoach.core.Move
import app.chesscoach.core.Position
import app.chesscoach.core.Side

/**
 * A tactics puzzle in the Lichess format: [fen] is the position before the
 * opponent's move, [moves] starts with that move and continues with the solution
 * (player, opponent, player, ...).
 */
data class Puzzle(
    val id: String,
    val fen: String,
    val moves: List<Move>,
    val rating: Int,
    val themes: List<String>,
) {
    init {
        require(moves.size >= 2) { "a puzzle needs a setup move and at least one solution move" }
    }

    /** Position before the opponent's setup move. */
    val setup: Position by lazy { Position.fromFen(fen) }

    /** The opponent's move that creates the puzzle. */
    val setupMove: Move get() = moves.first()

    /** Position the player has to solve. */
    val start: Position by lazy { setup.play(setupMove) }

    val playerSide: Side get() = start.sideToMove

    /** Moves after the setup move: the player's, then the opponent's replies. */
    val solution: List<Move> get() = moves.subList(1, moves.size)

    /** How many moves the player has to find. */
    val playerMoveCount: Int get() = (solution.size + 1) / 2

    /** True when every move is legal from [fen]: guards against a corrupt pack. */
    fun isValid(): Boolean = runCatching {
        if (setup.toFen().substringBefore(' ') != fen.substringBefore(' ')) return false
        var position = setup
        for (move in moves) {
            if (!position.isLegal(move)) return false
            position = position.play(move)
        }
        true
    }.getOrDefault(false)

    /** One line of the app's pack, the inverse of [parse]. */
    fun encode(): String = listOf(id, fen, moves.joinToString(" ") { it.uci }, rating, themes.joinToString(" ")).joinToString(",")

    companion object {
        const val HEADER = "id,fen,moves,rating,themes"

        /**
         * Parses one line of the app's pack (`id,fen,moves,rating,themes`, moves and
         * themes separated by spaces). Returns null for the header or a malformed line.
         */
        fun parse(line: String): Puzzle? {
            val fields = line.trim().split(',')
            if (fields.size != 5 || fields[0] == "id") return null
            return runCatching {
                Puzzle(
                    id = fields[0],
                    fen = fields[1],
                    moves = fields[2].split(' ').filter { it.isNotBlank() }.map(Move::fromUci),
                    rating = fields[3].toInt(),
                    themes = fields[4].split(' ').filter { it.isNotBlank() },
                )
            }.getOrNull()
        }
    }
}
