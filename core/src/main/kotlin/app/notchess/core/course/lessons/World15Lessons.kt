package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 15: opening mastery. */
internal val world15Lessons: List<Lesson> = listOf(
    // Gambits
    Lesson(
        "w15-01",
        listOf(
            Show(
                fen = "r1bqk1nr/ppppbppp/2n5/4p3/2BPP3/2P2N2/P4PPP/RNBQK2R b KQkq - 0 6",
                text = t("Evans Gambit, Kasparov–Anand, Riga 1995. For the b-pawn White got c3 and d4 with tempo: a big centre and open lines while Black's pieces are still at home.", "Gambit Evans, Kasparov–Anand, Riga 1995. Pour le pion b, les Blancs ont eu c3 et d4 avec gain de temps : un grand centre et des lignes ouvertes."),
                arrows = listOf("d4e5", "c4f7"),
                highlights = listOf("c3", "d4"),
            ),
            FindMove(
                fen = "r1bqk2r/pppnbp1p/2np2p1/4P3/2P5/5NQ1/P3BPPP/RNBR2K1 w kq - 2 15",
                prompt = t("White to play: keep Black's king in the centre.", "Aux Blancs : garde le roi noir au centre."),
                line = listOf("c1h6"),
                explanation = t("15.Bh6! covers f8, so Black can never castle. The gambit pawn bought this lead: Kasparov–Anand, Riga 1995, was over in 25 moves.", "15.Fh6 ! contrôle f8 : les Noirs ne pourront plus roquer. Le pion du gambit a payé cette avance : Kasparov–Anand, Riga 1995, s'est fini en 25 coups."),
                hint = t("Which square must the king cross to castle?", "Par quelle case le roi doit-il passer pour roquer ?"),
            ),
            Show(
                fen = "rn1qkb1r/4pp1p/3p1np1/2pP4/4P3/2N5/PP3PPP/R1BQ1KNR w kq - 0 9",
                text = t("Benko Gambit: Black gives a pawn for the open a- and b-files and the long diagonal of the g7 bishop. White can't castle. The pressure lasts into the endgame.", "Gambit Benko : les Noirs donnent un pion pour les colonnes a et b ouvertes et la grande diagonale du fou g7. Les Blancs ne roquent plus. La pression dure jusqu'en finale."),
                arrows = listOf("a8a2", "f8g7"),
                highlights = listOf("a2", "b2"),
            ),
            FindMove(
                fen = "r1b2rk1/5ppp/p1pb4/1p1n4/3P3q/1BP5/PP3PPP/RNBQR1K1 w - - 3 14",
                prompt = t("White to play: answer the Marshall Attack.", "Aux Blancs : réponds à l'attaque Marshall."),
                line = listOf("g2g3"),
                explanation = t("14.g3! keeps the queen out of h2. Since Capablanca–Marshall, New York 1918, the defender must find such moves one after another: the attack is worth the pawn.", "14.g3 ! interdit h2 à la dame. Depuis Capablanca–Marshall, New York 1918, le défenseur doit trouver de tels coups l'un après l'autre : l'attaque vaut le pion."),
                hint = t("Black threatens Qxh2+.", "Les Noirs menacent Dxh2+."),
            ),
            FindMove(
                fen = "r1b2rk1/5ppp/p1pb4/1p1n4/3P3q/1BP4P/PP3PP1/RNBQR1K1 b - - 0 14",
                prompt = t("Black to play: 14.h3? also stops Qxh2+. Punish it.", "Aux Noirs : 14.h3 ? empêche aussi Dxh2+. Punis-le."),
                line = listOf("c8h3", "g2h3", "h4h3"),
                explanation = t("14...Bxh3! 15.gxh3 Qxh3: the white king is stripped, and only 16.Re5 giving back the exchange holds on. That is why 14.g3 is the move.", "14...Fxh3 ! 15.gxh3 Dxh3 : le roi blanc est à nu, et seul 16.Te5, qui rend la qualité, tient encore. Voilà pourquoi 14.g3 est le coup."),
                hint = t("The h3 pawn is now a target.", "Le pion h3 est devenu une cible."),
            ),
            FindMove(
                fen = "r1b1k2r/ppppqppp/2n5/4n3/1PP2B2/5N2/1P1NPPPP/R2QKB1R b KQkq - 0 8",
                prompt = t("Black to play: punish 8.axb4?", "Aux Noirs : punis 8.axb4 ?"),
                line = listOf("e5d3"),
                explanation = t("8...Nd3#! The e2 pawn is pinned by the queen on e7, and the d2 knight blocks White's queen. The Kieninger trap of the Budapest Gambit.", "8...Cd3# ! Le pion e2 est cloué par la dame e7, et le cavalier d2 bloque la dame blanche. C'est le piège Kieninger du gambit de Budapest."),
                hint = t("Which white pawn is pinned?", "Quel pion blanc est cloué ?"),
            ),
            FindMove(
                fen = "r1b1kb1r/ppqp1ppp/2n1p3/8/2B1P1n1/2N2N1P/PP2QPP1/R1B2RK1 b kq - 0 9",
                prompt = t("Black to play: punish 9.h3?", "Aux Noirs : punis 9.h3 ?"),
                line = listOf("c6d4"),
                explanation = t("9...Nd4! hits the queen, and Nxd4 allows Qh2#: the f3 knight was h2's only guard. The Siberian trap of the Smith-Morra Gambit.", "9...Cd4 ! attaque la dame, et Cxd4 permet Dh2# : le cavalier f3 gardait seul h2. C'est le piège sibérien du gambit Smith-Morra."),
                hint = t("Who guards h2?", "Qui garde h2 ?"),
            ),
        ),
    ),
    // Punish the opening
    Lesson(
        "w15-03",
        listOf(
            Show(
                fen = "r1b1k2r/pppp1ppp/8/b2P2q1/2B5/1Q6/PB3PPP/R4RK1 w kq - 2 14",
                text = t("Fischer–Fine, New York 1963. Black took two Evans pawns, his king is still on e8 and his queen roams to g5. Fischer chased her with 14.h4! Qxh4. Now open the king.", "Fischer–Fine, New York 1963. Les Noirs ont pris deux pions du gambit Evans, le roi est en e8 et la dame erre en g5. Fischer l'a chassée par 14.h4 ! Dxh4. Ouvre le roi."),
                arrows = listOf("h2h4", "g5h4"),
                highlights = listOf("e8", "g7"),
            ),
            FindMove(
                fen = "r1b1k2r/pppp1ppp/8/b2P4/2B4q/1Q6/PB3PP1/R4RK1 w kq - 0 15",
                prompt = t("White to play: the king is still in the centre. Open it.", "Aux Blancs : le roi est encore au centre. Ouvre-le."),
                line = listOf("b2g7"),
                explanation = t("15.Bxg7! Rg8 16.Rfe1+ Kd8 17.Qg3! and Fine resigned. The queen went hunting pawns, the king stayed in the centre: both were punished.", "15.Fxg7 ! Tg8 16.Tfe1+ Rd8 17.Dg3 ! et Fine abandonne. La dame est partie chasser les pions, le roi est resté au centre : les deux sont punis."),
                hint = t("Which pawn guards the h8 rook?", "Quel pion protège la tour h8 ?"),
            ),
            FindMove(
                fen = "r1bqnrk1/pp1pppbp/6p1/n3P3/3N4/1BN1B3/PPP2PPP/R2QK2R w KQ - 1 10",
                prompt = t("White to play: punish the knight on a5.", "Aux Blancs : punis le cavalier en a5."),
                line = listOf("b3f7", "g8f7", "d4e6"),
                explanation = t("10.Bxf7+! Kxf7 11.Ne6!! and the queen is lost: dxe6 12.Qxd8. Fischer–Reshevsky, New York 1958. Na5 had sent a defender to the rim.", "10.Fxf7+ ! Rxf7 11.Ce6 !! et la dame est perdue : dxe6 12.Dxd8. Fischer–Reshevsky, New York 1958. Ca5 avait envoyé un défenseur au bord."),
                hint = t("Lure the king to f7, then hit d8.", "Attire le roi en f7, puis vise d8."),
            ),
            FindMove(
                fen = "r1bqkb1r/p3pp1p/2p2np1/4p3/2B5/2N5/PPP2PPP/R1BQK2R w KQkq - 0 9",
                prompt = t("White to play: punish 8...dxe5?", "Aux Blancs : punis 8...dxe5 ?"),
                line = listOf("c4f7", "e8f7", "d1d8"),
                explanation = t("9.Bxf7+! Kxf7 10.Qxd8 wins the queen. Grabbing on e5 opened the d-file to Black's own queen: the Magnus Smith trap of the Sicilian.", "9.Fxf7+ ! Rxf7 10.Dxd8 gagne la dame. Prendre en e5 a ouvert la colonne d vers la dame noire : le piège Magnus Smith de la sicilienne."),
                hint = t("The d-file is open now.", "La colonne d est maintenant ouverte."),
            ),
            FindMove(
                fen = "rnbqkbnr/p3pppp/8/1p6/2pP4/4P3/1P3PPP/RNBQKBNR w KQkq - 0 6",
                prompt = t("White to play: Black clings to the c4 pawn. Punish it.", "Aux Blancs : les Noirs s'accrochent au pion c4. Punis-les."),
                line = listOf("d1f3", "b8c6", "f3c6"),
                explanation = t("6.Qf3! hits a8 down the long diagonal, and 6...Nc6 7.Qxc6+ wins a piece. To keep the gambit pawn, Black spent moves and opened the a8-h1 diagonal.", "6.Df3 ! vise a8 par la grande diagonale, et 6...Cc6 7.Dxc6+ gagne une pièce. Pour garder le pion, les Noirs ont perdu du temps et ouvert la diagonale a8-h1."),
                hint = t("Look at the a8 rook.", "Regarde la tour a8."),
            ),
            Show(
                fen = "rnbqkb1r/pppp1ppp/8/4P3/8/4n2P/PPPNPPP1/R1BQKBNR w KQkq - 1 5",
                text = t("Gibaud–Lazard, Paris 1924: 4.h3?? Ne3! and White resigned. The queen has no square, and fxe3 allows Qh4+ g3 Qxg3#. One careless move can end a master game.", "Gibaud–Lazard, Paris 1924 : 4.h3 ?? Ce3 ! et les Blancs abandonnent. La dame n'a plus de case, et fxe3 permet Dh4+ g3 Dxg3#. Un coup négligent suffit à perdre."),
                arrows = listOf("e3d1", "d8h4"),
                highlights = listOf("d1"),
            ),
            FindMove(
                fen = "r2q1rk1/pppbbppp/2np1n2/1B2p3/3PP3/2N2N2/PPP2PPP/R1BQR1K1 w - - 7 8",
                prompt = t("White to play: punish 7...O-O?", "Aux Blancs : punis 7...O-O ?"),
                line = listOf("b5c6", "d7c6", "d4e5", "d6e5", "d1d8"),
                explanation = t("8.Bxc6! Bxc6 9.dxe5 dxe5 10.Qxd8 Raxd8 11.Nxe5 and White wins material. Tarrasch–Marco, Dresden 1892: e5 could no longer be held.", "8.Fxc6 ! Fxc6 9.dxe5 dxe5 10.Dxd8 Taxd8 11.Cxe5 et les Blancs gagnent du matériel. Tarrasch–Marco, Dresde 1892 : e5 ne tenait plus."),
                hint = t("Remove a defender of e5.", "Élimine un défenseur de e5."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
