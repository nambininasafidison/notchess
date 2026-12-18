package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 14: master endgames. */
internal val world14Lessons: List<Lesson> = listOf(
    // The active rook
    Lesson(
        "w14-01",
        listOf(
            Show(
                fen = "8/r4pk1/P5p1/7p/8/6P1/5PKP/R7 w - - 0 1",
                text = t("Tarrasch's rule: rooks belong behind passed pawns. White's rook backs the a-pawn and stays free; Black's rook in front of it is a prisoner. White's king walks in.", "Règle de Tarrasch : la tour se place derrière le pion passé. La tour blanche le soutient et reste libre ; la tour noire devant lui est prisonnière. Le roi blanc entre."),
                arrows = listOf("a1a6"),
                highlights = listOf("a7"),
            ),
            FindMove(
                fen = "8/5pk1/6p1/P6p/2r5/6P1/5P1P/3R2K1 w - - 0 1",
                prompt = t("White to play: where does the rook belong?", "Aux Blancs : où doit aller la tour ?"),
                line = listOf("d1a1"),
                explanation = t("Ra1! Behind the pawn, before Black's rook gets there with ...Ra4. Then a6 and a7 tie the black rook to the a-file.", "Ta1 ! Derrière le pion, avant que la tour noire n'y arrive par ...Ta4. Ensuite a6 et a7 enchaînent la tour noire à la colonne a."),
                hint = t("Tarrasch's rule.", "La règle de Tarrasch."),
            ),
            FindMove(
                fen = "r4k2/2R5/pn1r2p1/5p2/1P1p1P1p/3B4/P2KR1PP/8 w - - 2 31",
                prompt = t("White to play: use the 7th rank.", "Aux Blancs : exploite la 7e rangée."),
                line = listOf("e2e7", "b6d5", "e7f7", "f8e8", "c7b7"),
                explanation = t("Ree7! Nd5 Rf7+ Ke8 Rb7: the rooks sweep the 7th and the king is stuck on the back rank. Fischer–Petrosian, Buenos Aires 1971: Petrosian resigned a move later.", "Tee7 ! Cd5 Tf7+ Re8 Tb7 : les tours balaient la 7e rangée et le roi reste bloqué au fond. Fischer–Petrossian, Buenos Aires 1971 : Petrossian abandonna un coup plus tard."),
                hint = t("Double the rooks.", "Double les tours."),
            ),
            FindMove(
                fen = "1r6/8/6k1/8/3P4/3K4/8/R7 w - - 0 1",
                prompt = t("White to play: cut the black king off.", "Aux Blancs : coupe le roi noir."),
                line = listOf("a1f1"),
                explanation = t("Rf1! The king stays two files from the pawn, and Kc4-c5 and d5 win. Re1? Kf6 cuts it off by one file only: a draw.", "Tf1 ! Le roi reste à deux colonnes du pion, et Rc4-c5 puis d5 gagnent. Te1 ? Rf6 ne le coupe que d'une colonne : c'est nul."),
                hint = t("Which file keeps the king farthest away?", "Quelle colonne tient le roi le plus loin ?"),
            ),
            Show(
                fen = "8/6k1/r3K3/4P3/8/8/8/4R3 w - - 0 1",
                text = t("Short side, long side: Black's king hides on g7, the short side of the e-pawn. The rook checks from the long side, four files away, so the white king can't get close to it.", "Petit côté, grand côté : le roi noir se cache en g7, du petit côté du pion e. La tour fait échec du grand côté, à quatre colonnes : le roi blanc ne peut pas l'approcher."),
                arrows = listOf("a6e6"),
            ),
            FindMove(
                fen = "6rk/4K3/1R3P2/8/8/8/8/8 b - - 0 1",
                prompt = t("Black to play: find the only drawing move.", "Aux Noirs : trouve le seul coup qui annule."),
                line = listOf("g8a8"),
                explanation = t("Ra8! The rook goes to the long side to check from afar. Rc8? is too close: Rb2 and the checks run out. Kh7? f7 wins at once.", "Ta8 ! La tour file au grand côté pour faire échec de loin. Tc8 ? est trop près : Tb2 et les échecs s'arrêtent. Rh7 ? f7 gagne tout de suite."),
                hint = t("Checks need distance.", "Les échecs demandent de la distance."),
            ),
            PlayOut(
                fen = "1r6/8/7k/8/3P4/3K4/8/5R2 w - - 0 1",
                prompt = t("White to play: the king is cut off. Win.", "Aux Blancs : le roi est coupé. Gagne."),
                goal = PlayGoal.PROMOTE,
                engineElo = 2600,
                maxMoves = 50,
            ),
        ),
    ),
    // The principle of two weaknesses
    Lesson(
        "w14-03",
        listOf(
            Show(
                fen = "r7/6k1/6p1/P6p/7P/5KP1/5P2/R7 w - - 0 1",
                text = t("The principle of two weaknesses: one weak point can be defended. The a-pawn ties Black's rook; now White's king heads for g6 and h5. A second weakness breaks the defence.", "Le principe des deux faiblesses : un point faible se défend. Le pion a retient la tour noire ; le roi blanc file vers g6 et h5. Une seconde faiblesse brise la défense."),
                arrows = listOf("f3f4", "f4g5"),
                highlights = listOf("a8", "h5"),
            ),
            FindMove(
                fen = "8/5p2/6p1/2p4p/2P1k2K/P6P/5PP1/8 w - - 0 1",
                prompt = t("White to play: which wing first?", "Aux Blancs : quelle aile d'abord ?"),
                line = listOf("a3a4"),
                explanation = t("a4! The a-pawn runs and the black king must chase it; meanwhile White's king eats the kingside. Slower moves let Black's king attack first.", "a4 ! Le pion a court et le roi noir doit le suivre ; pendant ce temps, le roi blanc mange l'aile roi. Plus lent, et le roi noir attaque le premier."),
                hint = t("Your a-pawn is an outside passed pawn.", "Ton pion a est un pion passé éloigné."),
            ),
            FindMove(
                fen = "8/4p1pp/7k/2p5/6P1/3KP3/2P2P2/8 w - - 0 1",
                prompt = t("White to play: c5 is weak. Don't hurry.", "Aux Blancs : c5 est faible. Ne te presse pas."),
                line = listOf("f2f4"),
                explanation = t("f4! First take g5 from the black king, then Kc4xc5. Kc4? at once allows Kg5xg4, and Black's kingside pawns run.", "f4 ! D'abord, enlève g5 au roi noir, puis Rc4xc5. Rc4 ? tout de suite permet Rg5xg4, et les pions noirs de l'aile roi filent."),
                hint = t("Stop the counterplay before you take.", "Arrête le contre-jeu avant de prendre."),
            ),
            FindMove(
                fen = "8/3p4/5p1p/6p1/4K1P1/P1k2P1P/8/8 w - - 0 1",
                prompt = t("White to play: Black's pawns are the targets.", "Aux Blancs : les pions noirs sont les cibles."),
                line = listOf("e4d5"),
                explanation = t("Kd5! Forget the a-pawn: the king eats d7, then f6, and White's pawns queen first. Black's king is too far from both weaknesses.", "Rd5 ! Oublie le pion a : le roi mange d7, puis f6, et les pions blancs vont à dame les premiers. Le roi noir est trop loin des deux faiblesses."),
                hint = t("Count the race.", "Compte la course."),
            ),
            FindMove(
                fen = "7k/7p/5Kp1/1P1r1pR1/5P1P/6P1/8/8 w - - 0 1",
                prompt = t("White to play: the b-pawn ties the rook. Strike elsewhere.", "Aux Blancs : le pion b retient la tour. Frappe ailleurs."),
                line = listOf("h4h5"),
                explanation = t("h5! If Rxb5, hxg6 h6 g7+ Kg8 Rg6 and the king is caught in a net. The b-pawn was only the first weakness; the king's shelter is the second.", "h5 ! Si Txb5, hxg6 h6 g7+ Rg8 Tg6 et le roi est pris dans un filet. Le pion b n'était que la première faiblesse ; l'abri du roi est la seconde."),
                hint = t("Open the king's shelter.", "Ouvre l'abri du roi."),
            ),
            FindMove(
                fen = "R4K2/7p/1r4p1/1P3p2/4k2P/6P1/5P2/8 w - - 0 1",
                prompt = t("White to play: find the second target.", "Aux Blancs : trouve la seconde cible."),
                line = listOf("f8g7"),
                explanation = t("Kg7! The king switches wings: h7 and g6 fall and the h-pawn runs. If Rxb5, Kxh7 anyway: the b-pawn did its job by pulling the rook away.", "Rg7 ! Le roi change d'aile : h7 et g6 tombent et le pion h file. Si Txb5, Rxh7 quand même : le pion b a rempli son rôle en attirant la tour."),
                hint = t("Where is Black's other weakness?", "Où est l'autre faiblesse noire ?"),
                alsoAccepted = listOf("f8g8"),
            ),
            PlayOut(
                fen = "8/5p1p/6p1/4k3/P7/4K1P1/5P1P/8 w - - 0 1",
                prompt = t("White to play: win with the outside passed pawn.", "Aux Blancs : gagne avec le pion passé éloigné."),
                goal = PlayGoal.PROMOTE,
                engineElo = 2600,
                maxMoves = 60,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
