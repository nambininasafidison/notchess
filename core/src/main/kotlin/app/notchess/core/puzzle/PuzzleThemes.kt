package app.notchess.core.puzzle

import app.notchess.core.Language
import app.notchess.core.LocalizedText

/** Lichess puzzle themes and their names in the app, as shown to the player. */
object PuzzleThemes {
    /** Tactical motifs: what the player should learn to spot. */
    val motifs: Map<String, LocalizedText> = linkedMapOf(
        "fork" to LocalizedText("Fork", "Fourchette"),
        "pin" to LocalizedText("Pin", "Clouage"),
        "skewer" to LocalizedText("Skewer", "Enfilade"),
        "discoveredAttack" to LocalizedText("Discovered attack", "Attaque à la découverte"),
        "doubleCheck" to LocalizedText("Double check", "Échec double"),
        "hangingPiece" to LocalizedText("Hanging piece", "Pièce en prise"),
        "trappedPiece" to LocalizedText("Trapped piece", "Pièce piégée"),
        "capturingDefender" to LocalizedText("Removing the defender", "Élimination du défenseur"),
        "deflection" to LocalizedText("Deflection", "Déviation"),
        "attraction" to LocalizedText("Attraction", "Attraction"),
        "clearance" to LocalizedText("Clearance", "Dégagement"),
        "interference" to LocalizedText("Interference", "Interception"),
        "intermezzo" to LocalizedText("In-between move", "Coup intermédiaire"),
        "xRayAttack" to LocalizedText("X-ray attack", "Rayons X"),
        "sacrifice" to LocalizedText("Sacrifice", "Sacrifice"),
        "quietMove" to LocalizedText("Quiet move", "Coup tranquille"),
        "defensiveMove" to LocalizedText("Defensive move", "Coup défensif"),
        "zugzwang" to LocalizedText("Zugzwang", "Zugzwang"),
        "exposedKing" to LocalizedText("Exposed king", "Roi exposé"),
        "kingsideAttack" to LocalizedText("Kingside attack", "Attaque à l'aile roi"),
        "queensideAttack" to LocalizedText("Queenside attack", "Attaque à l'aile dame"),
        "attackingF2F7" to LocalizedText("Attack on f2/f7", "Attaque sur f2/f7"),
        "advancedPawn" to LocalizedText("Advanced pawn", "Pion avancé"),
        "promotion" to LocalizedText("Promotion", "Promotion"),
        "underPromotion" to LocalizedText("Underpromotion", "Sous-promotion"),
        "enPassant" to LocalizedText("En passant", "Prise en passant"),
        "castling" to LocalizedText("Castling", "Roque"),
        "mateIn1" to LocalizedText("Mate in 1", "Mat en 1"),
        "mateIn2" to LocalizedText("Mate in 2", "Mat en 2"),
        "mateIn3" to LocalizedText("Mate in 3", "Mat en 3"),
        "mateIn4" to LocalizedText("Mate in 4", "Mat en 4"),
        "mateIn5" to LocalizedText("Mate in 5 or more", "Mat en 5 ou plus"),
        "backRankMate" to LocalizedText("Back-rank mate", "Mat du couloir"),
        "smotheredMate" to LocalizedText("Smothered mate", "Mat à l'étouffée"),
        "anastasiaMate" to LocalizedText("Anastasia's mate", "Mat d'Anastasia"),
        "arabianMate" to LocalizedText("Arabian mate", "Mat arabe"),
        "bodenMate" to LocalizedText("Boden's mate", "Mat de Boden"),
        "doubleBishopMate" to LocalizedText("Two-bishop mate", "Mat des deux fous"),
        "dovetailMate" to LocalizedText("Dovetail mate", "Mat en queue d'aronde"),
        "hookMate" to LocalizedText("Hook mate", "Mat de l'hameçon"),
    )

    /** Game phase and endgame type. */
    val phases: Map<String, LocalizedText> = linkedMapOf(
        "opening" to LocalizedText("Opening", "Ouverture"),
        "middlegame" to LocalizedText("Middlegame", "Milieu de partie"),
        "endgame" to LocalizedText("Endgame", "Finale"),
        "pawnEndgame" to LocalizedText("Pawn endgame", "Finale de pions"),
        "rookEndgame" to LocalizedText("Rook endgame", "Finale de tours"),
        "bishopEndgame" to LocalizedText("Bishop endgame", "Finale de fous"),
        "knightEndgame" to LocalizedText("Knight endgame", "Finale de cavaliers"),
        "queenEndgame" to LocalizedText("Queen endgame", "Finale de dames"),
        "queenRookEndgame" to LocalizedText("Queen and rook endgame", "Finale dame et tour"),
    )

    /** Name of [theme] in [language], or null for themes the app does not show (length, evaluation…). */
    fun label(theme: String, language: Language): String? = (motifs[theme] ?: phases[theme])?.get(language)

    /** The names to show for a solved puzzle: motifs first, then the phase. */
    fun labels(themes: List<String>, language: Language): List<String> =
        themes.filter { it in motifs }.mapNotNull { label(it, language) } +
            themes.filter { it in phases }.mapNotNull { label(it, language) }.take(1)
}
