package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.PieceType
import app.chesscoach.core.Position
import app.chesscoach.core.Side

/**
 * Le coup brillant (!!) : un vrai sacrifice que Stockfish approuve.
 *
 * Il faut tout à la fois :
 * - le meilleur coup, ou presque (moins de 2 points de chances de gain perdus) ;
 * - un sacrifice : dans la meilleure suite adverse, tu perds au moins 2 points de matériel
 *   (une pièce contre un pion, la qualité…), pas un simple pion de gambit ;
 * - un choix : un autre bon coup ne perdait pas ce matériel (sinon la perte était forcée) ;
 * - une position correcte ensuite, et pas déjà gagnée d'avance sans le sacrifice
 *   (sauf si le sacrifice mène au mat).
 */
object Brilliance {
    /** Perte de matériel minimale pour parler de sacrifice (en pions). */
    const val MIN_SACRIFICE = 2

    /** Suite analysée au plus (coups des deux camps). */
    private const val MAX_PLIES = 10

    /**
     * @param before position avant le coup du joueur.
     * @param scoreBefore évaluation avant le coup, du point de vue du joueur.
     * @param reply meilleure suite adverse après le coup (variante principale du moteur).
     * @param alternatives autres variantes du moteur dans la position de départ, chacune
     *   commençant par un coup du joueur différent du coup joué.
     */
    fun isBrilliant(
        before: Position,
        judgement: MoveJudgement,
        scoreBefore: Score,
        reply: List<Move>,
        alternatives: List<List<Move>>,
    ): Boolean {
        if (judgement.quality != MoveQuality.BEST && judgement.quality != MoveQuality.EXCELLENT) return false
        if (before.legalMoves.size < 2) return false
        val matingAttack = scoreBefore is Score.Mate && scoreBefore.moves > 0
        if (!matingAttack && judgement.winBefore >= 90.0) return false
        if (judgement.winAfter < 45.0) return false
        if (materialLoss(before, listOf(judgement.played) + reply) < MIN_SACRIFICE) return false
        // Si les autres coups perdaient aussi ce matériel, ce n'était pas un choix.
        val others = alternatives.filter { it.isNotEmpty() && it.first() != judgement.played }
        return others.isEmpty() || others.any { materialLoss(before, it) < MIN_SACRIFICE }
    }

    /**
     * Matériel perdu par le camp au trait de [start] en jouant [line] (son coup, puis la
     * réponse, etc.), mesuré quand la position se calme : après deux coups sans prise, ou à la
     * fin de la suite, en s'arrêtant toujours après un coup adverse. Négatif s'il en gagne.
     */
    fun materialLoss(start: Position, line: List<Move>): Int {
        val side = start.sideToMove
        var moves = line.take(MAX_PLIES)
        if (moves.size % 2 == 1) moves = moves.dropLast(1)
        var position = start
        var calm = 1
        for (move in moves) {
            if (!position.isLegal(move)) break
            val capture = position.isCapture(move)
            position = position.play(move)
            if (capture) {
                calm = 1
            } else {
                calm--
                if (calm < 0) break
            }
        }
        return balance(start, side) - balance(position, side)
    }

    /** Matériel de [side] moins celui de l'adversaire (pion 1, cavalier et fou 3, tour 5, dame 9). */
    fun balance(position: Position, side: Side): Int {
        var total = 0
        for (square in 0 until 64) {
            val piece = position.pieceAt(square) ?: continue
            val value = when (piece.type) {
                PieceType.PAWN -> 1
                PieceType.KNIGHT, PieceType.BISHOP -> 3
                PieceType.ROOK -> 5
                PieceType.QUEEN -> 9
                PieceType.KING -> 0
            }
            total += if (piece.side == side) value else -value
        }
        return total
    }
}
