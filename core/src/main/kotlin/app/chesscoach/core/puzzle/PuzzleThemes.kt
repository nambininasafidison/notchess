package app.chesscoach.core.puzzle

/** Lichess puzzle themes and their names in the app (French, shown to the player). */
object PuzzleThemes {
    /** Tactical motifs: what the player should learn to spot. */
    val motifs: Map<String, String> = linkedMapOf(
        "fork" to "Fourchette",
        "pin" to "Clouage",
        "skewer" to "Enfilade",
        "discoveredAttack" to "Attaque à la découverte",
        "doubleCheck" to "Échec double",
        "hangingPiece" to "Pièce en prise",
        "trappedPiece" to "Pièce piégée",
        "capturingDefender" to "Élimination du défenseur",
        "deflection" to "Déviation",
        "attraction" to "Attraction",
        "clearance" to "Dégagement",
        "interference" to "Interception",
        "intermezzo" to "Coup intermédiaire",
        "xRayAttack" to "Rayons X",
        "sacrifice" to "Sacrifice",
        "quietMove" to "Coup tranquille",
        "defensiveMove" to "Coup défensif",
        "zugzwang" to "Zugzwang",
        "exposedKing" to "Roi exposé",
        "kingsideAttack" to "Attaque à l'aile roi",
        "queensideAttack" to "Attaque à l'aile dame",
        "attackingF2F7" to "Attaque sur f2/f7",
        "advancedPawn" to "Pion avancé",
        "promotion" to "Promotion",
        "underPromotion" to "Sous-promotion",
        "enPassant" to "Prise en passant",
        "castling" to "Roque",
        "mateIn1" to "Mat en 1",
        "mateIn2" to "Mat en 2",
        "mateIn3" to "Mat en 3",
        "mateIn4" to "Mat en 4",
        "mateIn5" to "Mat en 5 ou plus",
        "backRankMate" to "Mat du couloir",
        "smotheredMate" to "Mat à l'étouffée",
        "anastasiaMate" to "Mat d'Anastasia",
        "arabianMate" to "Mat arabe",
        "bodenMate" to "Mat de Boden",
        "doubleBishopMate" to "Mat des deux fous",
        "dovetailMate" to "Mat en queue d'aronde",
        "hookMate" to "Mat de l'hameçon",
    )

    /** Game phase and endgame type. */
    val phases: Map<String, String> = linkedMapOf(
        "opening" to "Ouverture",
        "middlegame" to "Milieu de partie",
        "endgame" to "Finale",
        "pawnEndgame" to "Finale de pions",
        "rookEndgame" to "Finale de tours",
        "bishopEndgame" to "Finale de fous",
        "knightEndgame" to "Finale de cavaliers",
        "queenEndgame" to "Finale de dames",
        "queenRookEndgame" to "Finale dame et tour",
    )

    /** French name of [theme], or null for themes the app does not show (length, evaluation…). */
    fun label(theme: String): String? = motifs[theme] ?: phases[theme]

    /** The names to show for a solved puzzle: motifs first, then the phase. */
    fun labels(themes: List<String>): List<String> =
        themes.filter { it in motifs }.mapNotNull(::label) + themes.filter { it in phases }.mapNotNull(::label).take(1)
}
