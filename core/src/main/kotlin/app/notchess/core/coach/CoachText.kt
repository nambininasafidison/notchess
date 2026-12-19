package app.notchess.core.coach

import app.notchess.core.Language
import app.notchess.core.Move
import app.notchess.core.PieceType
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.core.Squares

/** Tone of a text fragment: the best move in green, the opponent's threat in orange. */
enum class Emphasis { PLAIN, GOOD, THREAT }

data class TextPart(val text: String, val emphasis: Emphasis = Emphasis.PLAIN)

/**
 * The coach's sentences: one or two short ones that say what to play and what to fear.
 * The board shows the rest with arrows. Moves are written in [language]'s notation.
 */
object CoachText {
    /**
     * @param before position before the move.
     * @param after position after that move.
     * @param about null when the move is the player's, who is spoken to ("you"); else the
     *   side that played it, named in the third person (the opponent's moves, the free board).
     */
    fun explain(before: Position, after: Position, judgement: MoveJudgement, language: Language, about: Side? = null): List<TextPart> {
        fun plain(english: String, french: String) = TextPart(language.pick(english, french))
        if (after.isCheckmate) return listOf(plain("Checkmate!", "Échec et mat !"))
        val best = judgement.bestMove?.takeIf { before.isLegal(it) }
        val played = judgement.played
        return when (judgement.quality) {
            MoveQuality.BRILLIANT -> listOf(
                TextPart(language.pick("Brilliant sacrifice! ", "Sacrifice brillant ! "), Emphasis.GOOD),
                if (about == null) {
                    plain(
                        "You give up material, and Stockfish confirms it's the right call.",
                        "Tu donnes du matériel, et Stockfish confirme que c'est le bon choix.",
                    )
                } else {
                    plain(
                        "${sideName(about, Language.ENGLISH, capital = true)} gives up material, and Stockfish confirms it's the right call.",
                        "${sideName(about, Language.FRENCH, capital = true)} donnent du matériel, et Stockfish confirme que c'est le bon choix.",
                    )
                },
            )
            MoveQuality.GREAT -> listOf(
                TextPart(language.pick("Great move! ", "Coup remarquable ! "), Emphasis.GOOD),
                plain("Every other move was clearly weaker.", "Tous les autres coups étaient nettement moins bons."),
            )
            MoveQuality.BEST -> listOf(plain("That's Stockfish's move.", "C'est le coup de Stockfish."))
            MoveQuality.BOOK -> listOf(plain("A known opening move.", "Un coup connu de la théorie des ouvertures."))
            MoveQuality.EXCELLENT -> if (best != null && best != played && judgement.winPercentLoss < 0.5) {
                listOf(
                    plain("As strong as ", "Aussi fort que "),
                    good(before, best, language),
                    plain(", Stockfish's choice.", ", le choix de Stockfish."),
                )
            } else if (best != null && best != played) {
                listOf(
                    plain("Almost perfect: ", "Presque parfait : "),
                    good(before, best, language),
                    plain(" was only slightly stronger.", " était à peine plus fort."),
                )
            } else {
                listOf(plain("Almost perfect.", "Presque parfait."))
            }
            MoveQuality.GOOD -> if (best != null && best != played) {
                listOf(
                    plain("Good. ", "Bien. "),
                    good(before, best, language),
                    plain(" was a bit more precise.", " était un peu plus précis."),
                )
            } else {
                listOf(plain("Good.", "Bien."))
            }
            MoveQuality.INACCURACY, MoveQuality.MISTAKE, MoveQuality.MISS, MoveQuality.BLUNDER -> buildList {
                if (judgement.quality == MoveQuality.MISS) add(plain("Missed chance. ", "Occasion manquée. "))
                if (best != null) addAll(aboutBest(before, best, language, about))
                val refutation = judgement.refutation?.takeIf { after.isLegal(it) }
                if (refutation != null) {
                    addAll(aboutThreat(after, refutation, judgement.scoreAfter.negate(), leadingSpace = best != null, language, about))
                }
                if (best == null && refutation == null) {
                    add(
                        if (about == null) {
                            plain("This move hurts your position.", "Ce coup abîme ta position.")
                        } else {
                            plain(
                                "This move hurts ${sideName(about, Language.ENGLISH)}'s position.",
                                "Ce coup abîme la position ${ofSide(about)}.",
                            )
                        },
                    )
                }
            }
        }
    }

    /** "White", "les Blancs"; with [capital], "Les Blancs" to start a sentence. */
    fun sideName(side: Side, language: Language, capital: Boolean = false): String {
        val name = if (side == Side.WHITE) language.pick("White", "les Blancs") else language.pick("Black", "les Noirs")
        return if (capital) name.replaceFirstChar { it.uppercase() } else name
    }

    /** "des Blancs", "des Noirs". */
    private fun ofSide(side: Side) = if (side == Side.WHITE) "des Blancs" else "des Noirs"

    private fun aboutBest(before: Position, best: Move, language: Language, about: Side?): List<TextPart> {
        val next = before.play(best)
        val san = good(before, best, language)
        val end = TextPart(".")
        val subject = about?.let { sideName(it, Language.ENGLISH) } ?: "You"
        if (next.isCheckmate) return listOf(TextPart(language.pick("$subject had mate: ", "Il y avait mat : ")), san, end)
        val captured = before.capturedPiece(best)
        if (captured != null) {
            val enPassant = before.pieceAt(best.to) == null
            val square = Squares.name(best.to)
            val lead = if (language == Language.FRENCH) {
                val target = if (enPassant) definiteFrench(captured.type) else "${definiteFrench(captured.type)} $square"
                "${target.replaceFirstChar { it.uppercase() }} était à prendre : "
            } else {
                val name = englishName(captured.type)
                if (enPassant) "$subject could take the $name: " else "$subject could take the $name on $square: "
            }
            return listOf(TextPart(lead), san, end)
        }
        return listOf(TextPart(language.pick("The best move was ", "Le meilleur coup était ")), san, end)
    }

    private fun aboutThreat(after: Position, reply: Move, opponentScore: Score, leadingSpace: Boolean, language: Language, about: Side?): List<TextPart> {
        val lead = if (leadingSpace) " " else ""
        val now = TextPart(lead + language.pick("Now ", "Maintenant "))
        val san = TextPart(after.toSan(reply, language.notation), Emphasis.THREAT)
        if (opponentScore is Score.Mate && opponentScore.moves > 0) {
            return if (opponentScore.moves == 1) {
                listOf(now, san, TextPart(language.pick(" is checkmate.", " fait mat.")))
            } else {
                val moves = opponentScore.moves
                listOf(now, san, TextPart(language.pick(" starts a mate in $moves.", " lance un mat en $moves.")))
            }
        }
        val captured = after.capturedPiece(reply)
        if (captured != null) {
            val taken = if (about == null) {
                language.pick(" takes your ${englishName(captured.type)}.", " prend ${possessiveFrench(captured.type)}.")
            } else {
                language.pick(" takes the ${englishName(captured.type)}.", " prend ${definiteFrench(captured.type)}.")
            }
            return listOf(now, san, TextPart(taken))
        }
        return listOf(TextPart(lead + language.pick("Watch out for ", "Attention à ")), san, TextPart("."))
    }

    private fun good(position: Position, move: Move, language: Language) =
        TextPart(position.toSan(move, language.notation), Emphasis.GOOD)

    private fun englishName(type: PieceType): String = when (type) {
        PieceType.PAWN -> "pawn"
        PieceType.KNIGHT -> "knight"
        PieceType.BISHOP -> "bishop"
        PieceType.ROOK -> "rook"
        PieceType.QUEEN -> "queen"
        PieceType.KING -> "king"
    }

    private fun definiteFrench(type: PieceType): String = when (type) {
        PieceType.PAWN -> "le pion"
        PieceType.KNIGHT -> "le cavalier"
        PieceType.BISHOP -> "le fou"
        PieceType.ROOK -> "la tour"
        PieceType.QUEEN -> "la dame"
        PieceType.KING -> "le roi"
    }

    private fun possessiveFrench(type: PieceType): String = when (type) {
        PieceType.PAWN -> "ton pion"
        PieceType.KNIGHT -> "ton cavalier"
        PieceType.BISHOP -> "ton fou"
        PieceType.ROOK -> "ta tour"
        PieceType.QUEEN -> "ta dame"
        PieceType.KING -> "ton roi"
    }
}
