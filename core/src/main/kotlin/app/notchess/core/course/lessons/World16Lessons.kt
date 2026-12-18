package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 16: deep calculation. */
internal val world16Lessons: List<Lesson> = listOf(
    // Forcing lines
    Lesson(
        "w16-01",
        listOf(
            Show(
                fen = "8/p3q1kp/1p2Pnp1/3pQ3/2pP4/1nP3N1/1B4PP/6K1 w - - 5 30",
                text = t("Botvinnik–Capablanca, AVRO 1938: 30.Ba3!! deflects the queen from e7, and Capablanca took it. From here, calculate forcing moves first: checks, captures, threats.", "Botvinnik–Capablanca, AVRO 1938 : 30.Fa3 !! dévie la dame de e7, et Capablanca l'a pris. Dès lors, calcule d'abord les coups forcés : échecs, prises, menaces."),
                arrows = listOf("b2a3", "e7a3"),
                highlights = listOf("e7"),
            ),
            FindMove(
                fen = "8/p5kp/1p2Pnp1/3pQ3/2pP4/qnP3N1/6PP/6K1 w - - 0 31",
                prompt = t("White to play: Botvinnik's follow-up.", "Aux Blancs : la suite de Botvinnik."),
                line = listOf("g3h5", "g6h5", "e5g5", "g7f8", "g5f6"),
                explanation = t("31.Nh5+! gxh5 32.Qg5+ Kf8 33.Qxf6+ Kg8 34.e7: the pawn queens once the checks run out. Botvinnik–Capablanca, AVRO 1938.", "31.Ch5+ ! gxh5 32.Dg5+ Rf8 33.Dxf6+ Rg8 34.e7 : le pion va à dame une fois les échecs épuisés. Botvinnik–Capablanca, AVRO 1938."),
                hint = t("Deflect the g6 pawn with a check.", "Dévie le pion g6 par un échec."),
            ),
            FindMove(
                fen = "r1b1k1nr/1p1n1pbp/p1pQ2p1/4p3/2B1PB2/2q2N2/P1P2PPP/1R1R2K1 w kq - 2 15",
                prompt = t("White to play: the king is still on e8.", "Aux Blancs : le roi est encore en e8."),
                line = listOf("c4f7", "e8f7", "f3g5", "f7e8", "d6e6"),
                explanation = t("15.Bxf7+! Kxf7 16.Ng5+ Ke8 17.Qe6+ and Tringov resigned: mate follows. Tal–Tringov, Amsterdam 1964: Black's queen went hunting on b2 and c3, his king stayed home.", "15.Fxf7+ ! Rxf7 16.Cg5+ Re8 17.De6+ et Tringov abandonne : le mat suit. Tal–Tringov, Amsterdam 1964 : la dame noire chassait en b2 et c3, le roi restait au centre."),
                hint = t("Sacrifice on f7, then check with the knight.", "Sacrifie en f7, puis fais échec du cavalier."),
            ),
            FindMove(
                fen = "3q2k1/p4r2/3p2p1/1p2r1N1/3BPP2/7R/PPP3PP/5K2 w - - 0 29",
                prompt = t("White to play: a forcing finish.", "Aux Blancs : une fin forcée."),
                line = listOf("h3h8", "g8h8", "g5f7", "h8h7", "f7d8"),
                explanation = t("29.Rh8+! Kxh8 30.Nxf7+, a fork, Kh7 31.Nxd8 and White wins. Nezhmetdinov–Chernikov, Rostov 1962: 28.Bxf7+ Rxf7 had set it up.", "29.Th8+ ! Rxh8 30.Cxf7+, une fourchette, Rh7 31.Cxd8 et les Blancs gagnent. Nejmetdinov–Tchernikov, Rostov 1962 : 28.Fxf7+ Txf7 l'avait préparé."),
                hint = t("A rook check sets up a knight fork.", "Un échec de tour prépare une fourchette."),
            ),
            FindMove(
                fen = "r1bqrnk1/ppp1bpp1/3N3p/2P5/3P4/3Q1N2/PPB1p1PP/R4RK1 w - - 2 16",
                prompt = t("White to play: Black's pawn is about to queen. Attack first.", "Aux Blancs : le pion noir va à dame. Attaque d'abord."),
                line = listOf("d6f7", "e2f1q", "a1f1"),
                explanation = t("16.Nxf7! exf1=Q+ 17.Rxf1: for the rook White has a knight on f7, the open f-file and the king in his sights. Spassky–Bronstein, Leningrad 1960, won in 23 moves.", "16.Cxf7 ! exf1=D+ 17.Txf1 : contre la tour, les Blancs ont un cavalier en f7, la colonne f et le roi en ligne de mire. Spassky–Bronstein, Leningrad 1960 : 1-0 en 23 coups."),
                hint = t("Count the attackers, not the material.", "Compte les attaquants, pas le matériel."),
            ),
            FindMove(
                fen = "r4rk1/pp4pp/2p3n1/3p2N1/2P2PK1/3B2P1/PP5q/R1BQ1RN1 b - - 0 21",
                prompt = t("Black to play: mate in 2.", "Aux Noirs : mat en 2."),
                line = listOf("g6e5", "f4e5", "h7h5"),
                explanation = t("21...Ne5+! 22.fxe5 h5#. The white king walked from g1 to g4 and dies there. Glucksberg–Najdorf, Warsaw 1929, the Polish Immortal.", "21...Ce5+ ! 22.fxe5 h5#. Le roi blanc a marché de g1 à g4 et y meurt. Glucksberg–Najdorf, Varsovie 1929, l'Immortelle polonaise."),
                hint = t("A knight check lures the f-pawn away.", "Un échec de cavalier détourne le pion f."),
            ),
            FindMove(
                fen = "r5k1/ppp2r1p/3p3b/3Pn3/1n2PPp1/1P2K1P1/PBB1N2q/R2Q3R b - - 2 24",
                prompt = t("Black to play: the queen is hit. Hunt the king.", "Aux Noirs : la dame est attaquée. Chasse le roi."),
                line = listOf("f7f4", "h1h2", "f4f3"),
                explanation = t("24...Rxf4!! 25.Rxh2 Rf3+ 26.Kd4 Bg7! and the king is caught in the centre; Black won with ...c5+ and the knights. Polugaevsky–Nezhmetdinov, Sochi 1958.", "24...Txf4 !! 25.Txh2 Tf3+ 26.Rd4 Fg7 ! et le roi est pris au centre ; les Noirs ont gagné avec ...c5+ et les cavaliers. Polougaïevski–Nejmetdinov, Sotchi 1958."),
                hint = t("Give the queen for a rook and a king hunt.", "Donne la dame contre une tour et une chasse au roi."),
            ),
        ),
    ),
    // Your opponent's resources
    Lesson(
        "w16-03",
        listOf(
            Show(
                fen = "2r1r1k1/1p1q1ppp/3p1b2/p2P4/3Q4/5N2/PP2RPPP/4R1K1 w - - 0 18",
                text = t("Adams–Torre, New Orleans 1920. The e8 rook needs the d7 queen. 18.Qg4! offers White's queen: Qxg4? Rxe8+ mates. List Black's replies before going on.", "Adams–Torre, La Nouvelle-Orléans 1920. La tour e8 a besoin de la dame d7. 18.Dg4 ! offre la dame : Dxg4 ? Txe8+ mate. Liste les réponses noires."),
                arrows = listOf("d4g4"),
                highlights = listOf("e8", "d7"),
            ),
            FindMove(
                fen = "2r1r1k1/1p1q1ppp/3p1b2/p2P4/6Q1/5N2/PP2RPPP/4R1K1 b - - 1 18",
                prompt = t("Black to play: find the only defence.", "Aux Noirs : trouve la seule défense."),
                line = listOf("d7b5"),
                explanation = t("18...Qb5! The queen escapes and still guards e8 along the diagonal. 18...Qxg4? 19.Rxe8+ Rxe8 20.Rxe8# shows the danger. Adams–Torre, New Orleans 1920.", "18...Db5 ! La dame s'échappe et garde encore e8 par la diagonale. 18...Dxg4 ? 19.Txe8+ Txe8 20.Txe8# montre le danger. Adams–Torre, 1920."),
                hint = t("Keep watching e8 from a safe square.", "Continue à surveiller e8 depuis une case sûre."),
            ),
            FindMove(
                fen = "2r1r1k1/1pQ2ppp/3p1b2/p2P4/q7/5N2/1P2RPPP/4R1K1 w - - 0 22",
                prompt = t("White to play: Black's queen took a4. Find the win.", "Aux Blancs : la dame noire a pris en a4. Trouve le gain."),
                line = listOf("e2e4"),
                explanation = t("22.Re4!! Qb5 23.Qxb7!! and Black resigned: the queen can't keep e8 guarded. 22.Qxa5? Qd7! lets Black off. Adams–Torre, New Orleans 1920.", "22.Te4 !! Db5 23.Dxb7 !! et les Noirs abandonnent : la dame ne peut plus garder e8. 22.Dxa5 ? Dd7 ! les libère. Adams–Torre, La Nouvelle-Orléans 1920."),
                hint = t("Attack the queen: it must stay on the a4-e8 diagonal.", "Attaque la dame : elle doit rester sur la diagonale a4-e8."),
            ),
            FindMove(
                fen = "r2q2k1/pp3p1N/3p2p1/4r3/4PP2/1BB4R/PPP1b1PP/5RK1 b - - 0 24",
                prompt = t("Black to play: find the defence Chernikov missed.", "Aux Noirs : trouve la défense manquée par Tchernikov."),
                line = listOf("e5h5"),
                explanation = t("24...Rh5! blocks the h-file and gives back the exchange: White keeps only a small edge. 24...Bxf1? took a rook but let the attack run. Nezhmetdinov–Chernikov, Rostov 1962.", "24...Th5 ! bloque la colonne h et rend la qualité : les Blancs gardent un petit avantage. 24...Fxf1 ? a pris une tour mais laissé courir l'attaque. Nejmetdinov–Tchernikov, 1962."),
                hint = t("Your rook is attacked: put it where it also defends.", "Ta tour est attaquée : place-la où elle défend aussi."),
            ),
            FindMove(
                fen = "r1b2rk1/pp4pp/2p3n1/3p2N1/2P2P2/3B1KP1/PP5q/R1BQ1RN1 b - - 0 20",
                prompt = t("Black to play: two checks. Only one wins.", "Aux Noirs : deux échecs. Un seul gagne."),
                line = listOf("c8g4"),
                explanation = t("20...Bg4+! 21.Kxg4 ran into mate in the game, and 21.Ke3 Bxd1 wins the queen. 20...Ne5+? 21.Ke3! and the king escapes. Glucksberg–Najdorf, Warsaw 1929.", "20...Fg4+ ! 21.Rxg4 menait au mat dans la partie, et 21.Re3 Fxd1 gagne la dame. 20...Ce5+ ? 21.Re3 ! et le roi s'échappe. Glucksberg–Najdorf, Varsovie 1929."),
                hint = t("For each check, find his best reply.", "Pour chaque échec, trouve sa meilleure réponse."),
            ),
            FindMove(
                fen = "r5k1/ppp2r1p/2npb2b/3Nn3/2P1PPp1/1P4Pq/PBB1NK2/R2Q1R2 b - - 4 21",
                prompt = t("Black to play: a piece is there for the taking. Look first.", "Aux Noirs : une pièce est à prendre. Regarde d'abord."),
                line = listOf("h3h2"),
                explanation = t("21...Qh2+! keeps the queen active and the attack going. 21...Bxd5? 22.Rh1! and the queen on h3 is trapped. Polugaevsky–Nezhmetdinov, Sochi 1958.", "21...Dh2+ ! garde la dame active et l'attaque en marche. 21...Fxd5 ? 22.Th1 ! et la dame h3 est prise au piège. Polougaïevski–Nejmetdinov, Sotchi 1958."),
                hint = t("After the capture, which white rook wakes up?", "Après la prise, quelle tour blanche se réveille ?"),
            ),
            Show(
                fen = "5N1k/6p1/7p/4P3/pp2Q3/4q3/1P4PP/2b4K w - - 1 35",
                text = t("Deep Fritz–Kramnik, Bonn 2006: 34...Qe3?? 35.Qh7#. A world champion missed a mate in one. Before every move, ask: what are his checks?", "Deep Fritz–Kramnik, Bonn 2006 : 34...De3 ?? 35.Dh7#. Un champion du monde a manqué un mat en un. Avant chaque coup, demande-toi : quels sont ses échecs ?"),
                arrows = listOf("e4h7"),
                highlights = listOf("h7"),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
