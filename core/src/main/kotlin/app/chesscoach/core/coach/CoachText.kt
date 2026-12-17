package app.chesscoach.core.coach

import app.chesscoach.core.Move
import app.chesscoach.core.Notation
import app.chesscoach.core.PieceType
import app.chesscoach.core.Position
import app.chesscoach.core.Squares

/** Ton d'un morceau de phrase : le meilleur coup en vert, la menace adverse en orange. */
enum class Emphasis { PLAIN, GOOD, THREAT }

data class TextPart(val text: String, val emphasis: Emphasis = Emphasis.PLAIN)

/**
 * Les phrases du coach : une ou deux, courtes, qui disent quoi jouer et quoi craindre.
 * L'échiquier montre le reste avec des flèches.
 */
object CoachText {
    /**
     * @param before position avant le coup du joueur.
     * @param after position après son coup (c'est à l'adversaire).
     */
    fun explain(before: Position, after: Position, judgement: MoveJudgement): List<TextPart> {
        if (after.isCheckmate) return listOf(TextPart("Échec et mat !"))
        val best = judgement.bestMove?.takeIf { before.isLegal(it) }
        val played = judgement.played
        return when (judgement.quality) {
            MoveQuality.BRILLIANT -> listOf(
                TextPart("Sacrifice brillant ! ", Emphasis.GOOD),
                TextPart("Tu donnes du matériel, et Stockfish confirme que c'est le bon choix."),
            )
            MoveQuality.BEST -> listOf(TextPart("C'est le coup de Stockfish."))
            MoveQuality.EXCELLENT -> if (best != null && best != played && judgement.winPercentLoss < 0.5) {
                listOf(TextPart("Aussi fort que "), good(before, best), TextPart(", le choix de Stockfish."))
            } else if (best != null && best != played) {
                listOf(TextPart("Presque parfait : "), good(before, best), TextPart(" était à peine plus fort."))
            } else {
                listOf(TextPart("Presque parfait."))
            }
            MoveQuality.GOOD -> if (best != null && best != played) {
                listOf(TextPart("Bien. "), good(before, best), TextPart(" était un peu plus précis."))
            } else {
                listOf(TextPart("Bien."))
            }
            else -> buildList {
                if (best != null) addAll(aboutBest(before, best))
                val refutation = judgement.refutation?.takeIf { after.isLegal(it) }
                if (refutation != null) addAll(aboutThreat(after, refutation, judgement.scoreAfter.negate(), leadingSpace = best != null))
                if (isEmpty()) add(TextPart("Ce coup abîme ta position."))
            }
        }
    }

    private fun aboutBest(before: Position, best: Move): List<TextPart> {
        val next = before.play(best)
        if (next.isCheckmate) return listOf(TextPart("Il y avait mat : "), good(before, best), TextPart("."))
        val captured = before.capturedPiece(best)
        if (captured != null) {
            val enPassant = before.pieceAt(best.to) == null
            val target = if (enPassant) definite(captured.type) else "${definite(captured.type)} ${Squares.name(best.to)}"
            return listOf(TextPart("${target.replaceFirstChar { it.uppercase() }} était à prendre : "), good(before, best), TextPart("."))
        }
        return listOf(TextPart("Le meilleur coup était "), good(before, best), TextPart("."))
    }

    private fun aboutThreat(after: Position, reply: Move, opponentScore: Score, leadingSpace: Boolean): List<TextPart> {
        val lead = if (leadingSpace) " " else ""
        val san = TextPart(after.toSan(reply, Notation.FRENCH), Emphasis.THREAT)
        if (opponentScore is Score.Mate && opponentScore.moves > 0) {
            return if (opponentScore.moves == 1) {
                listOf(TextPart("${lead}Maintenant "), san, TextPart(" fait mat."))
            } else {
                listOf(TextPart("${lead}Maintenant "), san, TextPart(" lance un mat en ${opponentScore.moves}."))
            }
        }
        val captured = after.capturedPiece(reply)
        if (captured != null) {
            return listOf(TextPart("${lead}Maintenant "), san, TextPart(" prend ${possessive(captured.type)}."))
        }
        return listOf(TextPart("${lead}Attention à "), san, TextPart("."))
    }

    private fun good(position: Position, move: Move) = TextPart(position.toSan(move, Notation.FRENCH), Emphasis.GOOD)

    private fun definite(type: PieceType): String = when (type) {
        PieceType.PAWN -> "le pion"
        PieceType.KNIGHT -> "le cavalier"
        PieceType.BISHOP -> "le fou"
        PieceType.ROOK -> "la tour"
        PieceType.QUEEN -> "la dame"
        PieceType.KING -> "le roi"
    }

    private fun possessive(type: PieceType): String = when (type) {
        PieceType.PAWN -> "ton pion"
        PieceType.KNIGHT -> "ton cavalier"
        PieceType.BISHOP -> "ton fou"
        PieceType.ROOK -> "ta tour"
        PieceType.QUEEN -> "ta dame"
        PieceType.KING -> "ton roi"
    }
}
