package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 20: the engine. */
internal val world20Lessons: List<Lesson> = listOf(
    // Think like an engine
    Lesson(
        "w20-01",
        listOf(
            Show(
                fen = "r1r1q1k1/6p1/3b1p1p/1p1PpP2/1Pp5/2P4P/R1B2QP1/R5K1 w - - 0 37",
                text = t("Deep Blue–Kasparov, New York 1997, game 2. Kasparov expected the greedy Qb6. The machine played axb5 and now 37.Be4!, a quiet squeeze. He suspected human help.", "Deep Blue–Kasparov, New York 1997, 2e partie. Kasparov attendait le gourmand Db6. La machine a joué axb5 puis 37.Fe4 !, une pression tranquille. Il a cru à une aide humaine."),
                arrows = listOf("c2e4"),
            ),
            FindMove(
                fen = "1r6/5kp1/RqQb1p1p/1p1PpP2/1Pp1B3/2P4P/6P1/5K2 b - - 14 45",
                prompt = t("Black to play: Kasparov resigned here. Find the move he missed.", "Aux Noirs : Kasparov a abandonné ici. Trouve le coup qu'il a manqué."),
                line = listOf("b6e3"),
                explanation = t("Same game: Qe3! goes after the white king with checks, and analysts soon found a draw. Every other move loses. Kasparov had already resigned.", "Même partie : De3 ! part à l'assaut du roi blanc avec des échecs, et les analystes ont vite trouvé la nulle. Tout autre coup perd. Kasparov avait abandonné."),
                hint = t("Bring the queen closer to the white king.", "Rapproche la dame du roi blanc."),
            ),
            FindMove(
                fen = "r1bqkb1r/pp1n1pp1/2p1pn1p/6N1/3P4/3B1N2/PPP2PPP/R1BQK2R w KQkq - 0 8",
                prompt = t("White to play: Black's last move ...h6 was a mistake. Punish it.", "Aux Blancs : le dernier coup noir ...h6 était une erreur. Punis-le."),
                line = listOf("g5e6"),
                explanation = t("Deep Blue–Kasparov, 1997, game 6: Nxe6! After Qe7 O-O fxe6 Bg6+ the black king is stuck in the centre. Kasparov resigned on move 19 and lost the match.", "Deep Blue–Kasparov, 1997, 6e partie : Cxe6 ! Après De7 O-O fxe6 Fg6+, le roi noir reste coincé au centre. Kasparov a abandonné au 19e coup et perdu le match."),
                hint = t("Don't retreat the knight: sacrifice it.", "Ne recule pas le cavalier : sacrifie-le."),
            ),
            FindMove(
                fen = "6rr/1k3p2/1pb1p1np/p1p1P2R/2P3R1/2P1B3/P1BK1PP1/8 b - - 5 26",
                prompt = t("Black to play: Carlsen's last move, Kd2, was a blunder.", "Aux Noirs : le dernier coup de Carlsen, Rd2, était une gaffe."),
                line = listOf("g6e5"),
                explanation = t("Carlsen–Anand, Sochi 2014, game 6: Nxe5! Rxg8 Nxc4+ Ke2 Rxg8 and Black is two pawns up. Both players missed it; Anand played a4? and lost.", "Carlsen–Anand, Sotchi 2014, 6e partie : Cxe5 ! Txg8 Cxc4+ Re2 Txg8 et les Noirs ont deux pions de plus. Les deux joueurs l'ont manqué ; Anand a joué a4 ? et perdu."),
                hint = t("The king on d2 can be checked from c4.", "Le roi d2 peut recevoir un échec depuis c4."),
            ),
            FindMove(
                fen = "4rrk1/1bpR1p2/1pq1pQp1/p3P2p/P1PR3P/5NK1/2P2PP1/8 w - - 4 33",
                prompt = t("White to play: the attack needs one more piece.", "Aux Blancs : l'attaque a besoin d'une pièce de plus."),
                line = listOf("g3f4"),
                explanation = t("Short–Timman, Tilburg 1991: Kf4! The king walks on to g5 and h6 to support Qg7#. Timman resigned after Kg5. A walk engines find at once.", "Short–Timman, Tilburg 1991 : Rf4 ! Le roi marche vers g5 et h6 pour soutenir Dg7#. Timman a abandonné après Rg5. Une marche que les moteurs trouvent aussitôt."),
                hint = t("Which piece can reach h6?", "Quelle pièce peut atteindre h6 ?"),
            ),
            FindMove(
                fen = "8/8/4kpp1/3p1b2/p6P/2B5/6P1/6K1 b - - 0 47",
                prompt = t("Black to play and win: clear the road for the king.", "Aux Noirs de jouer et gagner : dégage la route du roi."),
                line = listOf("f5h3"),
                explanation = t("Topalov–Shirov, Linares 1998: Bh3!! frees f5 with tempo. After gxh3 Kf5 and Ke4, the king escorts the d- and a-pawns. Humans call it genius; engines see it at once.", "Topalov–Shirov, Linares 1998 : Fh3 !! libère f5 avec gain de temps. Après gxh3 Rf5 et Re4, le roi escorte les pions d et a. Génial pour nous, évident pour un moteur."),
                hint = t("Give the bishop away.", "Donne le fou."),
            ),
            PlayOut(
                fen = "8/8/5pp1/3p1k2/p6P/2B4P/5K2/8 b - - 2 49",
                prompt = t("After Bh3 gxh3 Kf5 Kf2: finish Shirov's win. Promote a pawn.", "Après Fh3 gxh3 Rf5 Rf2 : termine le gain de Shirov. Va à dame."),
                goal = PlayGoal.PROMOTE,
                engineElo = 3200,
                maxMoves = 40,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
