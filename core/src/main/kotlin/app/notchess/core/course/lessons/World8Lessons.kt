package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 8: attacking the king. */
internal val world8Lessons: List<Lesson> = listOf(
    // Opposite-side castling
    Lesson(
        "w08-01",
        listOf(
            Show(
                fen = "5rk1/pp1bppbp/3p1np1/q7/2r1P1P1/2N1BP2/PPPQN3/2KR3R w - - 3 17",
                text = t("Karpov-Korchnoi, 1974: kings on opposite wings, so both sides storm. Speed decides: White trades the g7 bishop with Bh6, then g5 chases the f6 knight.", "Karpov-Kortchnoï, 1974 : rois sur des ailes opposées, chacun attaque. La vitesse décide : Fh6 échange le fou g7, puis g5 chasse le cavalier f6."),
                arrows = listOf("e3h6", "g4g5"),
                highlights = listOf("g7", "f6"),
            ),
            Show(
                fen = "2r2rk1/pp1bppbp/3p1np1/q7/3NP1PP/2N1BP2/PPPQ4/2KR3R b - - 0 1",
                text = t("Black attacks too. ...Rxc3! gives a rook for a knight to wreck the pawns in front of White's king. In these races, every tempo counts.", "Les Noirs attaquent aussi. ...Txc3 ! donne une tour pour un cavalier et brise les pions devant le roi blanc. Dans ces courses, chaque temps compte."),
                arrows = listOf("c8c3"),
                highlights = listOf("b2", "c1"),
            ),
            FindMove(
                fen = "4r1k1/pp1bpp1p/3p1npQ/q2N4/4P3/5P2/PPP1N3/2K4R w - - 1 23",
                prompt = t("White to play: bring one more attacker.", "Aux Blancs : amène un attaquant de plus."),
                line = listOf("e2f4"),
                explanation = t("Nef4! Next comes Nxf6+ exf6 Qxh7+, or e5. Black's queen on a5 is too far away to help.", "Cef4 ! Puis Cxf6+ exf6 Dxh7+, ou e5. La dame noire en a5 est trop loin pour aider."),
                hint = t("Which piece is not attacking yet?", "Quelle pièce n'attaque pas encore ?"),
            ),
            FindMove(
                fen = "4r1k1/pp2pp1p/2bp1npQ/q2N4/4PN2/5P2/PPP5/2K4R w - - 3 24",
                prompt = t("White to play: break through.", "Aux Blancs : perce les défenses."),
                line = listOf("e4e5"),
                explanation = t("e5! hits the f6 knight again. In the game Bxd5 exf6 exf6 Qxh7+ broke through: the last defender of h7 was gone.", "e5 ! attaque encore le cavalier f6. Dans la partie, Fxd5 exf6 exf6 Dxh7+ a percé : le dernier défenseur de h7 avait disparu."),
                hint = t("Use a pawn to hit f6.", "Utilise un pion pour attaquer f6."),
            ),
            FindMove(
                fen = "4r1k1/pp3p1p/3p1ppQ/q2b4/5N2/5P2/PPP5/2K4R w - - 0 26",
                prompt = t("White to play: finish the attack.", "Aux Blancs : termine l'attaque."),
                line = listOf("h6h7", "g8f8", "h7h8"),
                explanation = t("Qxh7+ Kf8 Qh8+ Ke7 Nxd5+ Qxd5 Re1+ wins the black queen. Korchnoi resigned after Qh8+.", "Dxh7+ Rf8 Dh8+ Re7 Cxd5+ Dxd5 Te1+ gagne la dame noire. Kortchnoï a abandonné après Dh8+."),
                hint = t("Start with a check on the h-file.", "Commence par un échec sur la colonne h."),
            ),
            FindMove(
                fen = "2r2k2/5rb1/8/pq1Pp2p/1p6/1B2BP2/PPPQ4/1K1R4 w - - 0 27",
                prompt = t("White to play: keep the attack going.", "Aux Blancs : continue l'attaque."),
                line = listOf("d5d6"),
                explanation = t("Fischer-Larsen, 1958: d6! clears the b3-f7 diagonal, so the bishop hits the f7 rook, and the pawn runs on to d7.", "Fischer-Larsen, 1958 : d6 ! libère la diagonale b3-f7, le fou attaque la tour f7, et le pion file vers d7."),
                hint = t("Which pawn blocks your bishop?", "Quel pion bloque ton fou ?"),
            ),
            FindMove(
                fen = "3r1k2/1q1P4/5b2/p3p2p/1p6/1B3P2/PPPQ4/1K1R4 w - - 1 31",
                prompt = t("White to play: mate in 3.", "Aux Blancs : mat en 3."),
                line = listOf("d2h6", "f8e7", "h6h7", "e7f8", "h7f7"),
                explanation = t("Same game, a few moves later: Qh6+ Ke7 Qh7+ Kf8 Qf7#. Black's king has no pawn shield left.", "Même partie, quelques coups plus tard : Dh6+ Re7 Dh7+ Rf8 Df7#. Le roi noir n'a plus de bouclier de pions."),
                hint = t("Check from h6.", "Fais échec depuis h6."),
            ),
        ),
    ),
    // The h7 sacrifice
    Lesson(
        "w08-02",
        listOf(
            Show(
                fen = "r1bq1rk1/pppn1ppp/2n1p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQ1RK1 w - - 0 1",
                text = t("The Greek gift: Bxh7+ Kxh7 Ng5+ and Qh5. It works when a knight reaches g5, the queen reaches h5, and no black piece can cover h7.", "Le cadeau grec : Fxh7+ Rxh7 Cg5+ et Dh5. Il marche si un cavalier atteint g5, la dame h5, et si aucune pièce noire ne peut couvrir h7."),
                arrows = listOf("d3h7", "f3g5", "d1h5"),
                highlights = listOf("f6"),
            ),
            FindMove(
                fen = "r1bq1rk1/pppn1ppp/2n1p3/3pP3/1b1P4/2NB1N2/PPP2PPP/R1BQ1RK1 w - - 0 1",
                prompt = t("White to play: the h7 sacrifice.", "Aux Blancs : le sacrifice sur h7."),
                line = listOf("d3h7", "g8h7", "f3g5"),
                explanation = t("Bxh7+ Kxh7 Ng5+: the e5 pawn takes f6 away from the knights, so Qh5 comes next and h7 cannot be held.", "Fxh7+ Rxh7 Cg5+ : le pion e5 interdit f6 aux cavaliers, donc Dh5 suit et h7 ne tient pas."),
                hint = t("Start with the bishop.", "Commence avec le fou."),
            ),
            FindMove(
                fen = "r1bq1rk1/pppn1pp1/2n1p3/3pP1N1/1b1P4/2N5/PPP2PPP/R1BQ1RK1 w - - 2 3",
                prompt = t("White to play: the king went back to g8.", "Aux Blancs : le roi est revenu en g8."),
                line = listOf("d1h5"),
                explanation = t("Qh5 threatens Qh7#. Black must give the queen: Qxg5 Bxg5.", "Dh5 menace Dh7#. Les Noirs doivent donner la dame : Dxg5 Fxg5."),
                hint = t("Bring the queen to the h-file.", "Amène la dame sur la colonne h."),
                alsoAccepted = listOf("d1d3"),
            ),
            FindMove(
                fen = "r1bq1r1k/pppn1pp1/2n1p3/3pP1N1/1b1P4/2N5/PPP2PPP/R1BQ1RK1 w - - 2 3",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("d1h5", "h8g8", "h5h7"),
                explanation = t("Here the king hid on h8. Qh5+ Kg8 Qh7# is the end.", "Ici le roi s'est caché en h8. Dh5+ Rg8 Dh7# et c'est fini."),
                hint = t("Check on the h-file.", "Fais échec sur la colonne h."),
            ),
            Show(
                fen = "r1bq1rk1/pppnbppp/2n1p3/3pP3/3P4/2NB1N2/PPP2PPP/R1BQ1RK1 w - - 0 1",
                text = t("Same idea, one difference: the bishop on e7 guards g5. After Bxh7+ Kxh7 Ng5+, Black simply takes it. Check the defenders before you sacrifice.", "Même idée, une différence : le fou e7 garde g5. Après Fxh7+ Rxh7 Cg5+, les Noirs le prennent. Vérifie les défenseurs avant de sacrifier."),
                arrows = listOf("e7g5"),
                highlights = listOf("g5", "e7"),
            ),
            FindMove(
                fen = "r1bq1rk1/ppp2ppp/2nb1n2/1B1p4/3Pp3/2N1P3/PPPN1PPP/R1BQ1RK1 b - - 0 1",
                prompt = t("Black to play: sacrifice on h2.", "Aux Noirs : sacrifie en h2."),
                line = listOf("d6h2", "g1h2", "f6g4"),
                explanation = t("The same sacrifice works for Black: Bxh2+ Kxh2 Ng4+, and the queen comes to h4.", "Le même sacrifice marche pour les Noirs : Fxh2+ Rxh2 Cg4+, et la dame arrive en h4."),
                hint = t("Mirror the Greek gift.", "Fais le cadeau grec en miroir."),
            ),
            FindMove(
                fen = "r1bq1rk1/ppp2ppp/2n5/1B1p4/3Pp1n1/2N1P3/PPPN1PP1/R1BQ1R1K b - - 2 3",
                prompt = t("Black to play: mate in 2.", "Aux Noirs : mat en 2."),
                line = listOf("d8h4", "h1g1", "h4h2"),
                explanation = t("The king went to h1. Qh4+ Kg1 Qh2# finishes.", "Le roi est allé en h1. Dh4+ Rg1 Dh2# termine."),
                hint = t("Check with the queen.", "Fais échec avec la dame."),
            ),
            FindMove(
                fen = "r4rk1/1b2bppp/ppq1p3/2ppB2n/5P2/1P1BP3/P1PPQ1PP/R4RK1 w - - 0 15",
                prompt = t("White to play: a double bishop sacrifice.", "Aux Blancs : un double sacrifice de fous."),
                line = listOf("d3h7", "g8h7", "e2h5", "h7g8", "e5g7"),
                explanation = t("Lasker-Bauer, 1889: Bxh7+ Kxh7 Qxh5+ Kg8 Bxg7! Both bishops go, and the black king is stripped bare.", "Lasker-Bauer, 1889 : Fxh7+ Rxh7 Dxh5+ Rg8 Fxg7 ! Les deux fous partent et le roi noir est mis à nu."),
                hint = t("Start on h7, then think of g7.", "Commence en h7, puis pense à g7."),
            ),
        ),
    ),
    // Opening lines
    Lesson(
        "w08-03",
        listOf(
            Show(
                fen = "r2qrb1k/1p1b1pp1/p2ppn1p/5P2/3NP3/1BN5/PPP3QP/1K3RR1 w - - 3 20",
                text = t("Spassky-Petrosian, 1969. To attack a king you need open lines. Pawn levers like fxe6 and e5 open files and diagonals for the pieces.", "Spassky-Petrossian, 1969. Pour attaquer un roi, il faut des lignes ouvertes. Les leviers comme fxe6 et e5 ouvrent colonnes et diagonales."),
                arrows = listOf("f5e6", "e4e5"),
            ),
            FindMove(
                fen = "r2qrb1k/1p1b2p1/p3p1Qp/7n/3pN3/1B6/PPP4P/1K3RR1 w - - 0 24",
                prompt = t("White to play: open the h-file.", "Aux Blancs : ouvre la colonne h."),
                line = listOf("e4g5"),
                explanation = t("Ng5!! If hxg5, Qxh5+ and Rf3-h3 mates on the open h-file. Petrosian resigned three moves later.", "Cg5 !! Si hxg5, Dxh5+ puis Tf3-h3 matent sur la colonne h ouverte. Petrossian a abandonné trois coups plus tard."),
                hint = t("A knight sacrifice on g5.", "Un sacrifice de cavalier en g5."),
            ),
            FindMove(
                fen = "r4rk1/pbq1bpp1/1p2pn1p/2p5/3P4/2PBBN2/PP1Q1PPP/4RRK1 w - - 0 1",
                prompt = t("White to play: tear open the king.", "Aux Blancs : ouvre le roi."),
                line = listOf("e3h6"),
                explanation = t("Bxh6! gxh6 Qxh6: the king has lost its pawn cover, and Re5 and Rg5+ bring a rook into the attack.", "Fxh6 ! gxh6 Dxh6 : le roi a perdu son abri de pions, et Te5 puis Tg5+ font entrer une tour dans l'attaque."),
                hint = t("The h6 pawn is a target.", "Le pion h6 est une cible."),
            ),
            Show(
                fen = "2kr3r/ppp1qpp1/2p5/2b2b2/2P1pPP1/1P2P1p1/PBQPB3/RN2K1R1 b Q - 1 14",
                text = t("Larsen-Spassky, 1970: ...Rh1! Rxh1 g2. The rook gives itself up so the g-pawn can advance and the queen can enter on h4.", "Larsen-Spassky, 1970 : ...Th1 ! Txh1 g2. La tour se sacrifie pour que le pion g avance et que la dame entre en h4."),
                arrows = listOf("h8h1", "g3g2", "e7h4"),
            ),
            FindMove(
                fen = "r3qr1k/pp3pbp/2pn4/7Q/3pP3/2NB3P/PPP3P1/R4RK1 w - - 0 19",
                prompt = t("White to play: bring the rook into the attack.", "Aux Blancs : fais entrer la tour dans l'attaque."),
                line = listOf("f1f6", "h8g8", "e4e5"),
                explanation = t("Fischer-Benko, 1963: Rf6! Kg8 e5 threatens Qxh7#. The rook uses the open f-file to reach the king.", "Fischer-Benko, 1963 : Tf6 ! Rg8 e5 menace Dxh7#. La tour utilise la colonne f ouverte pour rejoindre le roi."),
                hint = t("The f-file is open.", "La colonne f est ouverte."),
            ),
            FindMove(
                fen = "2r3k1/2r1ppb1/3p2p1/pq4Pn/1p1BP3/1B3P2/PPPQ4/1K1R3R w - - 1 22",
                prompt = t("White to play: open a file, even at a cost.", "Aux Blancs : ouvre une colonne, même si ça coûte."),
                line = listOf("h1h5"),
                explanation = t("Fischer-Larsen, 1958: Rxh5! gives the exchange. After gxh5, the g-pawn can advance to g6 and break open the king.", "Fischer-Larsen, 1958 : Txh5 ! donne la qualité. Après gxh5, le pion g peut avancer en g6 et ouvrir le roi."),
                hint = t("The h5 knight blocks the h-file.", "Le cavalier h5 bloque la colonne h."),
            ),
            FindMove(
                fen = "2r3k1/2r1ppb1/3p4/pq4Pp/1p1BP3/1B3P2/PPPQ4/1K1R4 w - - 0 23",
                prompt = t("White to play: open the king.", "Aux Blancs : ouvre le roi."),
                line = listOf("g5g6"),
                explanation = t("The point: g6! hits f7. gxf7+ and Qg5 follow, and the b3 bishop joins on the a2-g8 diagonal.", "Voilà l'idée : g6 ! frappe f7. gxf7+ et Dg5 suivent, et le fou b3 se joint sur la diagonale a2-g8."),
                hint = t("Push a pawn into the king.", "Pousse un pion vers le roi."),
            ),
        ),
    ),
    // Defend well
    Lesson(
        "w08-05",
        listOf(
            Show(
                fen = "r1bq1rk1/pppnbppp/2n1p3/3pP3/3P4/2NB1N2/PPP2PPP/R1BQ1RK1 w - - 0 1",
                text = t("Defending starts with one question: what does he want? Here Bxh7+ is the threat, but the bishop on e7 covers g5. Check before you panic.", "Défendre commence par une question : que veut-il ? Ici, Fxh7+ est la menace, mais le fou e7 couvre g5. Vérifie avant de paniquer."),
                arrows = listOf("d3h7", "f3g5"),
                highlights = listOf("e7", "g5"),
            ),
            FindMove(
                fen = "r1bq1rk1/pppnbppB/2n1p3/3pP3/3P4/2N2N2/PPP2PPP/R1BQ1RK1 b - - 0 1",
                prompt = t("Black to play: the bishop took on h7.", "Aux Noirs : le fou a pris en h7."),
                line = listOf("g8h7"),
                explanation = t("Kxh7! Take the material: Ng5+ is met by Bxg5. Kh8? just leaves Black a pawn down.", "Rxh7 ! Prends le matériel : Cg5+ se heurte à Fxg5. Rh8 ? laisse juste les Noirs avec un pion de moins."),
                hint = t("Is the sacrifice sound?", "Le sacrifice est-il correct ?"),
            ),
            FindMove(
                fen = "r1bq1r2/pppnbppk/2n1p3/3pP1N1/3P4/2N5/PPP2PPP/R1BQ1RK1 b - - 1 2",
                prompt = t("Black to play: defend.", "Aux Noirs : défends-toi."),
                line = listOf("e7g5"),
                explanation = t("Bxg5! removes the attacker. Black keeps an extra piece and the attack is gone.", "Fxg5 ! élimine l'attaquant. Les Noirs gardent une pièce de plus et l'attaque disparaît."),
                hint = t("Take the attacker.", "Prends l'attaquant."),
            ),
            FindMove(
                fen = "r1bq1rk1/pppn1pp1/2n1p3/3pP1NQ/1b1P4/2N5/PPP2PPP/R1B2RK1 b - - 3 3",
                prompt = t("Black to play: save the game.", "Aux Noirs : sauve la partie."),
                line = listOf("d8g5"),
                explanation = t("Qxg5! The queen goes, but Qh7# is stopped. Giving material back is often the best defence.", "Dxg5 ! La dame part, mais Dh7# est évité. Rendre du matériel est souvent la meilleure défense."),
                hint = t("Mate is threatened on h7.", "Le mat menace en h7."),
            ),
            FindMove(
                fen = "qrr3k1/pp3p1p/8/8/8/8/3Q1PPP/6K1 w - - 0 1",
                prompt = t("White to play: save the game.", "Aux Blancs : sauve la partie."),
                line = listOf("d2g5"),
                explanation = t("Qg5+! Far behind in material, White checks forever: the black king can never escape.", "Dg5+ ! Avec beaucoup de matériel en moins, les Blancs font échec perpétuel : le roi noir ne s'échappe pas."),
                hint = t("Look for endless checks.", "Cherche des échecs sans fin."),
            ),
            FindMove(
                fen = "7k/1q5p/4Q2P/8/8/8/6PP/R6K b - - 0 1",
                prompt = t("Black to play: save the game.", "Aux Noirs : sauve la partie."),
                line = listOf("b7g2"),
                explanation = t("Qxg2+! Kxg2 and Black has no legal move: stalemate. Otherwise Qe8# was coming.", "Dxg2+ ! Rxg2 et les Noirs n'ont plus de coup légal : pat. Sinon, De8# arrivait."),
                hint = t("Your king cannot move.", "Ton roi ne peut pas bouger."),
            ),
            FindMove(
                fen = "8/3k4/8/3KP3/8/8/8/8 b - - 0 1",
                prompt = t("Black to play: find the only drawing move.", "Aux Noirs : trouve le seul coup qui annule."),
                line = listOf("d7e7"),
                explanation = t("Ke7! Stay in front of the pawn. After e6 Ke8, you keep the opposition and draw.", "Re7 ! Reste devant le pion. Après e6 Re8, tu gardes l'opposition et annules."),
                hint = t("Get in front of the pawn.", "Place-toi devant le pion."),
            ),
            PlayOut(
                fen = "8/4k3/8/5K2/4P3/8/8/8 b - - 0 1",
                prompt = t("Black to play: hold the draw.", "Aux Noirs : tiens la nulle."),
                goal = PlayGoal.DRAW,
                engineElo = 1500,
                maxMoves = 20,
            ),
        ),
    ),
    // Classic checkmates
    Lesson(
        "w08-07",
        listOf(
            Show(
                fen = "3rkr2/pp4pp/8/8/6Q1/8/PPP2PPP/6K1 w - - 0 1",
                text = t("Epaulette mate: Qe6#. The king is walled in by its own rooks. Classic mates repeat themselves: learn the pictures.", "Mat de l'épaulette : De6#. Le roi est emmuré par ses propres tours. Les mats classiques reviennent : retiens les images."),
                arrows = listOf("g4e6"),
                highlights = listOf("d8", "f8"),
            ),
            FindMove(
                fen = "4r1k1/pb1q1ppp/1p6/8/8/8/PP2QPPP/2B1R1K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("e2e8", "d7e8", "e1e8"),
                explanation = t("Back-rank mate: Qxe8+ Qxe8 Rxe8#. The pawns on f7, g7 and h7 leave the king no air.", "Mat du couloir : Dxe8+ Dxe8 Txe8#. Les pions f7, g7 et h7 ne laissent aucune case au roi."),
                hint = t("The black king has no air.", "Le roi noir n'a pas de case de fuite."),
            ),
            FindMove(
                fen = "r6k/pp1R3p/6p1/8/6N1/8/PP3PPP/6K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("g4f6", "h7h6", "d7h7"),
                explanation = t("Arabian mate: the knight on f6 covers g8 and guards the rook on h7.", "Mat arabe : le cavalier en f6 contrôle g8 et protège la tour en h7."),
                hint = t("Bring the knight to f6.", "Amène le cavalier en f6."),
            ),
            FindMove(
                fen = "rn1qkbnr/ppp2p1p/3p2p1/4N3/2B1P3/2N5/PPPP1PPP/R1BbK2R w KQkq - 0 6",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("c4f7", "e8e7", "c3d5"),
                explanation = t("Légal's mate: White gave up the queen for this. Bxf7+ Ke7 Nd5#: three minor pieces mate.", "Mat de Légal : les Blancs ont donné la dame pour ça. Fxf7+ Re7 Cd5# : trois pièces mineures matent."),
                hint = t("Check on f7 first.", "Fais d'abord échec en f7."),
            ),
            FindMove(
                fen = "2kr1bnr/pp1nqppp/2p1p3/8/3P1B2/5Q2/PPP1BPPP/R5K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("f3c6", "b7c6", "e2a6"),
                explanation = t("Boden's mate: Qxc6+ bxc6 Ba6#. Two bishops on crossing diagonals mate the castled king.", "Mat de Boden : Dxc6+ bxc6 Fa6#. Deux fous sur des diagonales croisées matent le roi roqué."),
                hint = t("Sacrifice the queen on c6.", "Sacrifie la dame en c6."),
            ),
            FindMove(
                fen = "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 0 16",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("b3b8", "d7b8", "d1d8"),
                explanation = t("Morphy's Opera game, 1858: Qb8+! Nxb8 Rd8#. The bishop on g5 covers e7.", "La partie de l'Opéra, Morphy, 1858 : Db8+ ! Cxb8 Td8#. Le fou g5 couvre e7."),
                hint = t("A queen sacrifice opens d8.", "Un sacrifice de dame ouvre d8."),
            ),
            FindMove(
                fen = "rq3rk1/pb3ppp/8/3N3Q/8/3R4/PP3PPP/6K1 w - - 0 1",
                prompt = t("White to play: mate in 3.", "Aux Blancs : mat en 3."),
                line = listOf("d5e7", "g8h8", "h5h7", "h8h7", "d3h3"),
                explanation = t("Anastasia's mate: Ne7+ Kh8 Qxh7+! Kxh7 Rh3#. The knight on e7 takes g8 and g6.", "Mat d'Anastasia : Ce7+ Rh8 Dxh7+ ! Rxh7 Th3#. Le cavalier e7 prend g8 et g6."),
                hint = t("Knight check first.", "D'abord un échec de cavalier."),
            ),
            FindMove(
                fen = "5rk1/pp3pp1/6P1/8/2b5/7R/PP3PP1/3Q2K1 w - - 0 1",
                prompt = t("White to play: mate in 3.", "Aux Blancs : mat en 3."),
                line = listOf("h3h8", "g8h8", "d1h5", "h8g8", "h5h7"),
                explanation = t("Damiano's mate: Rh8+ Kxh8 Qh5+ Kg8 Qh7#. The pawn on g6 supports the queen.", "Mat de Damiano : Th8+ Rxh8 Dh5+ Rg8 Dh7#. Le pion g6 soutient la dame."),
                hint = t("Open the h-file with a check.", "Ouvre la colonne h avec un échec."),
            ),
            FindMove(
                fen = "r6k/pp4pp/1q6/6N1/2Q5/B7/PP4PP/7K w - - 0 1",
                prompt = t("White to play: mate in 4.", "Aux Blancs : mat en 4."),
                line = listOf("g5f7", "h8g8", "f7h6", "g8h8", "c4g8", "a8g8", "h6f7"),
                explanation = t("Smothered mate: Nf7+ Kg8 Nh6+ Kh8 Qg8+! Rxg8 Nf7#. The king is buried by its own pieces.", "Mat à l'étouffée : Cf7+ Rg8 Ch6+ Rh8 Dg8+ ! Txg8 Cf7#. Le roi est enterré par ses propres pièces."),
                hint = t("Knight checks, then a queen sacrifice.", "Échecs de cavalier, puis sacrifice de dame."),
            ),
            FindMove(
                fen = "2k1rb1r/ppp3pp/2n2q2/3B1b2/5P2/2P1BQ2/PP1N1P1P/2KR3R b - - 0 14",
                prompt = t("Black to play: mate in 2.", "Aux Noirs : mat en 2."),
                line = listOf("f6c3", "b2c3", "f8a3"),
                explanation = t("Boden's mate for Black: Qxc3+! bxc3 Ba3#. The bishops on a3 and f5 cover b2, c2 and d1.", "Mat de Boden pour les Noirs : Dxc3+ ! bxc3 Fa3#. Les fous a3 et f5 couvrent b2, c2 et d1."),
                hint = t("Sacrifice on c3.", "Sacrifie en c3."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
