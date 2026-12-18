package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 19: grandmaster. */
internal val world19Lessons: List<Lesson> = listOf(
    // Grandmaster decisions
    Lesson(
        "w19-01",
        listOf(
            Show(
                fen = "4q2k/2r1r1p1/4Pn1p/p1p2R2/P2pQ2P/1P1B1R2/6P1/6K1 w - - 9 38",
                text = t("Fischer–Spassky, Reykjavik 1972, game 6. After a long squeeze, 38.Rxf6! gives up the exchange and the black king falls apart. Spassky applauded.", "Fischer–Spassky, Reykjavik 1972, 6e partie. Après une longue pression, 38.Txf6 ! sacrifie la qualité et le roi noir s'effondre. Spassky a applaudi."),
                arrows = listOf("f5f6"),
                highlights = listOf("h8"),
            ),
            Show(
                fen = "r2qr1k1/5ppp/p4n2/1pbP1bB1/8/N1Nn1B2/PP1Q1PPP/3R1RK1 w - - 2 17",
                text = t("Karpov–Kasparov, Moscow 1985, game 16. 16...Nd3! The octopus knight stayed on d3 for 18 moves and choked White. Kasparov took the title in that match.", "Karpov–Kasparov, Moscou 1985, 16e partie. 16...Cd3 ! Le cavalier pieuvre est resté 18 coups en d3 et a étouffé les Blancs. Kasparov a pris le titre."),
                highlights = listOf("d3"),
            ),
            FindMove(
                fen = "2r1r1k1/3n1p2/p4q1p/3P1bp1/Np6/PP1n2P1/3Q1PBP/1N1R1RK1 b - - 0 25",
                prompt = t("Black to play: keep the bind.", "Aux Noirs : garde l'étau."),
                line = listOf("a6a5"),
                explanation = t("Same game: a5! props up b4. After axb4 axb4 the knights on a4 and b1 still have no squares, and the d3 knight keeps ruling.", "Même partie : a5 ! soutient b4. Après axb4 axb4, les cavaliers a4 et b1 n'ont toujours pas de cases, et le cavalier d3 règne toujours."),
                hint = t("Support the b4 pawn.", "Soutiens le pion b4."),
            ),
            FindMove(
                fen = "rn2r1k1/pp3p1p/3p2p1/2pP3P/2P5/2N5/PPKQ3P/1R3B1q w - - 0 17",
                prompt = t("White to play: the queen on h1 went too far. Punish it.", "Aux Blancs : la dame h1 est allée trop loin. Punis-la."),
                line = listOf("d2f2"),
                explanation = t("Anand–Gelfand, Moscow 2012, game 8: Qf2! The h1 queen has no square left and Bg2 will win it. Gelfand resigned: 17 moves, the shortest decisive title game.", "Anand–Gelfand, Moscou 2012, 8e partie : Df2 ! La dame h1 n'a plus de case et Fg2 va la gagner. Gelfand a abandonné : 17 coups, la plus courte partie décisive d'un match mondial."),
                hint = t("Take away g1, g2 and f3.", "Enlève g1, g2 et f3."),
            ),
            FindMove(
                fen = "2bqnrk1/5p1p/5PpQ/3pP1P1/2pP1R2/2P5/6BP/1q3NK1 b - - 1 28",
                prompt = t("Black to play: White threatens Rh4 and Qxh7#. Stop it.", "Aux Noirs : les Blancs menacent Th4 et Dxh7#. Empêche-le."),
                line = listOf("b1e1"),
                explanation = t("Anand–Carlsen, Chennai 2013, game 9: Qe1! guards h4. After Rh4 Qxh4 Qxh4 the attack is over and Black is a rook up. Anand resigned at once.", "Anand–Carlsen, Chennai 2013, 9e partie : De1 ! garde h4. Après Th4 Dxh4 Dxh4, l'attaque est finie et les Noirs ont une tour de plus. Anand a abandonné."),
                hint = t("One queen can cover h4.", "Une dame peut couvrir h4."),
            ),
            FindMove(
                fen = "3rb1k1/1Bp2pp1/4p3/2P1P2p/r5nP/1N4P1/P4P2/R3R1K1 b - - 0 27",
                prompt = t("Black to play: White just pushed c5. Punish it.", "Aux Noirs : les Blancs viennent de pousser c5. Punis-les."),
                line = listOf("c7c6"),
                explanation = t("Nepomniachtchi–Carlsen, Dubai 2021, game 9: c6! The b7 bishop is shut in: a6 and c8 are covered, c6 is guarded. Carlsen won it a few moves later.", "Nepomniachtchi–Carlsen, Dubaï 2021, 9e partie : c6 ! Le fou b7 est enfermé : a6 et c8 sont couverts, c6 est protégé. Carlsen l'a gagné peu après."),
                hint = t("Count the bishop's squares.", "Compte les cases du fou."),
            ),
            FindMove(
                fen = "B7/8/4b3/4kp2/6p1/6P1/5K2/8 b - - 0 56",
                prompt = t("Black to play: the rooks are gone. Win the world title.", "Aux Noirs : les tours sont parties. Gagne le titre mondial."),
                line = listOf("e6d5", "a8d5", "e5d5", "f2e3", "d5e5"),
                explanation = t("Ding–Gukesh, Singapore 2024, game 14: Bd5! forces a won pawn ending, and Ke5 takes the opposition. Ding resigned; Gukesh became the youngest champion.", "Ding–Gukesh, Singapour 2024, 14e partie : Fd5 ! force une finale de pions gagnée, et Re5 prend l'opposition. Ding a abandonné ; Gukesh est devenu le plus jeune champion."),
                hint = t("Offer the bishop trade.", "Propose l'échange des fous."),
            ),
        ),
    ),
    // Endgame studies
    Lesson(
        "w19-03",
        listOf(
            Show(
                fen = "8/2P5/1K6/3r4/8/8/8/k7 b - - 0 1",
                text = t("Saavedra, 1895. After 1.c7 the rook can only give checks. White's king must escape them without letting the rook reach the c-file. At the end, c8=R! dodges stalemate.", "Saavedra, 1895. Après 1.c7, la tour ne peut que donner des échecs. Le roi blanc doit les fuir sans laisser la tour atteindre la colonne c. À la fin, c8=T ! évite le pat."),
                arrows = listOf("d5d6"),
                highlights = listOf("c8"),
            ),
            FindMove(
                fen = "8/2P5/1K1r4/8/8/8/8/k7 w - - 1 2",
                prompt = t("White to play and win: the rook checks. Escape the right way.", "Aux Blancs de jouer et gagner : la tour fait échec. Fuis dans le bon sens."),
                line = listOf("b6b5"),
                explanation = t("Kb5! The king walks down towards the rook: Rd5+ Kb4 Rd4+ Kb3 Rd3+ Kc2 and the checks stop. Kc5? Rd1! and Rc1; Kb7? Rd7 pins the pawn.", "Rb5 ! Le roi descend vers la tour : Td5+ Rb4 Td4+ Rb3 Td3+ Rc2 et les échecs s'arrêtent. Rc5 ? Td1 ! puis Tc1 ; Rb7 ? Td7 cloue le pion."),
                hint = t("Never let the rook reach the c-file.", "Ne laisse jamais la tour atteindre la colonne c."),
            ),
            FindMove(
                fen = "8/8/4k3/3p1p2/3P1P2/3K4/8/8 w - - 0 1",
                prompt = t("Composed study. White to play and win: find the only road.", "Étude composée. Aux Blancs de jouer et gagner : trouve la seule route."),
                line = listOf("d3c3"),
                explanation = t("Kc3! With c4 and e4 taboo, c3-b4-c5 is the fastest road to d5. If Black races Kf6-g6-h5-g4, Kxd5 and Ke5 save f4 just in time. Kc2? is one move slow.", "Rc3 ! c4 et e4 sont interdites : c3-b4-c5 est la route la plus rapide vers d5. Si les Noirs foncent Rf6-g6-h5-g4, Rxd5 et Re5 sauvent f4 juste à temps. Rc2 ? a un temps de retard."),
                hint = t("Count the moves of both kings.", "Compte les coups des deux rois."),
            ),
            Show(
                fen = "8/1p3pp1/3k2p1/7P/pq3P2/3B3P/P1PN2P1/3K4 w - - 0 1",
                text = t("Troitzky, 1895. Black has a queen for two minor pieces and threatens Qxf4 and gxh5. White wins by building a cage for the queen out of pawns.", "Troïtzky, 1895. Les Noirs ont une dame contre deux pièces et menacent Dxf4 et gxh5. Les Blancs gagnent en bâtissant une cage de pions pour la dame."),
                highlights = listOf("b4", "f4"),
            ),
            FindMove(
                fen = "8/1p3pp1/3k2p1/7P/pq3P2/3B3P/P1PN2P1/3K4 w - - 0 1",
                prompt = t("White to play and win: trap the queen.", "Aux Blancs de jouer et gagner : piège la dame."),
                line = listOf("h5h6", "g7h6", "c2c3", "b4f4", "g2g3"),
                explanation = t("h6! gxh6 blocks h6 with a black pawn. c3 Qxf4 g3! and the queen is caught: Qg5 Ne4+ and Qe5 Nc4+ are forks, f5 is covered.", "h6 ! gxh6 bouche h6 avec un pion noir. c3 Dxf4 g3 ! et la dame est prise : Dg5 Ce4+ et De5 Cc4+ sont des fourchettes, f5 est couverte."),
                hint = t("First give a pawn to block h6.", "Donne d'abord un pion pour boucher h6."),
            ),
            FindMove(
                fen = "8/k7/3p4/p2P1p2/P2P1P2/8/8/K7 w - - 0 1",
                prompt = t("White to play and win. Only one king move works.", "Aux Blancs de jouer et gagner. Un seul coup de roi marche."),
                line = listOf("a1b1"),
                explanation = t("Lasker–Reichhelm, 1901: Kb1! starts a triangle (b1, c1, d1, c2) that hands Black the move at the right time. Then White's king gets to b5 and the a5 pawn.", "Lasker–Reichhelm, 1901 : Rb1 ! lance un triangle (b1, c1, d1, c2) qui donne le trait aux Noirs au bon moment. Puis le roi blanc arrive en b5 et sur le pion a5."),
                hint = t("Ka2 and Kb2 only draw.", "Ra2 et Rb2 ne font que nulle."),
            ),
            PlayOut(
                fen = "8/1k6/3p4/p2P1p2/P2P1P2/8/8/1K6 w - - 2 2",
                prompt = t("After Kb1 Kb7: win it against the engine. Promote a pawn.", "Après Rb1 Rb7 : gagne contre le moteur. Va à dame."),
                goal = PlayGoal.PROMOTE,
                engineElo = 3200,
                maxMoves = 60,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
