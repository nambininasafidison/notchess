package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 17: sacrifices. */
internal val world17Lessons: List<Lesson> = listOf(
    // The attacking sacrifice
    Lesson(
        "w17-01",
        listOf(
            Show(
                fen = "r1b2rk1/pp1n1ppp/1qn1p3/3pP3/3P4/2PB1N2/P4PPP/RN1QR1K1 w - - 0 11",
                text = t("The Greek gift checklist: a bishop aims at h7, a knight can jump to g5, the queen can reach h5, and no knight on f6 guards h7. Here all four are true.", "La liste du sacrifice grec : un fou vise h7, un cavalier peut sauter en g5, la dame peut atteindre h5, et aucun cavalier en f6 ne garde h7. Ici, tout y est."),
                arrows = listOf("d3h7", "f3g5", "d1h5"),
                highlights = listOf("h7"),
            ),
            FindMove(
                fen = "r1b2rk1/pp1n1ppp/1qn1p3/3pP3/3P4/2PB1N2/P4PPP/RN1QR1K1 w - - 0 11",
                prompt = t("White to play: the classic sacrifice and its follow-up.", "Aux Blancs : le sacrifice classique et sa suite."),
                line = listOf("d3h7", "g8h7", "f3g5"),
                explanation = t("Bxh7+! Kxh7 Ng5+. Kg8 Qh5 mates soon, Kh8 Qh5+ Kg8 Qh7#, and Kg6 Qd3+ f5 Qg3 keeps a winning attack. Check every king move before you give the bishop.", "Fxh7+ ! Rxh7 Cg5+. Rg8 Dh5 mate bientôt, Rh8 Dh5+ Rg8 Dh7#, et Rg6 Dd3+ f5 Dg3 garde une attaque gagnante. Vérifie chaque coup de roi avant de donner le fou."),
                hint = t("Bishop, knight, then queen.", "Le fou, le cavalier, puis la dame."),
            ),
            FindMove(
                fen = "5rk1/pp3ppp/2n1p3/q3B3/8/6R1/PP3PPP/3Q2K1 w - - 0 1",
                prompt = t("White to play: the e5 bishop rakes the long diagonal. Mate.", "Aux Blancs : le fou e5 balaie la grande diagonale. Mate."),
                line = listOf("g3g7", "g8h8", "g7g8", "h8g8", "d1g4"),
                explanation = t("Rxg7+! Kh8 Rg8+!! Kxg8 Qg4#. The rook is given twice: first to open g7 for the bishop, then to drag the king to g8 under the queen's check.", "Txg7+ ! Rh8 Tg8+ !! Rxg8 Dg4#. La tour se donne deux fois : d'abord pour ouvrir g7 au fou, puis pour attirer le roi en g8 sous l'échec de la dame."),
                hint = t("The h8 square already belongs to the bishop.", "La case h8 appartient déjà au fou."),
            ),
            Show(
                fen = "r4rk1/1bq1bppp/pp2p3/n1pp4/2P2P2/1P1BP3/PB1PQ1PP/RN3RK1 w - - 0 12",
                text = t("The double bishop sacrifice: d3 aims at h7, b2 at g7. Give both, and the king is bare; then the queen checks from g4 and the f1 rook swings to h3.", "Le double sacrifice de fous : d3 vise h7, b2 vise g7. Donne les deux, et le roi est nu ; ensuite la dame fait échec en g4 et la tour f1 bascule en h3."),
                arrows = listOf("d3h7", "b2g7"),
                highlights = listOf("h7", "g7"),
            ),
            FindMove(
                fen = "r4rk1/1bq1bppp/pp2p3/n1pp4/2P2P2/1P1BP3/PB1PQ1PP/RN3RK1 w - - 0 12",
                prompt = t("White to play: both bishops for the king.", "Aux Blancs : les deux fous pour le roi."),
                line = listOf("d3h7", "g8h7", "e2h5", "h7g8", "b2g7"),
                explanation = t("Bxh7+! Kxh7 Qh5+ Kg8 Bxg7!! Kxg7 Qg4+ Kh7 Rf3, and Black must give the queen to stop Rh3#. Declining with f6 loses too: Qg6 and Bh6+.", "Fxh7+ ! Rxh7 Dh5+ Rg8 Fxg7 !! Rxg7 Dg4+ Rh7 Tf3, et les Noirs doivent donner la dame pour parer Th3#. Refuser par f6 perd aussi : Dg6 et Fh6+."),
                hint = t("Start with the bishop that hits h7.", "Commence par le fou qui vise h7."),
            ),
            FindMove(
                fen = "5rk1/pp3ppp/1qb1p3/3N3Q/8/5R2/PP3PPP/6K1 w - - 0 1",
                prompt = t("White to play: mate in three.", "Aux Blancs : mat en trois coups."),
                line = listOf("d5e7", "g8h8", "h5h7", "h8h7", "f3h3"),
                explanation = t("Ne7+! Kh8 Qxh7+!! Kxh7 Rh3#. The knight covers g8 and g6, the queen is given to drag the king to h7, and the rook mates on the open h-file.", "Ce7+ ! Rh8 Dxh7+ !! Rxh7 Th3#. Le cavalier couvre g8 et g6, la dame se donne pour attirer le roi en h7, et la tour mate sur la colonne h ouverte."),
                hint = t("Your knight can cover g8 and g6 at once.", "Ton cavalier peut couvrir g8 et g6 à la fois."),
            ),
            FindMove(
                fen = "2b2rk1/pp3pp1/1q2p3/8/8/3B3R/PPP2PP1/3Q2K1 w - - 0 1",
                prompt = t("White to play: the h-file is open. Mate.", "Aux Blancs : la colonne h est ouverte. Mate."),
                line = listOf("h3h8", "g8h8", "d1h5", "h8g8", "h5h7"),
                explanation = t("Rh8+!! Kxh8 Qh5+ Kg8 Qh7#. The rook is given to pull the king into the queen's check, and the d3 bishop guards h7 for the mate.", "Th8+ !! Rxh8 Dh5+ Rg8 Dh7#. La tour se donne pour attirer le roi sous l'échec de la dame, et le fou d3 protège h7 pour le mat."),
                hint = t("Give the rook so the queen arrives with check.", "Donne la tour pour que la dame arrive avec échec."),
            ),
        ),
    ),
    // The positional sacrifice
    Lesson(
        "w17-03",
        listOf(
            Show(
                fen = "r3k2r/pp1qn1pp/2p2p2/8/3P4/5N2/PP2QPPP/2R1R1K1 w kq - 0 17",
                text = t("Steinitz–von Bardeleben, Hastings 1895. The black king is still in the centre and the e7 knight is pinned. Steinitz wants the d4 square for his knight.", "Steinitz–von Bardeleben, Hastings 1895. Le roi noir est encore au centre et le cavalier e7 est cloué. Steinitz veut la case d4 pour son cavalier."),
                highlights = listOf("e8", "e7", "d4"),
            ),
            FindMove(
                fen = "r3k2r/pp1qn1pp/2p2p2/8/3P4/5N2/PP2QPPP/2R1R1K1 w kq - 0 17",
                prompt = t("White to play: give a pawn for lasting pressure.", "Aux Blancs : donne un pion pour une pression durable."),
                line = listOf("d4d5"),
                explanation = t("d5! cxd5 Nd4: the knight heads for e6 or f5 and the king never gets out. Steinitz won with the famous 22.Rxe7+!", "d5 ! cxd5 Cd4 : le cavalier file vers e6 ou f5 et le roi ne sort jamais. Steinitz a gagné par le célèbre 22.Txe7+ !"),
                hint = t("Free d4 for the knight.", "Libère d4 pour le cavalier."),
            ),
            FindMove(
                fen = "rnbqkb1r/p4p2/2p1pn1p/1p2P1p1/2pP3B/2N2N2/PP3PPP/R2QKB1R w KQkq - 0 9",
                prompt = t("White to play: the h4 bishop is attacked. Strike first.", "Aux Blancs : le fou h4 est attaqué. Frappe le premier."),
                line = listOf("f3g5", "h6g5", "h4g5"),
                explanation = t("Nxg5! hxg5 Bxg5: the pinned f6 knight falls to exf6, and the f6 pawn becomes a thorn in Black's camp. The Botvinnik System; Bg3? is too slow.", "Cxg5 ! hxg5 Fxg5 : le cavalier f6 cloué tombe après exf6, et le pion f6 devient une épine dans le camp noir. Le système Botvinnik ; Fg3 ? est trop lent."),
                hint = t("Remove the pawn that attacks your bishop.", "Élimine le pion qui attaque ton fou."),
            ),
            FindMove(
                fen = "r4rk1/3q2pp/p2bp3/1b1p1p1n/1p1PP3/6PP/PP1B1PBK/1NRQ2R1 b - - 0 20",
                prompt = t("Black to play: the h5 knight is attacked. Ignore it.", "Aux Noirs : le cavalier h5 est attaqué. Ignore-le."),
                line = listOf("f5e4"),
                explanation = t("fxe4! Qxh5 Rxf2 (Sämisch–Nimzowitsch, Copenhagen 1923). Two pawns for the knight, but the f-file and the light squares are Black's.", "fxe4 ! Dxh5 Txf2 (Sämisch–Nimzowitsch, Copenhague 1923). Deux pions pour le cavalier, mais la colonne f et les cases blanches sont aux Noirs."),
                hint = t("Open the f-file.", "Ouvre la colonne f."),
            ),
            Show(
                fen = "6k1/3q2p1/p2bp2p/3p1r2/1p1Pp3/3bQ1PP/PP1B1rB1/1N2R1RK w - - 0 26",
                text = t("The Immortal Zugzwang, five moves later. After 25...h6!, every white move loses something, and White resigned. The knight bought a total bind.", "Le Zugzwang immortel, cinq coups plus tard. Après 25...h6 !, chaque coup blanc perd quelque chose, et les Blancs ont abandonné. Le cavalier a acheté un étau total."),
                highlights = listOf("f2", "d3", "e4"),
            ),
            FindMove(
                fen = "8/ppp5/8/PPP5/8/8/5k2/7K w - - 0 1",
                prompt = t("White to play: three pawns against three. Make a queen.", "Aux Blancs : trois pions contre trois. Fais une dame."),
                line = listOf("b5b6", "a7b6", "c5c6", "b7c6", "a5a6"),
                explanation = t("b6! axb6 c6! bxc6 a6 and the a-pawn queens (after b6 cxb6, a6! wins the same way). Two pawns for one unstoppable passer.", "b6 ! axb6 c6 ! bxc6 a6 et le pion a va à dame (après b6 cxb6, a6 ! gagne pareil). Deux pions pour un pion passé imparable."),
                hint = t("Start in the middle.", "Commence par le milieu."),
            ),
            FindMove(
                fen = "8/5k1p/p5p1/Pp6/1P4n1/3B4/6PP/6K1 w - - 0 1",
                prompt = t("White to play: turn the queenside pawns into a winner.", "Aux Blancs : transforme les pions de l'aile dame en gain."),
                line = listOf("d3b5"),
                explanation = t("Bxb5! If axb5, a6 and the pawn queens: the g4 knight is too far. So Black declines, Bxa6 follows, and the connected a- and b-pawns decide.", "Fxb5 ! Si axb5, a6 et le pion va à dame : le cavalier g4 est trop loin. Les Noirs refusent donc, Fxa6 suit, et les pions a et b liés décident."),
                hint = t("The a-pawn wants to reach a6.", "Le pion a veut atteindre a6."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
