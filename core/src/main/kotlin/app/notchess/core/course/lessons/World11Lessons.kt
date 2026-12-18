package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 11: tactical vision. */
internal val world11Lessons: List<Lesson> = listOf(
    // The in-between move
    Lesson(
        "w11-01",
        listOf(
            Show(
                fen = "r3r1k1/pp3pbp/1Bp1b1p1/8/2BP4/Q1n2N2/P4PPP/3R1K1R b - - 0 18",
                text = t("Byrne–Fischer, New York 1956. White just took the queen on b6. Recapturing is natural, but a capture can wait: first look for a stronger forcing move.", "Byrne–Fischer, New York 1956. Les Blancs viennent de prendre la dame en b6. Reprendre est naturel, mais une prise peut attendre : cherche d'abord plus fort."),
                arrows = listOf("e6c4"),
                highlights = listOf("b6", "f1"),
            ),
            FindMove(
                fen = "r3r1k1/pp3pbp/1Bp1b1p1/8/2BP4/Q1n2N2/P4PPP/3R1K1R b - - 0 18",
                prompt = t("Black to play: the queen is gone. Find better than axb6.", "Aux Noirs : la dame est perdue. Trouve mieux que axb6."),
                line = listOf("e6c4", "f1g1", "c3e2"),
                explanation = t("Bxc4+! Kg1 Ne2+ starts a windmill of knight checks. Fischer grabbed a bishop and a pawn, then b6 and the d1 rook: far more than a queen.", "Fxc4+ ! Rg1 Ce2+ lance un moulin d'échecs de cavalier. Fischer rafle un fou et un pion, puis b6 et la tour d1 : bien plus qu'une dame."),
                hint = t("Start with a check.", "Commence par un échec."),
            ),
            FindMove(
                fen = "3r2k1/pp2bppp/q1p2B2/8/8/2N5/PPPQ1PPP/3R2K1 b - - 0 18",
                prompt = t("Black to play: White took on f6. How do you answer?", "Aux Noirs : les Blancs ont pris en f6. Comment réponds-tu ?"),
                line = listOf("d8d2"),
                explanation = t("Rxd2! first, then Bxf6: Black wins the queen for a rook. Bxf6?? loses to Qxd8+ Bxd8 Rxd8#, and gxf6 only gives equality.", "Txd2 ! d'abord, puis Fxf6 : les Noirs gagnent la dame contre une tour. Fxf6 ?? perd sur Dxd8+ Fxd8 Txd8#, et gxf6 ne fait qu'égaliser."),
                hint = t("Bxf6 opened the d-file.", "Fxf6 a ouvert la colonne d."),
            ),
            FindMove(
                fen = "r3r2k/pp3p1p/6p1/4N3/2n5/1P6/PB3PPP/3q1RK1 w - - 0 18",
                prompt = t("White to play: Black just took your queen. Recapture?", "Aux Blancs : les Noirs viennent de prendre ta dame. Reprendre ?"),
                line = listOf("e5c4"),
                explanation = t("Nxc4+! A discovered check that wins the knight first: Kg8, and only then Rxd1. Rxd1? at once runs into Nxb2, and White loses material instead.", "Cxc4+ ! Un échec à la découverte qui gagne d'abord le cavalier : Rg8, et seulement alors Txd1. Txd1 ? tout de suite se heurte à Cxb2, et ce sont les Blancs qui perdent du matériel."),
                hint = t("The b2 bishop is aimed at h8.", "Le fou b2 vise h8."),
            ),
            FindMove(
                fen = "3r2k1/ppp2pp1/4q2p/8/8/2b2Q2/PPP2PPP/3R2K1 w - - 0 22",
                prompt = t("White to play: Black took on c3. Win material.", "Aux Blancs : les Noirs ont pris en c3. Gagne du matériel."),
                line = listOf("d1d8"),
                explanation = t("Rxd8+! The bishop on c3 no longer guards d8. Kh7, then Qxc3: White is a rook up. bxc3? Rxd1+ Qxd1 Qxa2 leaves White worse.", "Txd8+ ! Le fou c3 ne garde plus d8. Rh7, puis Dxc3 : les Blancs ont une tour de plus. bxc3 ? Txd1+ Dxd1 Dxa2 et les Blancs sont moins bien."),
                hint = t("Which piece did the bishop stop guarding?", "Quelle pièce le fou ne garde-t-il plus ?"),
            ),
            FindMove(
                fen = "rnbqk1nr/ppp2ppp/8/4P3/1bPp4/4P3/PP1B1PPP/RN1QKBNR b KQkq - 1 5",
                prompt = t("Black to play: the bishop on b4 is attacked. Ignore it.", "Aux Noirs : le fou b4 est attaqué. Ignore-le."),
                line = listOf("d4e3"),
                explanation = t("dxe3! hits f2 first. White must play fxe3: Bxb4?? exf2+ Ke2 fxg1=N+! is the Lasker trap (Albin Counter-Gambit).", "dxe3 ! frappe f2 d'abord. Les Blancs doivent jouer fxe3 : Fxb4 ?? exf2+ Re2 fxg1=C+ ! est le piège de Lasker (contre-gambit Albin)."),
                hint = t("Capture with the d-pawn.", "Prends avec le pion d."),
            ),
            Show(
                fen = "rnbqk1nr/ppp2ppp/8/4P3/1BP5/8/PP2K1PP/RN1Q1BnR w kq - 0 8",
                text = t("The Lasker trap: 6.Bxb4? exf2+ 7.Ke2 fxg1=N+! Now 8.Rxg1 Bg4+ skewers the queen. One in-between capture led to a winning underpromotion.", "Le piège de Lasker : 6.Fxb4 ? exf2+ 7.Re2 fxg1=C+ ! Si 8.Txg1 Fg4+ enfile la dame. Une prise intermédiaire a mené à une sous-promotion gagnante."),
                arrows = listOf("c8g4", "g4d1"),
                highlights = listOf("g1", "e2"),
            ),
        ),
    ),
    // X-rays and clearance
    Lesson(
        "w11-03",
        listOf(
            Show(
                fen = "3r2k1/ppq2p1p/6pQ/4n3/2P5/1P6/PB3PPP/R5K1 w - - 0 1",
                text = t("X-ray: the b2 bishop sees g7 through the e5 knight. If the knight moves, Qg7# follows. The knight is frozen, and a frozen piece is a target.", "Rayon X : le fou b2 voit g7 à travers le cavalier e5. Si le cavalier bouge, Dg7# suit. Le cavalier est paralysé, et une pièce paralysée est une cible."),
                arrows = listOf("b2g7", "h6g7"),
                highlights = listOf("e5"),
            ),
            FindMove(
                fen = "3r2k1/ppq2p1p/6pQ/4n3/2P5/1P6/PB3PPP/R5K1 w - - 0 1",
                prompt = t("White to play: win material.", "Aux Blancs : gagne du matériel."),
                line = listOf("f2f4"),
                explanation = t("f4! attacks the frozen knight. It can't move (Qg7#), so f6 fxe5 or Nf3+ gxf3 costs Black a piece.", "f4 ! attaque le cavalier paralysé. Il ne peut pas bouger (Dg7#), donc f6 fxe5 ou Cf3+ gxf3 coûte une pièce aux Noirs."),
                hint = t("Attack the knight with a pawn.", "Attaque le cavalier avec un pion."),
            ),
            FindMove(
                fen = "4r1k1/1p3ppp/p3q3/8/Q7/8/PPr2PPP/4R1K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("a4e8", "e6e8", "e1e8"),
                explanation = t("Qxe8+! Qxe8 Rxe8#. The e1 rook X-rays through the black queen: once she leaves e6 to recapture, the file opens.", "Dxe8+ ! Dxe8 Txe8#. La tour e1 voit à travers la dame noire : dès qu'elle quitte e6 pour reprendre, la colonne s'ouvre."),
                hint = t("The black queen guards e8, but she stands on the e-file.", "La dame noire garde e8, mais elle est sur la colonne e."),
            ),
            FindMove(
                fen = "1rr3k1/q6p/p4BpQ/1p3p2/3P4/7P/PP3PP1/4R1K1 w - - 0 1",
                prompt = t("White to play: only the queen stops Qg7#. Cut her off.", "Aux Blancs : seule la dame empêche Dg7#. Coupe-la."),
                line = listOf("e1e7"),
                explanation = t("Re7! interferes on the 7th rank: the queen no longer sees g7. Qxe7 Bxe7 wins the queen for a rook; anything else allows Qg7#.", "Te7 ! fait interception sur la 7e rangée : la dame ne voit plus g7. Dxe7 Fxe7 gagne la dame contre une tour ; sinon Dg7#."),
                hint = t("Put a piece between a7 and g7.", "Place une pièce entre a7 et g7."),
            ),
            Show(
                fen = "r4r1k/pp4Rp/1q3P2/8/8/6Q1/PP3PPP/6K1 w - - 0 1",
                text = t("Clearance: sometimes your own piece is in the way. The queen wants g7, where the f6 pawn would guard her, but the rook stands there. Move it away with tempo.", "Dégagement : parfois ta propre pièce gêne. La dame veut aller en g7, protégée par le pion f6, mais la tour y est. Écarte-la avec gain de temps."),
                arrows = listOf("g3g7"),
                highlights = listOf("g7"),
            ),
            FindMove(
                fen = "r4r1k/pp4Rp/1q3P2/8/8/6Q1/PP3PPP/6K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("g7h7", "h8h7", "g3g7"),
                explanation = t("Rxh7+! clears g7 with check. Kxh7 is forced, since the queen covers g8, and Qg7# follows. Black's extra rook doesn't matter.", "Txh7+ ! libère g7 avec échec. Rxh7 est forcé, car la dame couvre g8, et Dg7# suit. La tour de plus des Noirs ne compte pas."),
                hint = t("Vacate g7 with check.", "Libère g7 avec échec."),
            ),
            FindMove(
                fen = "6k1/pp4pp/1q6/5N2/8/8/PPr3PP/5R1K w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("f5e7", "g8h8", "f1f8"),
                explanation = t("Ne7+! clears the f-file with check and covers g8. Kh8 Rf8#. Clearance: move the piece in the way, ideally with tempo.", "Ce7+ ! dégage la colonne f avec échec et couvre g8. Rh8 Tf8#. Le dégagement : écarte la pièce qui gêne, si possible avec gain de temps."),
                hint = t("The knight blocks the rook.", "Le cavalier gêne la tour."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
