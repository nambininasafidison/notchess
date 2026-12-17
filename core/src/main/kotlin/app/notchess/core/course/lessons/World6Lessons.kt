package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 6: strategy. */
internal val world6Lessons: List<Lesson> = listOf(
    // Good and bad pieces
    Lesson(
        "w06-01",
        listOf(
            Show(
                "rnbqkbnr/ppp2ppp/4p3/3pP3/3P4/8/PPP2PPP/RNBQKBNR b KQkq - 0 3",
                t(
                    "A bad bishop is blocked by its own pawns. Black's c8-bishop sits behind pawns on d5 and e6, both on light squares: it has almost no moves.",
                    "Un mauvais fou est bloqué par ses propres pions. Le fou c8 noir est derrière les pions d5 et e6, sur cases blanches : il n'a presque aucun coup.",
                ),
                highlights = listOf("c8", "d5", "e6"),
            ),
            FindMove(
                "4r1k1/pp4pp/2p2p2/7n/8/2N1P3/PP3PPP/2R3K1 w - - 0 1",
                t("White to play: the knight on h5 is a bad piece. Trap it.", "Aux Blancs : le cavalier h5 est une mauvaise pièce. Piège-le."),
                listOf("g2g4"),
                t(
                    "g4! A knight on the rim has few squares: f4 and g3 are covered by your pawns, f6 and g7 are blocked by its own. It is lost.",
                    "g4 ! Un cavalier au bord a peu de cases : f4 et g3 sont tenues par tes pions, f6 et g7 bloquées par les siens. Il est perdu.",
                ),
                hint = t("Attack the knight with a pawn.", "Attaque le cavalier avec un pion."),
            ),
            FindMove(
                "6k1/ppp2ppp/3p1n2/8/N7/2P4P/PP3PP1/6K1 b - - 0 1",
                t("Black to play: White's knight on a4 is stuck on the rim. Trap it.", "Aux Noirs : le cavalier blanc a4 est coincé au bord. Piège-le."),
                listOf("b7b5"),
                t(
                    "b5! The knight has no way out: b2 and c3 hold White's own pawns, b6 and c5 are covered by your pawns. It is lost.",
                    "b5 ! Le cavalier n'a plus de sortie : b2 et c3 sont occupées par ses pions, b6 et c5 tenues par les tiens. Il est perdu.",
                ),
                hint = t("Attack the knight with a pawn.", "Attaque le cavalier avec un pion."),
            ),
            FindMove(
                "5rk1/Bppn1ppp/8/8/8/8/PPP2PPP/4R1K1 b - - 0 1",
                t("Black to play: White's bishop grabbed a7. Shut it in.", "Aux Noirs : le fou blanc a pris a7. Enferme-le."),
                listOf("b7b6"),
                t(
                    "b6! The bishop on a7 has no way out, because your knight covers b8. Ra8 wins it next; White only gets pawns for it.",
                    "b6 ! Le fou a7 n'a plus de sortie, car ton cavalier tient b8. Ta8 le gagne ensuite ; les Blancs n'ont que des pions en échange.",
                ),
                hint = t("Block the bishop's diagonal.", "Bloque la diagonale du fou."),
            ),
            Show(
                "2b5/1p3k2/4p1p1/3pP2p/3P1N1P/1PK3P1/8/8 w - - 0 1",
                t(
                    "Good knight against bad bishop: Black's pawns stand on light squares, so the c8-bishop can never guard the dark squares. White's king can walk in on them.",
                    "Bon cavalier contre mauvais fou : les pions noirs sont sur cases blanches, donc le fou c8 ne tient jamais les cases noires. Le roi blanc peut y entrer.",
                ),
                highlights = listOf("b4", "c5", "d6"),
            ),
            FindMove(
                "2b5/1p3k2/4p1p1/3pP2p/3P1N1P/1PK3P1/8/8 w - - 0 1",
                t("White to play: bring your king in on the dark squares.", "Aux Blancs : fais entrer ton roi par les cases noires."),
                listOf("c3b4"),
                t(
                    "Kb4! Then Kc5 and Kd6: the bishop can't stop the king on dark squares, and Black's pawns start to fall.",
                    "Rb4 ! Puis Rc5 et Rd6 : le fou ne peut pas arrêter le roi sur les cases noires, et les pions noirs commencent à tomber.",
                ),
            ),
            PlayOut(
                "2b5/1p2k3/4p1p1/3pP2p/P2P1N1P/1P2K1P1/8/8 w - - 0 1",
                t("Win with your good knight: attack the pawns the bishop can't guard.", "Gagne avec ton bon cavalier : attaque les pions que le fou ne défend pas."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 60,
            ),
        ),
    ),
    // Pawn structures
    Lesson(
        "w06-02",
        listOf(
            Show(
                "6k1/pp3ppp/4p3/8/3P4/5P2/PP3P1P/6K1 w - - 0 1",
                t(
                    "Pawn weaknesses: d4 is isolated, with no pawn on the c- or e-file to protect it. f2 and f3 are doubled. Such pawns are easy targets.",
                    "Faiblesses de pions : d4 est isolé, sans pion sur les colonnes c ou e pour le protéger. f2 et f3 sont doublés. Ces pions sont des cibles faciles.",
                ),
                highlights = listOf("d4", "f2", "f3"),
            ),
            FindMove(
                "8/ppp3k1/8/PPP5/8/8/6K1/8 w - - 0 1",
                t("White to play: three pawns against three. Break through!", "Aux Blancs : trois pions contre trois. Perce !"),
                listOf("b5b6"),
                t(
                    "b6! If axb6, then c6 and a6; if cxb6, then a6 and c6. One pawn gets through, and Black's king is too far away.",
                    "b6 ! Si axb6, alors c6 puis a6 ; si cxb6, alors a6 puis c6. Un pion passe, et le roi noir est trop loin.",
                ),
                hint = t("Give up the middle pawn.", "Sacrifie le pion du milieu."),
            ),
            FindMove(
                "1k6/8/8/8/5ppp/8/5PPP/1K6 b - - 0 1",
                t("Black to play: the same idea on the kingside.", "Aux Noirs : la même idée à l'aile roi."),
                listOf("g4g3"),
                t(
                    "g3! Whichever pawn takes, you push the other one through: one pawn will queen. White's king on b1 is too far away.",
                    "g3 ! Quel que soit le pion qui prend, tu pousses l'autre : un pion ira à dame. Le roi blanc en b1 est trop loin.",
                ),
                hint = t("Give up the middle pawn.", "Sacrifie le pion du milieu."),
            ),
            Show(
                "8/8/5k2/2p5/K1P5/8/8/8 w - - 0 1",
                t(
                    "Blocked pawns on c4 and c5: neither can be protected by another pawn. The squares beside them, b5 and d5, are free for the kings.",
                    "Pions bloqués en c4 et c5 : aucun ne peut être protégé par un autre pion. Les cases à côté, b5 et d5, sont libres pour les rois.",
                ),
                highlights = listOf("c5", "b5", "d5"),
            ),
            FindMove(
                "8/8/5k2/2p5/K1P5/8/8/8 w - - 0 1",
                t("White to play: win the c5-pawn.", "Aux Blancs : gagne le pion c5."),
                listOf("a4b5"),
                t(
                    "Kb5! Your king attacks c5 at once, and Black's king is too far to defend it. Then your c-pawn runs.",
                    "Rb5 ! Ton roi attaque c5 tout de suite, et le roi noir est trop loin pour le défendre. Ensuite ton pion c avance.",
                ),
            ),
            FindMove(
                "8/1k3p2/4p3/3pP3/3P3K/2P5/8/8 w - - 0 1",
                t("White to play: attack Black's pawn chain d5-e6-f7.", "Aux Blancs : attaque la chaîne de pions noire d5-e6-f7."),
                listOf("h4g5"),
                t(
                    "Kg5! Go for f7, the base of the chain: it is the only one of those pawns that no pawn protects. Black's king is one move too late.",
                    "Rg5 ! Va vers f7, la base de la chaîne : c'est le seul de ces pions qu'aucun pion ne protège. Le roi noir arrive un coup trop tard.",
                ),
                hint = t("Which pawn of the chain has no pawn behind it?", "Quel pion de la chaîne n'a pas de pion derrière lui ?"),
            ),
            PlayOut(
                "8/8/5kp1/8/P4K2/6P1/8/8 w - - 0 1",
                t("Win with your outside passed pawn: it pulls Black's king away.", "Gagne avec ton pion passé éloigné : il attire le roi noir au loin."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 40,
            ),
            PlayOut(
                "8/7p/2k5/1pP5/1P6/4K3/7P/8 w - - 0 1",
                t("Your protected passed pawn holds Black's king. Go win the h-pawn.", "Ton pion passé protégé retient le roi noir. Va gagner le pion h."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 40,
            ),
        ),
    ),
    // Weak squares and outposts
    Lesson(
        "w06-03",
        listOf(
            Show(
                "3rr1k1/pp3p1p/4bPp1/8/8/8/PP1Q1PPP/R5K1 w - - 0 1",
                t(
                    "A weak square is one no pawn can guard any more. Black has played ...g6 and lost the dark-squared bishop: f6 and h6 are holes, and your pawn sits on f6.",
                    "Une case faible ne peut plus être protégée par un pion. Les Noirs ont joué ...g6 et perdu le fou de cases noires : f6 et h6 sont des trous, et ton pion est en f6.",
                ),
                highlights = listOf("f6", "h6", "g7"),
            ),
            FindMove(
                "3rr1k1/pp3p1p/4bPp1/8/8/8/PP1Q1PPP/R5K1 w - - 0 1",
                t("White to play: use the holes around Black's king.", "Aux Blancs : profite des trous autour du roi noir."),
                listOf("d2h6"),
                t(
                    "Qh6! Qg7 mate is coming: the f6-pawn guards g7, and no Black piece can cover that dark square.",
                    "Dh6 ! Dg7 mat arrive : le pion f6 protège g7, et aucune pièce noire ne peut couvrir cette case noire.",
                ),
            ),
            FindMove(
                "r3r1k1/pp3p1p/4bQp1/8/8/7P/PP3PP1/2B3K1 w - - 0 1",
                t("White to play: your queen is on f6. Bring one more piece.", "Aux Blancs : ta dame est en f6. Amène une pièce de plus."),
                listOf("c1h6"),
                t(
                    "Bh6! Qg7 mate can't be stopped. Without a dark-squared bishop, Black has nothing to guard g7.",
                    "Fh6 ! Dg7 mat est imparable. Sans fou de cases noires, les Noirs n'ont rien pour protéger g7.",
                ),
                hint = t("Which piece can control g7 together with the queen?", "Quelle pièce peut contrôler g7 avec la dame ?"),
            ),
            Show(
                "r2q1r2/pp1np1kp/2pb2p1/3p1pN1/3P4/4P3/PPP2PPP/R1BQ1RK1 w - - 0 1",
                t(
                    "An outpost is a square no enemy pawn can attack. Black's pawns on d5 and f5 can never come back to cover e6: it's a perfect home for a knight.",
                    "Un avant-poste est une case qu'aucun pion adverse ne peut attaquer. Les pions noirs d5 et f5 ne reviendront jamais couvrir e6 : c'est la case idéale d'un cavalier.",
                ),
                highlights = listOf("e6"),
            ),
            FindMove(
                "r2q1r2/pp1np1kp/2pb2p1/3p1pN1/3P4/4P3/PPP2PPP/R1BQ1RK1 w - - 0 1",
                t("White to play: use the e6 outpost.", "Aux Blancs : utilise l'avant-poste e6."),
                listOf("g5e6"),
                t(
                    "Ne6+! From the outpost the knight forks king, queen and rook. After Kf7 Nxd8+, White wins the queen for a knight.",
                    "Ce6+ ! Depuis l'avant-poste, le cavalier attaque roi, dame et tour. Après Rf7 Cxd8+, les Blancs gagnent la dame contre un cavalier.",
                ),
            ),
            FindMove(
                "8/8/p7/1p6/1P3k2/P2K4/8/8 w - - 0 1",
                t("White to play: c5 is a weak square for Black. Use it.", "Aux Blancs : c5 est une case faible pour les Noirs. Profites-en."),
                listOf("d3d4"),
                t(
                    "Kd4! Your king goes to c5, which no Black pawn can guard, then to b6 to win a6. Black's king arrives too late.",
                    "Rd4 ! Ton roi va en c5, qu'aucun pion noir ne peut protéger, puis en b6 pour gagner a6. Le roi noir arrive trop tard.",
                ),
            ),
            FindMove(
                "4k3/8/p3K3/1p6/1P6/P7/8/8 w - - 0 1",
                t("White to play: find the way in for your king.", "Aux Blancs : trouve le chemin de ton roi."),
                listOf("e6d6"),
                t(
                    "Kd6! Then Kc6 and Kb7: no Black pawn can ever guard c6 or b7. Your king reaches a6 and wins the pawn.",
                    "Rd6 ! Puis Rc6 et Rb7 : aucun pion noir ne peut jamais protéger c6 ou b7. Ton roi atteint a6 et gagne le pion.",
                ),
                hint = t("Head for the a6-pawn by the c6 square.", "Vise le pion a6 en passant par c6."),
            ),
            PlayOut(
                "8/5k2/p7/1p6/1P6/P2K4/8/8 w - - 0 1",
                t("Win this pawn ending: use the weak squares c5 and c6.", "Gagne cette finale de pions : utilise les cases faibles c5 et c6."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 40,
            ),
        ),
    ),
    // Open files and the seventh rank
    Lesson(
        "w06-05",
        listOf(
            Show(
                "2r3k1/5ppp/4bn2/8/8/7P/3R1PP1/3R2K1 w - - 0 1",
                t(
                    "An open file has no pawns on it. Rooks belong there: White's doubled rooks rule the d-file, and Black's back rank has no escape square.",
                    "Une colonne ouverte n'a aucun pion. Les tours y sont à leur place : les tours blanches doublées dominent la colonne d, et le roi noir n'a pas de case de fuite.",
                ),
                highlights = listOf("d8"),
            ),
            FindMove(
                "2r3k1/5ppp/4bn2/8/8/7P/3R1PP1/3R2K1 w - - 0 1",
                t("White to play: break in along the open file.", "Aux Blancs : entre par la colonne ouverte."),
                listOf("d2d8"),
                t(
                    "Rd8+! If Rxd8, Rxd8+ Ne8 Rxe8 is mate. After Ne8, Rxc8 wins material: the doubled rooks win the d-file.",
                    "Td8+ ! Si Txd8, Txd8+ Ce8 Txe8 est mat. Après Ce8, Txc8 gagne du matériel : les tours doublées gagnent la colonne d.",
                ),
            ),
            FindMove(
                "4r1k1/4rppp/8/8/8/1N6/1B3PPP/2R3K1 b - - 0 1",
                t("Black to play: your rooks are doubled on the open e-file.", "Aux Noirs : tes tours sont doublées sur la colonne e ouverte."),
                listOf("e7e1", "c1e1", "e8e1"),
                t(
                    "Re1+ Rxe1 Rxe1#. The open file leads straight to White's back rank, and the second rook finishes the job.",
                    "Te1+ Txe1 Txe1#. La colonne ouverte mène droit à la dernière rangée blanche, et la deuxième tour conclut.",
                ),
            ),
            Show(
                "rr4k1/2RR1p1p/6p1/8/8/7P/5PP1/6K1 w - - 0 1",
                t(
                    "The 7th rank is a rook's dream: from there it attacks pawns from the side and keeps the king stuck on the back rank. Two rooks there are a big force.",
                    "La 7e rangée est le rêve d'une tour : de là, elle attaque les pions de côté et bloque le roi sur la dernière rangée. Deux tours là-bas sont une grande force.",
                ),
                highlights = listOf("c7", "d7"),
            ),
            FindMove(
                "rr4k1/2RR1p1p/6p1/8/8/7P/5PP1/6K1 w - - 0 1",
                t("White to play: use your two rooks on the 7th rank.", "Aux Blancs : utilise tes deux tours sur la 7e rangée."),
                listOf("d7f7"),
                t(
                    "Rxf7! The rooks eat pawns along the 7th and threaten Rg7+ and Rxh7. Black's king stays trapped and Black's rooks can't help.",
                    "Txf7 ! Les tours mangent les pions de la 7e et menacent Tg7+ et Txh7. Le roi noir reste enfermé et les tours noires ne peuvent pas aider.",
                ),
            ),
            FindMove(
                "5rk1/pb2nppp/8/8/8/2N5/PP3PPP/3R1BK1 w - - 0 1",
                t("White to play: take the open file to the 7th rank.", "Aux Blancs : prends la colonne ouverte jusqu'à la 7e rangée."),
                listOf("d1d7"),
                t(
                    "Rd7! On the 7th the rook attacks both the bishop on b7 and the knight on e7. Black can't save both.",
                    "Td7 ! Sur la 7e, la tour attaque à la fois le fou b7 et le cavalier e7. Les Noirs ne peuvent pas sauver les deux.",
                ),
                hint = t("Look along the 7th rank.", "Regarde le long de la 7e rangée."),
            ),
            PlayOut(
                "6k1/5p1p/6p1/8/8/8/5PPP/2RR2K1 w - - 0 1",
                t("Use the open files and the 7th rank: mate with your two rooks.", "Utilise les colonnes ouvertes et la 7e rangée : mate avec tes deux tours."),
                PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 40,
            ),
        ),
    ),
    // Bishop vs knight
    Lesson(
        "w06-06",
        listOf(
            Show(
                "8/3nkp2/1p4p1/p6p/P1B1P2P/1P2K1P1/5P2/8 w - - 0 1",
                t(
                    "With pawns on both wings, a bishop is usually stronger than a knight: it covers both sides of the board at once, while a knight needs many moves to switch sides.",
                    "Avec des pions sur les deux ailes, un fou est souvent plus fort qu'un cavalier : il couvre les deux côtés à la fois, le cavalier met de nombreux coups à changer d'aile.",
                ),
            ),
            FindMove(
                "k7/8/8/4n2P/8/3B4/8/1K6 w - - 0 1",
                t("White to play: a knight hates a rook pawn. Push!", "Aux Blancs : un cavalier déteste un pion de la colonne a ou h. Pousse !"),
                listOf("h5h6"),
                t(
                    "h6! The knight can only stop the pawn on h8, and your bishop will cover that square in time. A rook pawn leaves a knight few routes.",
                    "h6 ! Le cavalier ne peut arrêter le pion qu'en h8, et ton fou couvrira cette case à temps. Un pion de bord laisse peu de chemins au cavalier.",
                ),
            ),
            FindMove(
                "8/3k1K2/8/4n2P/8/3B4/8/8 w - - 0 1",
                t("White to play: help your h-pawn through.", "Aux Blancs : aide ton pion h à passer."),
                listOf("f7g7"),
                t(
                    "Kg7! The king guards h7 and h8, the knight's only chances to stop the pawn. Now h6-h7-h8 can't be stopped, even if the knight takes your bishop.",
                    "Rg7 ! Le roi garde h7 et h8, les seules chances du cavalier d'arrêter le pion. Maintenant h6-h7-h8 est imparable, même si le cavalier prend ton fou.",
                ),
                hint = t("Guard the squares in front of the pawn.", "Protège les cases devant le pion."),
            ),
            FindMove(
                "8/5pk1/6p1/7p/5P1P/4KBP1/8/n7 w - - 0 1",
                t("White to play: Black's knight is stuck on a1. Keep it there.", "Aux Blancs : le cavalier noir est coincé en a1. Garde-le là."),
                listOf("f3d1"),
                t(
                    "Bd1! The bishop covers b3 and c2, the knight's only squares. A bishop can cage a knight from far away; now your king can play freely.",
                    "Fd1 ! Le fou couvre b3 et c2, les seules cases du cavalier. Un fou peut enfermer un cavalier de loin ; ton roi est maintenant libre.",
                ),
                hint = t("Which squares can the knight reach?", "Quelles cases le cavalier peut-il atteindre ?"),
            ),
            Show(
                "4K3/8/8/5k2/7P/8/4B3/8 b - - 0 1",
                t(
                    "A bishop has one weakness: it sees only one colour. White's bishop is light, the h8 corner is dark: if Black's king gets to h8, it can never be driven out.",
                    "Le fou a une faiblesse : il ne voit qu'une couleur. Le fou blanc est sur cases blanches, le coin h8 est noir : si le roi noir y arrive, il ne pourra plus en être chassé.",
                ),
                highlights = listOf("h8"),
            ),
            FindMove(
                "4K3/8/8/5k2/7P/8/4B3/8 b - - 0 1",
                t("Black to play: save the game.", "Aux Noirs : sauve la partie."),
                listOf("f5g6"),
                t(
                    "Kg6! Head for h8 and h7. Once your king is in the corner the game is a draw: the bishop can't control h8.",
                    "Rg6 ! Va vers h8 et h7. Une fois ton roi dans le coin, c'est nulle : le fou ne peut pas contrôler h8.",
                ),
                hint = t("Run to the corner.", "Cours vers le coin."),
            ),
            PlayOut(
                "8/3nkp2/1p4p1/p6p/P1B1P2P/1P2K1P1/5P2/8 w - - 0 1",
                t("Win with the bishop: make passed pawns and use its long range.", "Gagne avec le fou : crée des pions passés et sers-toi de sa longue portée."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 60,
            ),
        ),
    ),
    // Trade at the right time
    Lesson(
        "w06-08",
        listOf(
            Show(
                "3r4/4kppp/8/8/P7/4K3/5PPP/3R4 w - - 0 1",
                t(
                    "When you are ahead, trade pieces, not pawns: the fewer pieces left, the more your extra pawn counts. When you are behind, avoid trades.",
                    "Quand tu as l'avantage, échange les pièces, pas les pions : moins il reste de pièces, plus ton pion de plus compte. Quand tu es en retard, évite les échanges.",
                ),
            ),
            FindMove(
                "3r4/4kppp/8/8/P7/4K3/5PPP/3R4 w - - 0 1",
                t("White to play: you are a pawn up. Simplify.", "Aux Blancs : tu as un pion de plus. Simplifie."),
                listOf("d1d8"),
                t(
                    "Rxd8! After Kxd8 the pawn ending is won: the a-pawn pulls Black's king away while your king takes the kingside pawns.",
                    "Txd8 ! Après Rxd8, la finale de pions est gagnée : le pion a attire le roi noir au loin pendant que ton roi prend les pions de l'aile roi.",
                ),
            ),
            FindMove(
                "3r4/ppp5/4k3/7p/8/8/PPP1K3/3R4 b - - 0 1",
                t("Black to play: you have an extra h-pawn. Simplify.", "Aux Noirs : tu as un pion h de plus. Simplifie."),
                listOf("d8d1"),
                t(
                    "Rxd1! After Kxd1 your king is more active and the h-pawn is far from White's king: the pawn ending is winning for Black.",
                    "Txd1 ! Après Rxd1, ton roi est plus actif et le pion h est loin du roi blanc : la finale de pions est gagnante pour les Noirs.",
                ),
            ),
            FindMove(
                "Q7/3q1k2/6p1/7p/P3K2P/6P1/8/8 w - - 0 1",
                t("White to play: force the queens off.", "Aux Blancs : force l'échange des dames."),
                listOf("a8d5"),
                t(
                    "Qd5+! Black must take, Qxd5+ Kxd5, or lose the queen. The pawn ending is easily won thanks to your passed a-pawn.",
                    "Dd5+ ! Les Noirs doivent prendre, Dxd5+ Rxd5, ou perdre la dame. La finale de pions est facile grâce à ton pion a passé.",
                ),
                hint = t("Check and offer the trade at the same time.", "Fais échec et propose l'échange en même temps."),
            ),
            Show(
                "8/8/4k1p1/3b3p/2B4P/3K2P1/P7/8 w - - 0 1",
                t(
                    "Before you trade into a pawn ending, look ahead: will your king or a passed pawn be faster? Here the answer is yes for White.",
                    "Avant d'échanger vers une finale de pions, regarde plus loin : ton roi ou un pion passé sera-t-il plus rapide ? Ici, la réponse est oui pour les Blancs.",
                ),
            ),
            FindMove(
                "8/8/4k1p1/3b3p/2B4P/3K2P1/P7/8 w - - 0 1",
                t("White to play: trade into the winning pawn ending.", "Aux Blancs : échange vers la finale de pions gagnante."),
                listOf("c4d5"),
                t(
                    "Bxd5+! After Kxd5 the a-pawn is a far-away passed pawn: Black's king must chase it, and your king takes the kingside pawns.",
                    "Fxd5+ ! Après Rxd5, le pion a est un pion passé éloigné : le roi noir doit le poursuivre, et ton roi prend les pions de l'aile roi.",
                ),
            ),
            PlayOut(
                "3k4/5ppp/8/8/P7/4K3/5PPP/8 w - - 0 1",
                t("The rooks are off. Win the pawn ending.", "Les tours sont échangées. Gagne la finale de pions."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 50,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
