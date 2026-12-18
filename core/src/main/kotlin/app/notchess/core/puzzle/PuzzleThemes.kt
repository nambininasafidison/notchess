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

    /** A group of themes on the themes page, as the chess sites group them. */
    data class Family(val name: LocalizedText, val themes: List<String>)

    /** The themes offered for training one at a time, by family, in this order. */
    val families: List<Family> = listOf(
        Family(
            LocalizedText("Phases", "Phases"),
            listOf("opening", "middlegame", "endgame", "rookEndgame", "bishopEndgame", "pawnEndgame", "knightEndgame", "queenEndgame", "queenRookEndgame"),
        ),
        Family(
            LocalizedText("Motifs", "Motifs"),
            listOf(
                "fork", "pin", "skewer", "discoveredAttack", "doubleCheck", "hangingPiece", "trappedPiece", "capturingDefender",
                "sacrifice", "exposedKing", "kingsideAttack", "queensideAttack", "attackingF2F7", "advancedPawn",
            ),
        ),
        Family(
            LocalizedText("Advanced", "Avancé"),
            listOf("attraction", "deflection", "clearance", "interference", "intermezzo", "xRayAttack", "quietMove", "defensiveMove", "zugzwang"),
        ),
        Family(
            LocalizedText("Checkmates", "Mats"),
            listOf(
                "mateIn1", "mateIn2", "mateIn3", "mateIn4", "mateIn5", "backRankMate", "smotheredMate", "anastasiaMate",
                "arabianMate", "bodenMate", "doubleBishopMate", "dovetailMate", "hookMate",
            ),
        ),
        Family(
            LocalizedText("Special moves", "Coups spéciaux"),
            listOf("promotion", "underPromotion", "castling", "enPassant"),
        ),
    )

    /** What each theme is about, in one sentence. */
    private val descriptions: Map<String, LocalizedText> = mapOf(
        "opening" to LocalizedText("A tactic in the first phase of the game.", "Une tactique dans la première phase de la partie."),
        "middlegame" to LocalizedText("A tactic in the middle of the game.", "Une tactique en milieu de partie."),
        "endgame" to LocalizedText("A tactic in the last phase of the game.", "Une tactique dans la dernière phase de la partie."),
        "rookEndgame" to LocalizedText("Only rooks and pawns are left.", "Il ne reste que des tours et des pions."),
        "bishopEndgame" to LocalizedText("Only bishops and pawns are left.", "Il ne reste que des fous et des pions."),
        "pawnEndgame" to LocalizedText("Only the kings and pawns are left.", "Il ne reste que les rois et des pions."),
        "knightEndgame" to LocalizedText("Only knights and pawns are left.", "Il ne reste que des cavaliers et des pions."),
        "queenEndgame" to LocalizedText("Only queens and pawns are left.", "Il ne reste que des dames et des pions."),
        "queenRookEndgame" to LocalizedText("Only queens, rooks and pawns are left.", "Il ne reste que des dames, des tours et des pions."),
        "fork" to LocalizedText("One piece attacks two targets at once.", "Une pièce attaque deux cibles à la fois."),
        "pin" to LocalizedText("A piece cannot move without exposing a more valuable one behind it.", "Une pièce ne peut bouger sans découvrir une pièce plus précieuse derrière elle."),
        "skewer" to LocalizedText("Attack a valuable piece; once it moves, take the one behind it.", "Attaquer une pièce précieuse ; une fois qu'elle a bougé, prendre celle de derrière."),
        "discoveredAttack" to LocalizedText("Move one piece to unmask the attack of another.", "Déplacer une pièce pour démasquer l'attaque d'une autre."),
        "doubleCheck" to LocalizedText("Check from two pieces at once: only the king can move.", "Échec de deux pièces à la fois : seul le roi peut bouger."),
        "hangingPiece" to LocalizedText("A piece left without defence, free to take.", "Une pièce laissée sans défense, à prendre."),
        "trappedPiece" to LocalizedText("A piece with no safe square left.", "Une pièce qui n'a plus de case sûre."),
        "capturingDefender" to LocalizedText("Take the piece that guards another, then win the one it guarded.", "Prendre la pièce qui en garde une autre, puis gagner celle qu'elle gardait."),
        "sacrifice" to LocalizedText("Give up material for a bigger gain a few moves later.", "Donner du matériel pour un gain plus grand quelques coups plus tard."),
        "exposedKing" to LocalizedText("A king with few defenders, open to attack.", "Un roi peu défendu, ouvert aux attaques."),
        "kingsideAttack" to LocalizedText("An attack on a king castled on the kingside.", "Une attaque contre un roi roqué côté roi."),
        "queensideAttack" to LocalizedText("An attack on a king castled on the queenside.", "Une attaque contre un roi roqué côté dame."),
        "attackingF2F7" to LocalizedText("Strike at f2 or f7, the weak squares next to the king.", "Frapper en f2 ou f7, les cases faibles près du roi."),
        "advancedPawn" to LocalizedText("A pawn deep in the opponent's camp, close to promoting.", "Un pion loin dans le camp adverse, près de la promotion."),
        "attraction" to LocalizedText("Lure an enemy piece onto a square where a tactic follows.", "Attirer une pièce adverse sur une case où une tactique suit."),
        "deflection" to LocalizedText("Pull a defender away from what it guards.", "Détourner un défenseur de ce qu'il garde."),
        "clearance" to LocalizedText("Free a square, file or diagonal for another piece, often with tempo.", "Libérer une case, une colonne ou une diagonale pour une autre pièce, souvent avec gain de temps."),
        "interference" to LocalizedText("Put a piece between an enemy piece and what it defends.", "Placer une pièce entre une pièce adverse et ce qu'elle défend."),
        "intermezzo" to LocalizedText("Before the expected move, first play a stronger threat.", "Avant le coup attendu, jouer d'abord une menace plus forte."),
        "xRayAttack" to LocalizedText("A piece attacks or defends a square through an enemy piece.", "Une pièce attaque ou défend une case à travers une pièce adverse."),
        "quietMove" to LocalizedText("A move with no check or capture that prepares a decisive threat.", "Un coup sans échec ni prise qui prépare une menace décisive."),
        "defensiveMove" to LocalizedText("The precise move that avoids losing material or the game.", "Le coup précis qui évite de perdre du matériel ou la partie."),
        "zugzwang" to LocalizedText("The opponent must move, and every move makes things worse.", "L'adversaire doit jouer, et chaque coup aggrave sa position."),
        "mateIn1" to LocalizedText("Deliver checkmate in one move.", "Mater en un coup."),
        "mateIn2" to LocalizedText("Deliver checkmate in two moves.", "Mater en deux coups."),
        "mateIn3" to LocalizedText("Deliver checkmate in three moves.", "Mater en trois coups."),
        "mateIn4" to LocalizedText("Deliver checkmate in four moves.", "Mater en quatre coups."),
        "mateIn5" to LocalizedText("A long mating sequence: five moves or more.", "Une longue suite de mat : cinq coups ou plus."),
        "backRankMate" to LocalizedText("Mate on the back rank, the king boxed in by its own pawns.", "Mat sur la dernière rangée, le roi enfermé par ses propres pions."),
        "smotheredMate" to LocalizedText("A knight mates a king surrounded by its own pieces.", "Un cavalier mate un roi entouré de ses propres pièces."),
        "anastasiaMate" to LocalizedText("A knight and a rook or queen trap the king on the edge, behind one of its own pieces.", "Un cavalier et une tour ou une dame enferment le roi au bord, derrière une de ses pièces."),
        "arabianMate" to LocalizedText("A knight and a rook mate the king in a corner.", "Un cavalier et une tour matent le roi dans un coin."),
        "bodenMate" to LocalizedText("Two bishops on crossing diagonals mate a king hemmed in by its own pieces.", "Deux fous sur des diagonales croisées matent un roi bloqué par ses propres pièces."),
        "doubleBishopMate" to LocalizedText("Two bishops on neighbouring diagonals mate a king hemmed in by its own pieces.", "Deux fous sur des diagonales voisines matent un roi bloqué par ses propres pièces."),
        "dovetailMate" to LocalizedText("A queen mates the king right next to it, its escape squares taken by its own pieces.", "Une dame mate le roi juste à côté, ses cases de fuite prises par ses propres pièces."),
        "hookMate" to LocalizedText("A rook, a knight and a pawn mate together, the king blocked by one of its own pieces.", "Une tour, un cavalier et un pion matent ensemble, le roi bloqué par une de ses pièces."),
        "promotion" to LocalizedText("A pawn reaches the last rank and becomes a piece.", "Un pion atteint la dernière rangée et devient une pièce."),
        "underPromotion" to LocalizedText("Promote to a knight, bishop or rook rather than a queen.", "Promouvoir en cavalier, fou ou tour plutôt qu'en dame."),
        "castling" to LocalizedText("Bring the king to safety and the rook into play.", "Mettre le roi à l'abri et la tour en jeu."),
        "enPassant" to LocalizedText("Take a pawn that has just moved two squares past yours.", "Prendre un pion qui vient d'avancer de deux cases à côté du tien."),
    )

    /** What [theme] is about, in [language]; null for a theme without a description. */
    fun description(theme: String, language: Language): String? = descriptions[theme]?.get(language)

    /** Name of [theme] in [language], or null for themes the app does not show (length, evaluation…). */
    fun label(theme: String, language: Language): String? = (motifs[theme] ?: phases[theme])?.get(language)

    /** The names to show for a solved puzzle: motifs first, then the phase. */
    fun labels(themes: List<String>, language: Language): List<String> =
        themes.filter { it in motifs }.mapNotNull { label(it, language) } +
            themes.filter { it in phases }.mapNotNull { label(it, language) }.take(1)
}
