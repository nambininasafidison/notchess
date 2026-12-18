package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 12: defense. */
internal val world12Lessons: List<Lesson> = listOf(
    // Counterattack
    Lesson(
        "w12-01",
        listOf(
            Show(
                fen = "r1bqk2r/pppp1Npp/2n2n2/2b1p3/2B1P3/8/PPPP1PPP/RNBQK2R b KQkq - 0 5",
                text = t("Traxler's counterattack (Two Knights, 1890). The knight forks queen and rook. Passive defence loses material for nothing: hit the king instead.", "La contre-attaque Traxler (deux cavaliers, 1890). Le cavalier fourchette dame et tour. Défendre passivement perd du matériel pour rien : frappe plutôt le roi."),
                arrows = listOf("f7d8", "f7h8", "c5f2"),
                highlights = listOf("e1"),
            ),
            FindMove(
                fen = "r1bqk2r/pppp1Npp/2n2n2/2b1p3/2B1P3/8/PPPP1PPP/RNBQK2R b KQkq - 0 5",
                prompt = t("Black to play: answer the fork.", "Aux Noirs : réponds à la fourchette."),
                line = listOf("c5f2"),
                explanation = t("Bxf2+! The king must move, and Black gets real play for the rook. Qe7? Nxh8 leaves Black material down with nothing to show for it.", "Fxf2+ ! Le roi doit bouger, et les Noirs ont du vrai jeu pour la tour. De7 ? Cxh8 laisse les Noirs avec moins de matériel et rien en échange."),
                hint = t("Check first.", "L'échec d'abord."),
            ),
            FindMove(
                fen = "r1bqkbnr/pppp1ppp/8/4N3/2BnP3/8/PPPP1PPP/RNBQK2R b KQkq - 0 4",
                prompt = t("Black to play: White threatens Nxf7. Counterattack!", "Aux Noirs : les Blancs menacent Cxf7. Contre-attaque !"),
                line = listOf("d8g5"),
                explanation = t("Qg5! hits e5 and g2. Nxf7? Qxg2 Rf1 Qxe4+ Be2 Nf3# is the famous trap. Answer a threat with a bigger one.", "Dg5 ! attaque e5 et g2. Cxf7 ? Dxg2 Tf1 Dxe4+ Fe2 Cf3# est le piège célèbre. Réponds à une menace par une menace plus forte."),
                hint = t("Two targets for the queen.", "Deux cibles pour la dame."),
            ),
            FindMove(
                fen = "r2q1rk1/ppp2ppp/2n5/5b2/3p4/2N1N3/PPP2PPP/R2Q1RK1 w - - 0 12",
                prompt = t("White to play: d4 forks your knights. Limit the damage.", "Aux Blancs : d4 fourchette tes cavaliers. Limite les dégâts."),
                line = listOf("e3f5"),
                explanation = t("Nxf5! A desperado: one knight is lost anyway, so it takes the bishop first. dxc3 bxc3 and material is even. Saving one knight loses the other.", "Cxf5 ! Un desperado : un cavalier est perdu de toute façon, alors il prend le fou d'abord. dxc3 bxc3 et le matériel est égal. Sauver un cavalier perd l'autre."),
                hint = t("A doomed piece should take something.", "Une pièce condamnée doit prendre quelque chose."),
            ),
            FindMove(
                fen = "2r3k1/5ppp/8/6N1/7Q/8/Pp3PPP/1R4K1 b - - 0 1",
                prompt = t("Black to play: White threatens Qxh7#. Strike first.", "Aux Noirs : les Blancs menacent Dxh7#. Frappe le premier."),
                line = listOf("c8c1"),
                explanation = t("Rc1+! Rxc1 bxc1=Q#. White's mate never comes: before you defend, count whether your own attack is faster.", "Tc1+ ! Txc1 bxc1=D#. Le mat blanc n'arrive jamais : avant de défendre, compte si ta propre attaque est plus rapide."),
                hint = t("Deflect the rook from b1.", "Dévie la tour de b1."),
            ),
            Show(
                fen = "5rk1/pp4pp/4p3/2R3Q1/3n4/2q4r/P1P2PPP/5RK1 b - - 1 23",
                text = t("Levitsky–Marshall, Breslau 1912. White attacks the queen. Marshall played Qg3!!, where three pieces can take it: hxg3 Ne2#, fxg3 Ne2+ Kh1 Rxf1#. White resigned.", "Levitsky–Marshall, Breslau 1912. Les Blancs attaquent la dame. Marshall joua Dg3 !!, où trois pièces peuvent la prendre : hxg3 Ce2#, fxg3 Ce2+ Rh1 Txf1#. Abandon."),
                arrows = listOf("c3g3", "d4e2"),
                highlights = listOf("g3"),
            ),
            FindMove(
                fen = "1kr5/pp4pp/3p4/1Q3R2/4n2N/r4q2/PPP2P1P/1KR5 b - - 0 1",
                prompt = t("Black to play: your queen is attacked twice. Use Marshall's idea.", "Aux Noirs : ta dame est attaquée deux fois. Utilise l'idée de Marshall."),
                line = listOf("f3b3"),
                explanation = t("Qb3!! on the other wing: axb3 Nd2#, cxb3 Nd2+ Ka1 Rxc1#, and Qxb3 Nd2+ Ka1 Nxb3+ wins the queen back with a strong attack.", "Db3 !! sur l'autre aile : axb3 Cd2#, cxb3 Cd2+ Ra1 Txc1#, et Dxb3 Cd2+ Ra1 Cxb3+ regagne la dame avec une forte attaque."),
                hint = t("Offer the queen where the knight can fork.", "Offre la dame là où le cavalier peut fourchetter."),
            ),
        ),
    ),
    // Perpetual check and stalemate
    Lesson(
        "w12-03",
        listOf(
            Show(
                fen = "8/8/8/5K2/8/1Q6/p7/k7 w - - 0 1",
                text = t("Queen against a rook's pawn on the 7th: a draw. Black's king on a1 has no moves, so if White stops to bring the king closer, it is stalemate.", "Dame contre pion tour en 7e : nulle. Le roi noir en a1 n'a aucun coup, donc si les Blancs prennent le temps d'approcher leur roi, c'est pat."),
                arrows = listOf("f5e4"),
                highlights = listOf("a1"),
            ),
            FindMove(
                fen = "q6k/5Q1p/6pP/6P1/8/7P/P5P1/7K b - - 0 1",
                prompt = t("Black to play: Qg7# is coming. Save the game.", "Aux Noirs : Dg7# arrive. Sauve la partie."),
                line = listOf("a8g2"),
                explanation = t("Qxg2+! Kxg2 is forced, and Black has no legal move: stalemate. The king and pawns are frozen, so the queen gives herself up.", "Dxg2+ ! Rxg2 est forcé, et les Noirs n'ont plus de coup légal : pat. Le roi et les pions sont bloqués, alors la dame se sacrifie."),
                hint = t("Your king and pawns can't move.", "Ton roi et tes pions ne peuvent pas bouger."),
            ),
            FindMove(
                fen = "6k1/1R4p1/7p/8/8/7p/5q1P/7K w - - 0 1",
                prompt = t("White to play: a queen down. Save the game.", "Aux Blancs : une dame de moins. Sauve la partie."),
                line = listOf("b7g7"),
                explanation = t("Rxg7+! A desperado rook: Kxg7 is stalemate, and if the king runs, the rook keeps checking. Rb8+? Kh7 Rh8+ Kg6 loses.", "Txg7+ ! Une tour folle : Rxg7 est pat, et si le roi fuit, la tour continue les échecs. Tb8+ ? Rh7 Th8+ Rg6 perd."),
                hint = t("Your king has no moves. Get rid of the rook.", "Ton roi n'a aucun coup. Débarrasse-toi de la tour."),
            ),
            FindMove(
                fen = "8/8/8/8/1Q3K2/8/2p5/1k6 b - - 0 1",
                prompt = t("Black to play: queen against c-pawn. Hold the draw.", "Aux Noirs : dame contre pion c. Tiens la nulle."),
                line = listOf("b1a1"),
                explanation = t("Ka1! In the corner, Qxc2 is always stalemate, so the white king never gets time to approach. Ka2 also holds. Kc1? Ke3 Kd1 Qd2# loses.", "Ra1 ! Dans le coin, Dxc2 est toujours pat, donc le roi blanc n'a jamais le temps d'approcher. Ra2 tient aussi. Rc1 ? Re3 Rd1 Dd2# perd."),
                hint = t("Go to the corner.", "Va dans le coin."),
                alsoAccepted = listOf("b1a2"),
            ),
            FindMove(
                fen = "8/7k/6p1/p6p/2Q2P1P/4q1P1/7K/r7 w - - 0 1",
                prompt = t("White to play: a rook down. Find the draw.", "Aux Blancs : une tour de moins. Trouve la nulle."),
                line = listOf("c4f7", "h7h6", "f7f8"),
                explanation = t("Qf7+! Kh6 Qf8+ Kh7 Qf7+: the pawns on f4 and h4 take g5, so the king can't escape. Perpetual check.", "Df7+ ! Rh6 Df8+ Rh7 Df7+ : les pions f4 et h4 prennent g5, le roi ne peut pas s'échapper. Échec perpétuel."),
                hint = t("Which squares can the king use?", "Quelles cases le roi peut-il utiliser ?"),
            ),
            Show(
                fen = "8/8/8/2bk4/8/5K2/8/1R6 b - - 0 1",
                text = t("Rook against bishop is usually a draw. Hide the king in a corner the bishop does not control (here a8 or h1): the bishop blocks checks and mating tries end in stalemate.", "Tour contre fou, c'est en général nul. Cache le roi dans un coin que le fou ne contrôle pas (ici a8 ou h1) : le fou pare les échecs et les tentatives de mat finissent en pat."),
                highlights = listOf("a8", "h1"),
            ),
            PlayOut(
                fen = "8/8/8/2bk4/8/5K2/8/1R6 b - - 0 1",
                prompt = t("Black to play: a rook down. Hold the draw.", "Aux Noirs : une tour de moins. Tiens la nulle."),
                goal = PlayGoal.DRAW,
                engineElo = 2200,
                maxMoves = 30,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
