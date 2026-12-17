package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 7: calculation. */
internal val world7Lessons: List<Lesson> = listOf(
    // Candidate moves
    Lesson(
        "w07-01",
        listOf(
            Show(
                fen = "r5k1/p1qnb1pp/1p3p2/8/8/2P1B3/PP3PPP/3Q1RK1 w - - 0 1",
                text = t("Before you calculate, list your candidates: every check, capture and threat. Here: Qd5+, Qb3+, Bf4. Then compare them.", "Avant de calculer, liste tes candidats : chaque échec, prise et menace. Ici : Dd5+, Db3+, Ff4. Ensuite, compare-les."),
                arrows = listOf("d1d5", "d1b3", "e3f4"),
            ),
            FindMove(
                fen = "r5k1/p1qnb1pp/1p3p2/8/8/2P1B3/PP3PPP/3Q1RK1 w - - 0 1",
                prompt = t("White to play: which candidate wins?", "Aux Blancs : quel candidat gagne ?"),
                line = listOf("d1d5", "g8f8", "d5a8"),
                explanation = t("Qd5+ hits the king and the rook on a8 at once. Qb3+ is only a check, Bf4 only chases the queen.", "Dd5+ attaque le roi et la tour a8 en même temps. Db3+ n'est qu'un échec, Ff4 ne fait que chasser la dame."),
                hint = t("Which check also attacks something?", "Quel échec attaque aussi autre chose ?"),
            ),
            FindMove(
                fen = "2b2rk1/q4ppp/1pn1p3/p5N1/8/2P5/PP2QPPP/2B1R1K1 w - - 0 1",
                prompt = t("White to play: win material.", "Aux Blancs : gagne du matériel."),
                line = listOf("e2e4"),
                explanation = t("Qe4 threatens Qxh7# and Qxc6 at once. A quiet move can beat every check.", "De4 menace Dxh7# et Dxc6 à la fois. Un coup tranquille peut valoir mieux que tous les échecs."),
                hint = t("Look for a move with two threats.", "Cherche un coup avec deux menaces."),
            ),
            Show(
                fen = "4r1k1/ppQ2ppp/4q3/8/8/8/PP3PPP/3R2K1 w - - 0 1",
                text = t("Your opponent has candidates too. Qxb7? grabs a pawn, but Qe1+ Rxe1 Rxe1# follows. Check his checks first.", "Ton adversaire a aussi ses candidats. Dxb7 ? gagne un pion, mais De1+ Txe1 Txe1# suit. Regarde d'abord ses échecs."),
                arrows = listOf("c7b7", "e6e1"),
            ),
            FindMove(
                fen = "r1bq1rk1/pp3ppp/2p1pn2/3p2B1/8/3B3Q/PPP2PPP/5RK1 w - - 0 1",
                prompt = t("White to play: win material.", "Aux Blancs : gagne du matériel."),
                line = listOf("g5f6"),
                explanation = t("Bxf6 hits the queen and removes the guard of h7: Qxf6 or gxf6 allows Qxh7#. Qxh7+? Nxh7 just loses the queen.", "Fxf6 attaque la dame et élimine le gardien de h7 : Dxf6 ou gxf6 permet Dxh7#. Dxh7+ ? Cxh7 perd la dame."),
                hint = t("Who defends h7?", "Qui défend h7 ?"),
            ),
            FindMove(
                fen = "2rr2k1/1b3ppp/pb2p3/1p2P3/1P2BPnq/P1N3P1/1B2Q2P/R4R1K b - - 0 22",
                prompt = t("Black to play: the queen is attacked. Find the best candidate.", "Aux Noirs : la dame est attaquée. Trouve le meilleur candidat."),
                line = listOf("c8c3"),
                explanation = t("Rotlewi-Rubinstein, 1907: Rxc3! ignores the attack on the queen. gxh4 runs into Rd2!! and the bishops mate.", "Rotlewi-Rubinstein, 1907 : Txc3 ! ignore l'attaque sur la dame. gxh4 se heurte à Td2 !! et les fous font mat."),
                hint = t("Don't just save the queen.", "Ne te contente pas de sauver la dame."),
            ),
            FindMove(
                fen = "r2q1rk1/pp2ppbp/1np2np1/2Q3B1/3PP1b1/2N2N2/PP3PPP/3RKB1R b K - 6 11",
                prompt = t("Black to play: find the strongest candidate.", "Aux Noirs : trouve le candidat le plus fort."),
                line = listOf("b6a4", "c5a3", "a4c3"),
                explanation = t("Byrne-Fischer, 1956: Na4!! looks absurd, yet after Qa3 Nxc3 the e4 pawn falls and White's king stays in the centre.", "Byrne-Fischer, 1956 : Ca4 !! semble absurde, mais après Da3 Cxc3 le pion e4 tombe et le roi blanc reste au centre."),
                hint = t("Consider every knight move, even the odd ones.", "Envisage chaque coup de cavalier, même étrange."),
            ),
        ),
    ),
    // Checks, captures, threats
    Lesson(
        "w07-02",
        listOf(
            Show(
                fen = "2r3k1/pb3ppp/1qp5/1p6/8/1P6/PBP2PPP/3Q1RK1 w - - 0 1",
                text = t("Forcing moves first: checks, then captures, then threats. They leave the opponent the fewest answers. Here g7 and c8 are both weak.", "Les coups forçants d'abord : échecs, puis prises, puis menaces. Ils laissent le moins de réponses. Ici, g7 et c8 sont faibles."),
                highlights = listOf("g7", "c8"),
            ),
            FindMove(
                fen = "2r3k1/pb3ppp/1qp5/1p6/8/1P6/PBP2PPP/3Q1RK1 w - - 0 1",
                prompt = t("White to play: threaten two things at once.", "Aux Blancs : menace deux choses à la fois."),
                line = listOf("d1g4"),
                explanation = t("Qg4 threatens Qxg7# and Qxc8+. Black can stop only one.", "Dg4 menace Dxg7# et Dxc8+. Les Noirs ne peuvent parer qu'une menace."),
                hint = t("Line up the queen with the bishop on b2.", "Aligne la dame avec le fou b2."),
            ),
            FindMove(
                fen = "r1q2rk1/pbp2ppp/1p6/3N4/8/8/PPPQ1PPP/5RK1 w - - 0 1",
                prompt = t("White to play: start with a check.", "Aux Blancs : commence par un échec."),
                line = listOf("d5e7", "g8h8", "e7c8"),
                explanation = t("Ne7+ forks the king and the queen. Checks first: they leave no time to save the queen.", "Ce7+ fourchette le roi et la dame. Les échecs d'abord : ils ne laissent pas le temps de sauver la dame."),
                hint = t("A knight check can hit two pieces.", "Un échec de cavalier peut toucher deux pièces."),
            ),
            FindMove(
                fen = "r1b2rk1/pppn1ppp/4p3/8/3q4/2NB4/PPP2PPP/3Q1RK1 w - - 0 1",
                prompt = t("White to play: win the queen.", "Aux Blancs : gagne la dame."),
                line = listOf("d3h7", "g8h7", "d1d4"),
                explanation = t("Bxh7+ captures with check and opens the d-file: after Kxh7, Qxd4.", "Fxh7+ prend avec échec et ouvre la colonne d : après Rxh7, Dxd4."),
                hint = t("Your bishop hides your queen.", "Ton fou cache ta dame."),
            ),
            FindMove(
                fen = "8/3k3q/1p3p2/2p3p1/8/8/5PPP/R5K1 w - - 0 1",
                prompt = t("White to play: win the queen.", "Aux Blancs : gagne la dame."),
                line = listOf("a1a7", "d7c8", "a7h7"),
                explanation = t("Ra7+ is a skewer: the king must step off the seventh rank and the queen behind it falls.", "Ta7+ est une enfilade : le roi doit quitter la septième rangée et la dame derrière lui tombe."),
                hint = t("King and queen stand on the same rank.", "Le roi et la dame sont sur la même rangée."),
            ),
            FindMove(
                fen = "rnbqk2r/ppp2ppp/8/4N3/8/8/PPPQ1PPP/4R1K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("e5c6", "d8e7", "d2d8"),
                explanation = t("Nc6+ is a discovered check from the rook. After Qe7, Qd8# with the knight guarding d8.", "Cc6+ est un échec à la découverte de la tour. Après De7, Dd8#, le cavalier protège d8."),
                hint = t("Move the knight with check.", "Déplace le cavalier avec échec."),
            ),
            FindMove(
                fen = "rnbq1rk1/ppp2ppp/3bp3/8/3Q4/2N5/PPP2PPP/R1B2RK1 b - - 0 1",
                prompt = t("Black to play: win the queen.", "Aux Noirs : gagne la dame."),
                line = listOf("d6h2", "g1h2", "d8d4"),
                explanation = t("The same trick for Black: Bxh2+ captures with check and uncovers the queen on d8. After Kxh2, Qxd4.", "La même idée pour les Noirs : Fxh2+ prend avec échec et démasque la dame d8. Après Rxh2, Dxd4."),
                hint = t("Capture with check.", "Prends avec échec."),
            ),
        ),
    ),
    // Deflection
    Lesson(
        "w07-04",
        listOf(
            Show(
                fen = "3r2k1/pp3ppp/8/3q4/8/1Q6/PP3PPP/4R1K1 w - - 0 1",
                text = t("Deflection: the rook on d8 has two jobs, the queen and the back rank. Qxd5! Rxd5 Re8#.", "La déviation : la tour d8 a deux rôles, protéger la dame et la dernière rangée. Dxd5 ! Txd5 Te8#."),
                arrows = listOf("b3d5", "e1e8"),
                highlights = listOf("d8"),
            ),
            FindMove(
                fen = "4r1k1/pp2qppp/8/8/1Q6/8/PP3PPP/3R2K1 w - - 0 1",
                prompt = t("White to play: win material.", "Aux Blancs : gagne du matériel."),
                line = listOf("b4e7"),
                explanation = t("Qxe7! The rook cannot recapture: Rxe7 Rd8+ Re8 Rxe8#. It guards the queen and the back rank.", "Dxe7 ! La tour ne peut pas reprendre : Txe7 Td8+ Te8 Txe8#. Elle protège la dame et la dernière rangée."),
                hint = t("The rook on e8 has two jobs.", "La tour e8 a deux rôles."),
            ),
            FindMove(
                fen = "1nb2rk1/pp3ppp/2p5/q7/2B5/5Q2/PPP2PPP/1N2R1K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("f3f7", "f8f7", "e1e8"),
                explanation = t("Qxf7+! drags the rook off the back rank. Now it is pinned by the bishop and cannot come back: Re8#.", "Dxf7+ ! arrache la tour à la dernière rangée. Clouée par le fou, elle ne peut pas revenir : Te8#."),
                hint = t("The rook on f8 guards the back rank.", "La tour f8 garde la dernière rangée."),
            ),
            FindMove(
                fen = "5qk1/pb5p/1p3PpQ/n5P1/4r3/8/PP5P/2BR2K1 w - - 0 1",
                prompt = t("White to play: deflect the queen.", "Aux Blancs : dévie la dame."),
                line = listOf("d1d8"),
                explanation = t("Rd8! pins the queen to the back rank. Qxd8 allows Qg7#: the queen can't guard g7 and the rank at once.", "Td8 ! cloue la dame sur la dernière rangée. Dxd8 permet Dg7# : elle ne peut pas garder g7 et la rangée à la fois."),
                hint = t("Which square does the queen guard?", "Quelle case la dame protège-t-elle ?"),
            ),
            FindMove(
                fen = "3r2k1/p4ppp/1q6/8/8/2R1P3/P3QPPP/6K1 b - - 0 29",
                prompt = t("Black to play: win material.", "Aux Noirs : gagne du matériel."),
                line = listOf("b6b2"),
                explanation = t("Bernstein-Capablanca, 1914: Qb2!! hits the queen and the rook on c3. Qxb2 allows Rd1#: the queen must guard the back rank.", "Bernstein-Capablanca, 1914 : Db2 !! attaque la dame et la tour c3. Dxb2 permet Td1# : la dame doit garder la première rangée."),
                hint = t("Offer the queen to an overloaded piece.", "Offre ta dame à une pièce surchargée."),
            ),
            Show(
                fen = "r1r1k3/pp1qn2p/5pp1/3p2N1/6Q1/8/PP3PPP/2R1R1K1 w - - 2 22",
                text = t("Steinitz-von Bardeleben, 1895. The queen on d7 guards both e7 and c8. One defender, two jobs: that is a target.", "Steinitz-von Bardeleben, 1895. La dame d7 garde à la fois e7 et c8. Un défenseur, deux rôles : c'est une cible."),
                highlights = listOf("d7", "e7", "c8"),
            ),
            FindMove(
                fen = "r1r1k3/pp1qn2p/5pp1/3p2N1/6Q1/8/PP3PPP/2R1R1K1 w - - 2 22",
                prompt = t("White to play: exploit the overloaded queen.", "Aux Blancs : exploite la dame surchargée."),
                line = listOf("e1e7", "e8f8", "e7f7", "f8g8", "f7g7"),
                explanation = t("Rxe7+! If Qxe7, Rxc8+ wins: the queen was also guarding c8. In the game the rook kept checking on the seventh rank.", "Txe7+ ! Si Dxe7, Txc8+ gagne : la dame gardait aussi c8. Dans la partie, la tour a continué les échecs sur la septième."),
                hint = t("Take on e7 with check.", "Prends en e7 avec échec."),
            ),
            FindMove(
                fen = "r1b1k1nr/p2p1ppp/n2B4/1p1NPN1P/6P1/3P1Q2/P1P1K3/q5b1 w kq - 2 21",
                prompt = t("White to play: mate in 3.", "Aux Blancs : mat en 3."),
                line = listOf("f5g7", "e8d8", "f3f6", "g8f6", "d6e7"),
                explanation = t("The Immortal Game, 1851: Nxg7+ Kd8 Qf6+!! The knight on g8 must leave its post, and Be7# follows.", "L'Immortelle, 1851 : Cxg7+ Rd8 Df6+ !! Le cavalier g8 doit quitter son poste, et Fe7# suit."),
                hint = t("Who guards e7?", "Qui protège e7 ?"),
            ),
        ),
    ),
    // Attraction and interference
    Lesson(
        "w07-05",
        listOf(
            Show(
                fen = "rnb1kb1r/pp3ppp/2p5/4q3/4n3/3Q4/PPPB1PPP/2KR1BNR w kq - 0 9",
                text = t("Attraction: a sacrifice drags a piece onto a fatal square. Look at the king on e8 and the open d-file.", "L'attraction : un sacrifice attire une pièce sur une case fatale. Regarde le roi e8 et la colonne d ouverte."),
                highlights = listOf("e8", "d8"),
            ),
            FindMove(
                fen = "rnb1kb1r/pp3ppp/2p5/4q3/4n3/3Q4/PPPB1PPP/2KR1BNR w kq - 0 9",
                prompt = t("White to play: mate in 3.", "Aux Blancs : mat en 3."),
                line = listOf("d3d8", "e8d8", "d2g5", "d8c7", "g5d8"),
                explanation = t("Réti-Tartakower, 1910: Qd8+!! Kxd8 Bg5+ (double check) Kc7 Bd8#. The queen dragged the king to d8.", "Réti-Tartakower, 1910 : Dd8+ !! Rxd8 Fg5+ (échec double) Rc7 Fd8#. La dame a attiré le roi en d8."),
                hint = t("Sacrifice the queen with check.", "Sacrifie la dame avec échec."),
            ),
            FindMove(
                fen = "rnbqr1k1/pp3pp1/2pp4/6N1/Q2P4/2P4R/PP3PP1/R1B3K1 w - - 0 1",
                prompt = t("White to play: win the queen.", "Aux Blancs : gagne la dame."),
                line = listOf("h3h8", "g8h8", "g5f7", "h8g8", "f7d8"),
                explanation = t("Rh8+! Kxh8 drags the king onto the knight's fork: Nxf7+ and Nxd8.", "Th8+ ! Rxh8 attire le roi dans la fourchette : Cxf7+ et Cxd8."),
                hint = t("Bring the king to h8 first.", "Amène d'abord le roi en h8."),
            ),
            FindMove(
                fen = "3r3k/pp4pp/7N/q7/2Q5/8/PP4PP/6K1 w - - 0 1",
                prompt = t("White to play: mate in 2.", "Aux Blancs : mat en 2."),
                line = listOf("c4g8", "d8g8", "h6f7"),
                explanation = t("Qg8+! Rxg8 pulls the rook to g8, where it blocks its own king. Nf7# is a smothered mate.", "Dg8+ ! Txg8 attire la tour en g8, où elle bloque son propre roi. Cf7# est un mat étouffé."),
                hint = t("The king has no free square.", "Le roi n'a aucune case libre."),
            ),
            FindMove(
                fen = "1r2k1r1/pbppnp1p/1b3P2/8/Q7/B1PB1q2/P4PPP/3R2K1 w - - 0 21",
                prompt = t("White to play: mate in 4.", "Aux Blancs : mat en 4."),
                line = listOf("a4d7", "e8d7", "d3f5", "d7e8", "f5d7", "e8f8", "a3e7"),
                explanation = t("The Evergreen, 1852: Qxd7+!! Kxd7 Bf5+ (double check) Ke8 Bd7+ Kf8 Bxe7#.", "La Toujours-Jeune, 1852 : Dxd7+ !! Rxd7 Ff5+ (échec double) Re8 Fd7+ Rf8 Fxe7#."),
                hint = t("Attract the king to d7.", "Attire le roi en d7."),
            ),
            Show(
                fen = "7r/1P5p/4k1p1/8/8/6P1/6KP/2R5 w - - 0 1",
                text = t("Interference: put a piece between a defender and the square it guards. Rc8! cuts the h8 rook off b8: Rxc8 bxc8=Q.", "L'interception : place une pièce entre un défenseur et la case qu'il garde. Tc8 ! coupe la tour h8 de b8 : Txc8 bxc8=D."),
                arrows = listOf("c1c8"),
                highlights = listOf("h8", "b8"),
            ),
            FindMove(
                fen = "5r2/1k6/pp6/8/8/1P1K4/P5p1/R7 b - - 0 1",
                prompt = t("Black to play: promote the pawn.", "Aux Noirs : fais promouvoir le pion."),
                line = listOf("f8f1"),
                explanation = t("Rf1! blocks the rook's guard of g1. Rxf1 gxf1=Q, and if the rook stays, g1=Q.", "Tf1 ! bloque la tour qui garde g1. Txf1 gxf1=D, et si la tour reste, g1=D."),
                hint = t("Block the first rank.", "Bloque la première rangée."),
            ),
            FindMove(
                fen = "3r2k1/1b3ppp/pb2p3/1p2P3/1P2BPnP/P1r5/1B2Q2P/R4R1K b - - 0 23",
                prompt = t("Black to play: finish the attack.", "Aux Noirs : conclus l'attaque."),
                line = listOf("d8d2"),
                explanation = t("Rotlewi-Rubinstein, 1907: Rd2!! cuts the queen off from g2 and attacks it. Qxd2 Bxe4+ wins.", "Rotlewi-Rubinstein, 1907 : Td2 !! coupe la dame de g2 et l'attaque. Dxd2 Fxe4+ gagne."),
                hint = t("The queen on e2 guards g2.", "La dame e2 protège g2."),
            ),
        ),
    ),
    // See it without moving
    Lesson(
        "w07-07",
        listOf(
            Show(
                fen = "7K/8/k1P5/7p/8/8/8/8 w - - 0 1",
                text = t("Réti, 1921. The h-pawn looks unstoppable and the c6 pawn seems lost. Count the king's moves in your head before you touch anything.", "Réti, 1921. Le pion h semble imparable et le pion c6 perdu. Compte les coups du roi dans ta tête avant de toucher quoi que ce soit."),
                highlights = listOf("h5", "c6"),
            ),
            FindMove(
                fen = "7K/8/k1P5/7p/8/8/8/8 w - - 0 1",
                prompt = t("White to play: save the game.", "Aux Blancs : sauve la partie."),
                line = listOf("h8g7"),
                explanation = t("Kg7! The diagonal serves two goals: catch the h-pawn and support c6. Black can stop one plan, not both, so it's a draw.", "Rg7 ! La diagonale sert deux buts : rattraper le pion h et soutenir c6. Les Noirs peuvent arrêter un plan, pas les deux : c'est nul."),
                hint = t("The king can do two jobs at once.", "Le roi peut faire deux choses à la fois."),
            ),
            FindMove(
                fen = "8/2P5/8/8/3r4/8/2K5/k7 w - - 0 1",
                prompt = t("White to play: win.", "Aux Blancs : gagne."),
                line = listOf("c7c8r"),
                explanation = t("Saavedra, 1895: c8=Q? Rc4+ Qxc4 is stalemate. c8=R! threatens Ra8+. After Ra4, Kb3 hits the rook and threatens Rc1#.", "Saavedra, 1895 : c8=D ? Tc4+ Dxc4 est pat. c8=T ! menace Ta8+. Après Ta4, Rb3 attaque la tour et menace Tc1#."),
                hint = t("Look at Rc4+ before you promote.", "Regarde Tc4+ avant de promouvoir."),
            ),
            FindMove(
                fen = "r3rnk1/pb3pp1/3pp2p/1q4BQ/1P1P4/4N1R1/P4PPP/4R1K1 w - - 4 25",
                prompt = t("White to play: find the winning blow.", "Aux Blancs : trouve le coup gagnant."),
                line = listOf("g5f6", "b5h5", "g3g7"),
                explanation = t("Torre-Lasker, 1925: Bf6!! gives the queen. After Qxh5, Rxg7+ starts a windmill of discovered checks.", "Torre-Lasker, 1925 : Ff6 !! donne la dame. Après Dxh5, Txg7+ lance un moulin d'échecs à la découverte."),
                hint = t("Attack g7 even if the queen hangs.", "Attaque g7 même si la dame est en prise."),
            ),
            FindMove(
                fen = "r1br4/1p2npkp/3Bpbp1/pqp5/2N1R3/1P1P1QP1/1PP2PBP/R5K1 w - - 6 19",
                prompt = t("White to play: find the decisive sacrifice.", "Aux Blancs : trouve le sacrifice décisif."),
                line = listOf("f3f6"),
                explanation = t("Petrosian-Pachman, 1961: Qxf6+!! removes the last defender. In the game Kxf6 Be5+ Kg5 Bg7 left the king in a mating net.", "Petrosian-Pachman, 1961 : Dxf6+ !! élimine le dernier défenseur. Dans la partie, Rxf6 Fe5+ Rg5 Fg7 et le roi est pris au piège."),
                hint = t("The f6 bishop guards the king.", "Le fou f6 protège le roi."),
            ),
            FindMove(
                fen = "rn3rk1/pbppq1pp/1p2pb2/4N2Q/3PN3/3B4/PPP2PPP/R3K2R w KQ - 6 11",
                prompt = t("White to play: mate the king.", "Aux Blancs : fais mat."),
                line = listOf("h5h7", "g8h7", "e4f6", "h7h6", "e5g4"),
                explanation = t("Ed. Lasker-Thomas, 1912: Qxh7+!! Kxh7 Nxf6+ Kh6 Neg4+. The king is chased all the way to g1 and mated.", "Ed. Lasker-Thomas, 1912 : Dxh7+ !! Rxh7 Cxf6+ Rh6 Ceg4+. Le roi est chassé jusqu'en g1 et maté."),
                hint = t("Sacrifice the queen on h7.", "Sacrifie la dame en h7."),
            ),
            FindMove(
                fen = "r3r1k1/pp3pbp/1qp3p1/2B5/2BP2b1/Q1n2N2/P4PPP/3R1K1R b - - 3 17",
                prompt = t("Black to play: find the best move.", "Aux Noirs : trouve le meilleur coup."),
                line = listOf("g4e6"),
                explanation = t("Byrne-Fischer, 1956: Be6!! gives the queen. Bxb6 Bxc4+ and a windmill of knight checks wins far more.", "Byrne-Fischer, 1956 : Fe6 !! donne la dame. Fxb6 Fxc4+ et un moulin d'échecs de cavalier gagne bien plus."),
                hint = t("Your queen is attacked. Let it go.", "Ta dame est attaquée. Laisse-la."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
