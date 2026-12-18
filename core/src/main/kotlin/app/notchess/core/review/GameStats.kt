package app.notchess.core.review

import app.notchess.core.Move
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.coach.Accuracy
import app.notchess.core.coach.MoveQuality

/** The parts of a game the report rates for each side, as chess sites do. */
enum class GameSkill { OPENING, TACTICS, STRATEGY, ENDGAME }

/** How a side did in one part of the game: the accuracy of its moves there, and its mark. */
data class SkillMark(val accuracy: Double, val moves: Int) {
    /** The mark, drawn with the icon of a move of that quality. */
    val quality: MoveQuality
        get() = when {
            accuracy >= 90.0 -> MoveQuality.BEST
            accuracy >= 75.0 -> MoveQuality.GOOD
            accuracy >= 60.0 -> MoveQuality.INACCURACY
            accuracy >= 40.0 -> MoveQuality.MISTAKE
            else -> MoveQuality.BLUNDER
        }
}

/** Where the middlegame and the endgame begin (plies; the game's length if never reached). */
data class GamePhases(val middlegame: Int, val endgame: Int)

/**
 * The report's advanced stats, from the stored analysis (no engine): each side's accuracy
 * in the opening, in the tactical and the quiet moves after it, and in the endgame.
 */
object GameStats {
    /** Fewer moves than this in a part: no mark, the part hardly happened. */
    const val MIN_MOVES = 3

    /** The opening ends at the latest after this many plies (move 15). */
    const val LONGEST_OPENING = 30

    /**
     * The phases, as Lichess divides a game: the middlegame begins when the pieces thin out
     * (ten pieces or fewer besides kings and pawns) or a back rank empties (fewer than four
     * of its side's pieces on it), and at move 15 at the latest; the endgame, when six pieces
     * or fewer remain besides kings and pawns.
     */
    fun phases(positions: List<Position>): GamePhases {
        val plies = (positions.size - 1).coerceAtLeast(0)
        var middlegame = plies
        var endgame = plies
        for ((index, position) in positions.withIndex()) {
            val pieces = piecesOf(position)
            if (middlegame == plies && (pieces <= 10 || backRankSparse(position) || index >= LONGEST_OPENING)) middlegame = index
            if (pieces <= 6) {
                endgame = index
                break
            }
        }
        return GamePhases(middlegame.coerceAtMost(endgame), endgame)
    }

    /** [side]'s mark in each part of the game; null where it played fewer than [MIN_MOVES] judged moves. */
    fun skills(record: GameRecord, side: Side, positions: List<Position> = record.positions()): Map<GameSkill, SkillMark?> {
        val phases = phases(positions)
        val moves = record.notes.entries
            .filter { (ply, note) -> ply < positions.size - 1 && record.sideOf(ply) == side && note.accuracy != null }
            .sortedBy { it.key }
        fun mark(plies: List<Map.Entry<Int, MoveNote>>): SkillMark? =
            plies.takeIf { it.size >= MIN_MOVES }?.let { list -> SkillMark(Accuracy.ofGame(list.map { it.value.accuracy!! }), list.size) }
        val afterOpening = moves.filter { it.key >= phases.middlegame }
        val (tactical, quiet) = afterOpening.partition { (ply, note) -> isTactical(positions[ply], record.moves[ply], note) }
        return mapOf(
            GameSkill.OPENING to mark(moves.filter { it.key < phases.middlegame }),
            GameSkill.TACTICS to mark(tactical),
            GameSkill.STRATEGY to mark(quiet),
            GameSkill.ENDGAME to mark(moves.filter { it.key >= phases.endgame }),
        )
    }

    /**
     * A move where tactics were at stake: the move played, the best one or the reply it
     * allowed was forcing (a capture, a check, a promotion), or the move was brilliant,
     * great or a missed chance.
     */
    fun isTactical(before: Position, played: Move, note: MoveNote): Boolean {
        if (note.quality == MoveQuality.BRILLIANT || note.quality == MoveQuality.GREAT || note.quality == MoveQuality.MISS) return true
        if (forcing(before, played) || note.best?.let { forcing(before, it) } == true) return true
        val after = before.takeIf { it.isLegal(played) }?.play(played) ?: return false
        return note.refutation?.let { forcing(after, it) } == true
    }

    private fun forcing(position: Position, move: Move): Boolean {
        if (!position.isLegal(move)) return false
        return move.promotion != null || position.isCapture(move) || position.play(move).inCheck
    }

    /** Knights, bishops, rooks and queens of both sides. */
    private fun piecesOf(position: Position): Int = (0 until 64).count { square ->
        val type = position.pieceAt(square)?.type
        type != null && type != PieceType.PAWN && type != PieceType.KING
    }

    private fun backRankSparse(position: Position): Boolean {
        fun own(rank: Int, side: Side) = (0 until 8).count { file -> position.pieceAt(Squares.of(file, rank))?.side == side }
        return own(0, Side.WHITE) < 4 || own(7, Side.BLACK) < 4
    }
}
