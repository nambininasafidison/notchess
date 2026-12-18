package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 13: positional play. */
internal val world13Lessons: List<Lesson> = listOf(
    // The exchange sacrifice
    Lesson(
        "w13-01",
        listOf(
            Show(
                fen = "r2q1rk1/7p/p2p4/nppP4/2P2nB1/1P2N3/PQ1N3P/5RK1 w - - 0 24",
                text = t("Petrosian–Spassky, Moscow 1966, game 10. White already gave the exchange on f1. Now 24.Rxf4! Rxf4 25.Be6+ gives another: light squares and knights do the rest.", "Petrossian–Spassky, Moscou 1966, 10e partie. Les Blancs ont déjà donné la qualité en f1. 24.Txf4 ! Txf4 25.Fe6+ en donne une autre : cases blanches et cavaliers font le reste."),
                arrows = listOf("f1f4", "g4e6"),
            ),
            FindMove(
                fen = "r5k1/5r1p/p2pB3/nppP4/2P1N2q/1P2N3/PQ5P/6K1 w - - 4 27",
                prompt = t("White to play: put a knight on its dream square.", "Aux Blancs : installe un cavalier sur sa case de rêve."),
                line = listOf("e4d6"),
                explanation = t("Nxd6! The knight hits f7, already pinned by the e6 bishop, and Black's rooks have no open file. Two exchanges down, White is winning.", "Cxd6 ! Le cavalier attaque f7, déjà cloué par le fou e6, et les tours noires n'ont aucune colonne. Avec deux qualités de moins, les Blancs gagnent."),
                hint = t("Find a knight square that hits f7.", "Trouve une case de cavalier qui attaque f7."),
            ),
            FindMove(
                fen = "6k1/5r1p/p2N4/nppP2q1/2P5/1P2N3/PQ5P/7K w - - 0 30",
                prompt = t("White to play: cash in.", "Aux Blancs : encaisse."),
                line = listOf("b2h8", "g8h8", "d6f7", "h8g7", "f7g5"),
                explanation = t("Qh8+!! Kxh8 Nxf7+ Kg7 Nxg5: the queen comes back with interest and White is a piece up. Spassky resigned.", "Dh8+ !! Rxh8 Cxf7+ Rg7 Cxg5 : la dame revient avec les intérêts et les Blancs ont une pièce de plus. Spassky abandonna."),
                hint = t("The f7 rook and the g5 queen share a knight fork.", "La tour f7 et la dame g5 craignent la même fourchette."),
            ),
            FindMove(
                fen = "r1b2rk1/1p4pp/2pbp3/3p4/3P3q/2P2N1P/PP2Q1P1/R1B1R1K1 b - - 0 1",
                prompt = t("Black to play: tear open the white king.", "Aux Noirs : ouvre le roi blanc."),
                line = listOf("f8f3", "g2f3", "h4g3"),
                explanation = t("Rxf3! gxf3 Qg3+: the knight was the king's last guard, and now the queen and the d6 bishop hunt it. Qxf3? drops the e1 rook to Qxe1+.", "Txf3 ! gxf3 Dg3+ : le cavalier était le dernier garde du roi, et la dame et le fou d6 le traquent. Dxf3 ? perd la tour e1 sur Dxe1+."),
                hint = t("The f3 knight is the king's only defender.", "Le cavalier f3 est le seul défenseur du roi."),
            ),
            Show(
                fen = "2r3k1/pp1bppbp/3p1np1/q6P/3NP1P1/2P1BP2/P1PQ4/1K1R3R b - - 0 2",
                text = t("The Sicilian ...Rxc3 in a nutshell: Black is an exchange down, but White's pawns are split, c3 is weak and the b1 king has no cover. Engines call it equal.", "Le ...Txc3 sicilien en bref : les Noirs ont une qualité de moins, mais les pions blancs sont brisés, c3 est faible et le roi b1 est à nu. Les moteurs disent égal."),
                highlights = listOf("c3", "b1"),
            ),
            FindMove(
                fen = "2r3k1/pp1bppbp/3p1np1/q6P/2rNP1P1/2N1BP2/PPPQ4/2KR3R b - - 0 1",
                prompt = t("Black to play: the Sicilian exchange sacrifice.", "Aux Noirs : le sacrifice de qualité sicilien."),
                line = listOf("c4c3", "b2c3", "d7g4"),
                explanation = t("Rxc3! bxc3 Bxg4! The c3 knight guarded e4 and the king. Now fxg4 Nxe4 hits d2 and c3, and the white king on c1 has no cover left.", "Txc3 ! bxc3 Fxg4 ! Le cavalier c3 gardait e4 et le roi. Maintenant fxg4 Cxe4 attaque d2 et c3, et le roi blanc en c1 n'a plus d'abri."),
                hint = t("Which white piece guards e4?", "Quelle pièce blanche garde e4 ?"),
            ),
            FindMove(
                fen = "2r2rk1/pp1bpp2/3p1npQ/q3n3/3NP3/PBN2P2/1PP3PP/2KR3R b - - 0 15",
                prompt = t("Black to play: h4-h5 is coming. Strike first.", "Aux Noirs : h4-h5 arrive. Frappe d'abord."),
                line = listOf("c8c3"),
                explanation = t("Rxc3! bxc3 Qxa3+: the white king is suddenly in the open and Black has real counterplay. A slow move loses to the h-pawn attack.", "Txc3 ! bxc3 Dxa3+ : le roi blanc est soudain à découvert et les Noirs ont un vrai contre-jeu. Un coup lent perd contre l'attaque du pion h."),
                hint = t("Ruin the pawns in front of the white king.", "Détruis les pions devant le roi blanc."),
            ),
        ),
    ),
    // Improve your worst piece
    Lesson(
        "w13-03",
        listOf(
            Show(
                fen = "2rb1rk1/1q1n1ppp/p2p4/1p1Np3/4P3/3QB3/PPP2PPP/3R1RK1 w - - 0 1",
                text = t("Every position has a best and a worst piece. White's d5 knight can't be chased by a pawn. Black's d8 bishop is walled in by its own pawns on d6 and e5.", "Chaque position a sa meilleure et sa pire pièce. Le cavalier d5 ne peut pas être chassé par un pion. Le fou d8 est emmuré par ses propres pions d6 et e5."),
                highlights = listOf("d5", "d8"),
            ),
            FindMove(
                fen = "r1bq1bk1/2pn1r1p/p1Pp2n1/3Pp1p1/4Pp2/2N2P2/P3BBPP/2RQNRK1 b - - 0 18",
                prompt = t("Black to play: the d7 knight is attacked. Pick its square.", "Aux Noirs : le cavalier d7 est attaqué. Choisis sa case."),
                line = listOf("d7f6"),
                explanation = t("Nf6! In the King's Indian, Black plays on the kingside: from f6 the knight backs ...g4. On c5 or b6 it would guard a wing where Black has nothing to do.", "Cf6 ! Dans l'Est-indienne, les Noirs jouent à l'aile roi : de f6, le cavalier soutient ...g4. En c5 ou b6, il garderait une aile où les Noirs n'ont rien à faire."),
                hint = t("Where is Black's play?", "Où se trouve le jeu des Noirs ?"),
            ),
            FindMove(
                fen = "r1bq1bk1/2p1nr2/3p1n2/1N1Pp2p/1P2Ppp1/5P2/PN2BBPP/2RQ1R1K b - - 0 21",
                prompt = t("Black to play: which piece is idle? Bring it to the attack.", "Aux Noirs : quelle pièce est inactive ? Amène-la à l'attaque."),
                line = listOf("e7g6"),
                explanation = t("Ng6! The e7 knight was idle. From g6 it jumps to h4, hitting f3 and g2 next to the white king. A King's Indian attack needs every piece.", "Cg6 ! Le cavalier e7 ne faisait rien. De g6, il saute en h4 et attaque f3 et g2, tout près du roi blanc. L'attaque est-indienne a besoin de toutes les pièces."),
                hint = t("Count Black's pieces near the white king.", "Compte les pièces noires près du roi blanc."),
            ),
            FindMove(
                fen = "5rk1/1p1bbppp/p2pqn2/8/P3P3/2Q5/3BB1PP/R4R1K w - - 3 23",
                prompt = t("White to play: improve your worst piece.", "Aux Blancs : améliore ta pire pièce."),
                line = listOf("e2c4"),
                explanation = t("Bc4! The e2 bishop was White's worst piece. It hits the queen with tempo and heads for d5; Black ends up giving the f6 knight for it.", "Fc4 ! Le fou e2 était la pire pièce blanche. Il attaque la dame avec gain de temps et file en d5 ; les Noirs devront lui donner le cavalier f6."),
                hint = t("Gain a tempo on the queen.", "Gagne un temps sur la dame."),
            ),
            Show(
                fen = "r4k2/r2b1ppp/p4n2/2NpR3/1P6/3B1P2/P5PP/R5K1 w - - 3 22",
                text = t("Fischer–Petrosian, Buenos Aires 1971, game 7: 22.Nxd7+! Fischer trades his proud knight for a modest bishop: what counts is what remains. Bishop beats knight, d5 is a target.", "Fischer–Petrossian, Buenos Aires 1971, 7e partie : 22.Cxd7+ ! Fischer échange son beau cavalier contre un fou modeste : seul compte ce qui reste. Le fou domine le cavalier."),
                arrows = listOf("c5d7"),
            ),
            FindMove(
                fen = "r4k2/3r1ppp/p4n2/3pR3/1P6/3B1P2/P5PP/R5K1 w - - 0 23",
                prompt = t("White to play: which piece does nothing? Use it.", "Aux Blancs : quelle pièce ne fait rien ? Active-la."),
                line = listOf("a1c1"),
                explanation = t("Rc1! The a1 rook was idle; now it takes the only open file and goes to c7. Petrosian never freed himself.", "Tc1 ! La tour a1 dormait ; elle prend la seule colonne ouverte et ira en c7. Petrossian ne s'est jamais libéré."),
                hint = t("Look for an open file.", "Cherche une colonne ouverte."),
            ),
            FindMove(
                fen = "1r2rnk1/2q2pbp/pp1p4/2p2PP1/P7/5Q2/1P1N2RP/R1B4K w - - 1 25",
                prompt = t("White to play: bring the knight to its best square.", "Aux Blancs : mène le cavalier sur sa meilleure case."),
                line = listOf("d2e4"),
                explanation = t("Ne4! On d2 the knight saw nothing; on e4 it hits d6 and eyes f6, and Nf6+ is the threat. A centralised knight is worth more than a pawn.", "Ce4 ! En d2, le cavalier ne voyait rien ; en e4, il attaque d6 et vise f6, et Cf6+ menace. Un cavalier centralisé vaut plus qu'un pion."),
                hint = t("Centralise.", "Centralise."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
