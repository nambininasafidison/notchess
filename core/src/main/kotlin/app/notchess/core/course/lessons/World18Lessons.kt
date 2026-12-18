package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 18: against the machine. */
internal val world18Lessons: List<Lesson> = listOf(
    // Convert against the engine
    Lesson(
        "w18-01",
        listOf(
            Show(
                fen = "7r/8/8/1k6/4P3/4K3/8/2R5 b - - 1 1",
                text = t("Cut off by two files, the black king can't help: the rook on the c-file keeps it on a and b, and the e-pawn walks up with its king. One file is often not enough.", "Coupé de deux colonnes, le roi noir ne peut pas aider : la tour sur la colonne c le garde en a et b, et le pion e avance avec son roi. Une colonne ne suffit souvent pas."),
                arrows = listOf("c1c8"),
                highlights = listOf("b5"),
            ),
            FindMove(
                fen = "r7/8/1k6/8/4P3/4K3/8/7R w - - 0 1",
                prompt = t("White to play: cut the king off the right way.", "Aux Blancs : coupe le roi de la bonne façon."),
                line = listOf("h1c1"),
                explanation = t("Rc1! keeps the king two files from the pawn, then king and pawn march up together. Rd1? Kc5 cuts it off by only one file, and Black draws.", "Tc1 ! garde le roi à deux colonnes du pion, puis roi et pion avancent ensemble. Td1 ? Rc5 ne le coupe que d'une colonne, et les Noirs font nulle."),
                hint = t("Two files, not one.", "Deux colonnes, pas une."),
            ),
            FindMove(
                fen = "3r4/4kppp/8/8/P7/5P2/5KPP/3R4 w - - 0 1",
                prompt = t("White to play: choose the right exchange.", "Aux Blancs : choisis le bon échange."),
                line = listOf("d1d8"),
                explanation = t("Rxd8! Kxd8 and the pawn ending is won: the black king must chase the a-pawn while yours eats the kingside. With rooks on, Black keeps drawing chances.", "Txd8 ! Rxd8 et la finale de pions est gagnée : le roi noir doit chasser le pion a pendant que le tien mange l'aile roi. Avec les tours, les Noirs gardent des chances de nulle."),
                hint = t("Pawn endings are the easiest to calculate.", "Les finales de pions sont les plus faciles à calculer."),
            ),
            PlayOut(
                fen = "8/8/3K2k1/3P4/8/8/r7/4R3 w - - 0 1",
                prompt = t("White to play: queen the pawn and keep the queen against the engine.", "Aux Blancs : fais une dame et garde-la face au moteur."),
                goal = PlayGoal.PROMOTE,
                engineElo = 3000,
                maxMoves = 40,
            ),
            Show(
                fen = "8/5K2/8/8/8/8/1pk5/7Q w - - 0 1",
                text = t("Queen against a pawn on the 7th: check or pin until the king has to block its own pawn. That free tempo brings your king one step closer. Repeat, then mate.", "Dame contre pion en 7e : échec ou clouage jusqu'à ce que le roi bloque son propre pion. Ce temps gagné rapproche ton roi d'un pas. Répète, puis mate."),
                arrows = listOf("h1e4"),
                highlights = listOf("b1"),
            ),
            PlayOut(
                fen = "8/5K2/8/8/8/8/1pk5/7Q w - - 0 1",
                prompt = t("White to play: win the pawn and mate the engine.", "Aux Blancs : gagne le pion et mate le moteur."),
                goal = PlayGoal.MATE,
                engineElo = 3200,
                maxMoves = 40,
            ),
        ),
    ),
    // Hold against the engine
    Lesson(
        "w18-03",
        listOf(
            Show(
                fen = "5k2/1R6/4K3/4P3/8/8/8/r7 b - - 0 1",
                text = t("Short-side defence: the king stands on the short side of the pawn (f8), the rook far away on the long side. From there its side checks keep the white king busy.", "Défense du petit côté : le roi se place du petit côté du pion (f8), la tour loin, du grand côté. De là, ses échecs de côté occupent le roi blanc."),
                arrows = listOf("a1a6"),
                highlights = listOf("f8"),
            ),
            FindMove(
                fen = "8/3k4/4PK2/8/8/8/6r1/5R2 b - - 0 1",
                prompt = t("Black to play: where does your king belong?", "Aux Noirs : où ton roi doit-il aller ?"),
                line = listOf("d7e8"),
                explanation = t("Ke8! The king blocks the pawn, and the rook checks from behind or from the side. Kd8? Kf7, or Kd6? e7, and the pawn queens.", "Re8 ! Le roi bloque le pion, et la tour fait échec par derrière ou de côté. Rd8 ? Rf7, ou Rd6 ? e7, et le pion va à dame."),
                hint = t("In front of the pawn.", "Devant le pion."),
            ),
            PlayOut(
                fen = "7r/8/5k2/2KP4/8/8/3R4/8 b - - 0 1",
                prompt = t("Black to play: only one move holds. Find it, then survive 40 moves.", "Aux Noirs : un seul coup tient. Trouve-le, puis survis 40 coups."),
                goal = PlayGoal.DRAW,
                engineElo = 3000,
                maxMoves = 40,
            ),
            FindMove(
                fen = "5r2/8/8/1k6/3KP3/1R6/8/8 b - - 0 1",
                prompt = t("Black to play: bring the king back before it's cut off.", "Aux Noirs : ramène ton roi avant qu'il soit coupé."),
                line = listOf("b5c6"),
                explanation = t("Kc6! heads for the pawn: Rb4 Kd6 e5+ Ke7, and the king stands in front. Ka4? hits the rook but walks away: Rb6, and the pawn runs.", "Rc6 ! file vers le pion : Tb4 Rd6 e5+ Re7, et le roi se place devant. Ra4 ? attaque la tour mais s'éloigne : Tb6, et le pion file."),
                hint = t("Go toward the pawn, not the rook.", "Va vers le pion, pas vers la tour."),
            ),
            FindMove(
                fen = "8/6k1/4n3/5KP1/8/3B3P/8/8 b - - 0 1",
                prompt = t("Black to play: build a fortress.", "Aux Noirs : construis une forteresse."),
                line = listOf("e6g5"),
                explanation = t("Nxg5! Kxg5 Kh8: bishop and h-pawn can't win, as the bishop never controls h8. Keep the knight and the g- and h-pawns win slowly.", "Cxg5 ! Rxg5 Rh8 : fou et pion h ne gagnent pas, car le fou ne contrôle jamais h8. Garde le cavalier et les pions g et h finissent par gagner."),
                hint = t("Leave White only the wrong pawn.", "Ne laisse aux Blancs que le mauvais pion."),
            ),
            PlayOut(
                fen = "8/8/4k3/8/8/2BK4/r7/6R1 b - - 0 1",
                prompt = t("Black to play: rook against rook and bishop. Survive 40 moves.", "Aux Noirs : tour contre tour et fou. Survis 40 coups."),
                goal = PlayGoal.DRAW,
                engineElo = 3200,
                maxMoves = 40,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
