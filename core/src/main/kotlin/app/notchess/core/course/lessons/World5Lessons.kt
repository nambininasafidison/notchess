package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 5: essential endgames. */
internal val world5Lessons: List<Lesson> = listOf(
    // King and pawn vs king
    Lesson(
        "w05-01",
        listOf(
            Show(
                "8/8/4k3/8/8/3K4/4P3/8 w - - 0 1",
                t(
                    "King and pawn vs king: the king leads, the pawn follows. The key squares of the e2-pawn are d4, e4 and f4. Get your king to one and you win.",
                    "Roi et pion contre roi : le roi ouvre la voie, le pion suit. Les cases clés du pion e2 sont d4, e4 et f4. Amène ton roi sur l'une d'elles et tu gagnes.",
                ),
                highlights = listOf("d4", "e4", "f4"),
            ),
            FindMove(
                "8/8/8/5k2/8/3K4/4P3/8 w - - 0 1",
                t("White to play: put your king on a key square.", "Aux Blancs : place ton roi sur une case clé."),
                listOf("d3d4"),
                t(
                    "Kd4 reaches a key square: the pawn will queen. Pushing first (e4+?) lets Black's king stand in front of it: draw.",
                    "Rd4 atteint une case clé : le pion ira à dame. Pousser d'abord (e4+ ?) laisse le roi noir se placer devant lui : nulle.",
                ),
                hint = t("The key squares are d4, e4 and f4.", "Les cases clés sont d4, e4 et f4."),
            ),
            FindMove(
                "8/3k4/8/5K2/4P3/8/8/8 w - - 0 1",
                t("White to play: the pawn is on e4. Find the winning king move.", "Aux Blancs : le pion est en e4. Trouve le coup de roi gagnant."),
                listOf("f5f6"),
                t(
                    "For a pawn on e4 the key squares are d6, e6 and f6. Kf6 gets there first. After Ke5? Ke7! Black holds.",
                    "Pour un pion en e4, les cases clés sont d6, e6 et f6. Rf6 y arrive le premier. Après Re5 ? Re7 ! les Noirs tiennent.",
                ),
                hint = t("Key squares are two ranks ahead of the pawn.", "Les cases clés sont deux rangées devant le pion."),
            ),
            FindMove(
                "4k3/8/3KP3/8/8/8/8/8 w - - 0 1",
                t("White to play and win: push at the right moment.", "Aux Blancs de jouer et gagner : pousse au bon moment."),
                listOf("e6e7", "e8f7", "d6d7"),
                t(
                    "e7 is safe because your king guards it. After Kf7, Kd7 covers e8 and the pawn queens.",
                    "e7 est sûr car ton roi le protège. Après Rf7, Rd7 contrôle e8 et le pion va à dame.",
                ),
            ),
            FindMove(
                "3k4/8/4PK2/8/8/8/8/8 w - - 0 1",
                t("White to play: win, and beware of stalemate.", "Aux Blancs : gagne, et attention au pat."),
                listOf("f6f7"),
                t(
                    "Kf7 controls e7 and e8: the pawn walks in. e7+? Ke8 leaves only Ke6, stalemate, or losing the pawn.",
                    "Rf7 contrôle e7 et e8 : le pion passe. e7+ ? Re8 ne laisse que Re6, pat, ou la perte du pion.",
                ),
                hint = t("Take e8 away from Black's king first.", "Enlève d'abord la case e8 au roi noir."),
            ),
            Show(
                "k7/8/1K6/P7/8/8/8/8 w - - 0 1",
                t(
                    "The rook pawn is the exception. Once Black's king is in the corner, White can't drive it out: a6 and a7 only lead to stalemate. Draw.",
                    "Le pion de tour est l'exception. Une fois le roi noir dans le coin, impossible de l'en chasser : a6 et a7 ne mènent qu'au pat. Nulle.",
                ),
                highlights = listOf("a8"),
            ),
            FindMove(
                "8/8/4k3/PK6/8/8/8/8 b - - 0 1",
                t("Black to play: save the game against the rook pawn.", "Aux Noirs : sauve la partie contre le pion de tour."),
                listOf("e6d7"),
                t(
                    "Kd7 heads for c8 and b8, in front of the pawn. Once your king reaches the corner, it's a draw.",
                    "Rd7 file vers c8 et b8, devant le pion. Une fois ton roi dans le coin, c'est nulle.",
                ),
                hint = t("Run to the corner.", "Cours vers le coin."),
            ),
            PlayOut(
                "8/4k3/8/8/3K4/8/4P3/8 w - - 0 1",
                t("Win it: promote your pawn.", "Gagne : mène ton pion à dame."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 30,
            ),
        ),
    ),
    // The opposition
    Lesson(
        "w05-02",
        listOf(
            Show(
                "8/8/4k3/8/4K3/4P3/8/8 b - - 0 1",
                t(
                    "Opposition: the kings face each other with one square between them. The side to move must give way. Here Black steps aside and White's king goes forward.",
                    "L'opposition : les rois se font face, une case entre eux. Le camp au trait doit céder. Ici les Noirs s'écartent et le roi blanc avance.",
                ),
                highlights = listOf("e4", "e6"),
            ),
            FindMove(
                "8/4k3/8/3K4/4P3/8/8/8 w - - 0 1",
                t("White to play: take the opposition.", "Aux Blancs : prends l'opposition."),
                listOf("d5e5"),
                t(
                    "Ke5 faces Black's king with one square between. Black must give way, and your king reaches d6 or f6.",
                    "Re5 fait face au roi noir, une case entre eux. Les Noirs doivent céder, et ton roi atteint d6 ou f6.",
                ),
            ),
            FindMove(
                "8/3k4/8/8/4K3/4P3/8/8 b - - 0 1",
                t("Black to play: hold the draw.", "Aux Noirs : tiens la nulle."),
                listOf("d7e6"),
                t(
                    "Ke6 takes the opposition: White's king can't get to d5, e5 or f5. Any other move lets it through.",
                    "Re6 prend l'opposition : le roi blanc ne peut aller ni en d5, ni en e5, ni en f5. Tout autre coup le laisse passer.",
                ),
                hint = t("Face the white king.", "Fais face au roi blanc."),
            ),
            FindMove(
                "8/8/8/4k3/8/3K4/4P3/8 w - - 0 1",
                t("White to play and win.", "Aux Blancs de jouer et gagner."),
                listOf("d3e3"),
                t(
                    "Ke3 stands in front of the pawn and takes the opposition. Black must give way, and your king walks to d4 or f4.",
                    "Re3 se place devant le pion et prend l'opposition. Les Noirs cèdent, et ton roi va en d4 ou f4.",
                ),
                hint = t("Put your king in front of the pawn.", "Place ton roi devant le pion."),
            ),
            Show(
                "8/3k4/8/4K3/4P3/8/8/8 w - - 0 1",
                t(
                    "Black stepped aside to d7. Go round the other side: Kf6 reaches a key square. This is called outflanking.",
                    "Les Noirs se sont écartés en d7. Contourne par l'autre côté : Rf6 atteint une case clé. C'est le débordement.",
                ),
                arrows = listOf("e5f6"),
            ),
            FindMove(
                "8/4k3/4P3/3K4/8/8/8/8 b - - 0 1",
                t("Black to play and draw. Where does your king go?", "Aux Noirs de jouer et faire nulle. Où va ton roi ?"),
                listOf("e7e8"),
                t(
                    "Ke8, straight back. When White's king comes to d6 or f6, take the opposition on d8 or f8. Kd8? Kd6! wins for White.",
                    "Re8, tout droit en arrière. Quand le roi blanc vient en d6 ou f6, prends l'opposition en d8 ou f8. Rd8 ? Rd6 ! gagne pour les Blancs.",
                ),
                hint = t("Step straight back.", "Recule tout droit."),
            ),
            FindMove(
                "8/8/4k3/8/3K4/8/4P3/8 w - - 0 1",
                t("White to play: the pawn is far behind. Win anyway.", "Aux Blancs : le pion est loin derrière. Gagne quand même."),
                listOf("d4e4"),
                t(
                    "Ke4 takes the opposition and keeps your king on a key square. Pushing the pawn now would let Black's king block it.",
                    "Re4 prend l'opposition et garde ton roi sur une case clé. Pousser le pion maintenant laisserait le roi noir le bloquer.",
                ),
            ),
            PlayOut(
                "8/8/4k3/8/8/3K4/4P3/8 b - - 0 1",
                t("Black to play: hold the draw.", "Aux Noirs : tiens la nulle."),
                PlayGoal.DRAW,
                engineElo = 1800,
                maxMoves = 25,
            ),
        ),
    ),
    // The rule of the square
    Lesson(
        "w05-03",
        listOf(
            Show(
                "8/8/8/6k1/2P5/8/8/K7 b - - 0 1",
                t(
                    "The rule of the square: draw a square from the pawn to its queening rank. If the defending king can step into it, it catches the pawn.",
                    "La règle du carré : trace un carré du pion jusqu'à sa rangée de promotion. Si le roi adverse peut y entrer, il rattrape le pion.",
                ),
                highlights = listOf("c4", "c8", "g8", "g4"),
            ),
            FindMove(
                "8/8/8/2P5/6k1/8/8/K7 b - - 0 1",
                t("Black to play: catch the pawn.", "Aux Noirs : rattrape le pion."),
                listOf("g4f5"),
                t(
                    "Kf5 steps into the square c5-c8-f8-f5. From there your king reaches the pawn in time.",
                    "Rf5 entre dans le carré c5-c8-f8-f5. De là, ton roi rattrape le pion à temps.",
                ),
                hint = t("Find the square of the c5-pawn.", "Trouve le carré du pion c5."),
            ),
            FindMove(
                "7K/8/8/8/1P4k1/8/8/8 w - - 0 1",
                t("White to play and win.", "Aux Blancs de jouer et gagner."),
                listOf("b4b5"),
                t(
                    "After b5 the square is b5-b8-e8-e5. Black's king on g4 can't get in: the pawn queens.",
                    "Après b5, le carré est b5-b8-e8-e5. Le roi noir en g4 ne peut pas y entrer : le pion va à dame.",
                ),
                hint = t("Count the square of the pawn after your move.", "Compte le carré du pion après ton coup."),
            ),
            FindMove(
                "8/8/8/8/6k1/8/P7/7K w - - 0 1",
                t("White to play and win.", "Aux Blancs de jouer et gagner."),
                listOf("a2a4"),
                t(
                    "From its first square the pawn may jump two: a4. The square a4-a8-e8-e4 is out of reach of Black's king.",
                    "Depuis sa case de départ, le pion peut avancer de deux : a4. Le carré a4-a8-e8-e4 est hors de portée du roi noir.",
                ),
                hint = t("A pawn on its first square can move two.", "Un pion sur sa case de départ peut avancer de deux."),
            ),
            FindMove(
                "7K/8/8/8/8/8/1P5k/8 b - - 0 1",
                t("Black to play: the pawn hasn't moved yet. Catch it.", "Aux Noirs : le pion n'a pas encore bougé. Rattrape-le."),
                listOf("h2g3"),
                t(
                    "The pawn can jump to b4, so count its square from b4: b4-b8-f8-f4. Only Kg3 lets your king reach f4 in time.",
                    "Le pion peut sauter en b4 : compte son carré depuis b4 (b4-b8-f8-f4). Seul Rg3 permet à ton roi d'atteindre f4 à temps.",
                ),
            ),
            FindMove(
                "7K/8/k1P5/7p/8/8/8/8 w - - 0 1",
                t("White to play and draw. Both pawns look out of reach.", "Aux Blancs de jouer et faire nulle. Les deux pions semblent hors d'atteinte."),
                listOf("h8g7", "h5h4", "g7f6"),
                t(
                    "Réti's idea: on the diagonal, your king chases the h-pawn and backs up the c-pawn at once. If Black takes c6, your king is in the h-pawn's square.",
                    "L'idée de Réti : sur la diagonale, ton roi chasse le pion h et soutient le pion c à la fois. Si les Noirs prennent c6, ton roi est dans le carré du pion h.",
                ),
                hint = t("Walk along the long diagonal.", "Marche sur la grande diagonale."),
            ),
        ),
    ),
    // The Lucena position
    Lesson(
        "w05-05",
        listOf(
            Show(
                "3K4/3P1k2/8/8/8/8/2r5/4R3 w - - 0 1",
                t(
                    "The Lucena position: your pawn on the 7th, your king in front of it, Black's king cut off by your rook. It's a win, but your king must escape the checks.",
                    "La position de Lucena : ton pion en 7e rangée, ton roi devant lui, le roi noir coupé par ta tour. C'est gagné, mais ton roi doit échapper aux échecs.",
                ),
                highlights = listOf("d7", "e1"),
            ),
            Show(
                "3K4/3P2k1/8/8/5R2/8/2r5/8 b - - 0 1",
                t(
                    "The plan: Rf1+ pushes the king one file further, then Rf4! Your king walks out (Ke7, Kd6, Ke6, Kd5) and the rook blocks the last check on d4.",
                    "Le plan : Tf1+ repousse le roi d'une colonne, puis Tf4 ! Ton roi sort (Re7, Rd6, Re6, Rd5) et la tour bloque le dernier échec en d4.",
                ),
                arrows = listOf("f4d4"),
            ),
            FindMove(
                "8/3P2k1/8/3K4/5R2/8/8/3r4 w - - 0 1",
                t("White to play: the rook checks again. Build the bridge.", "Aux Blancs : la tour fait encore échec. Construis le pont."),
                listOf("f4d4"),
                t(
                    "Rd4 blocks the check and nothing can stop d8=Q. If Black takes on d4, your king takes back.",
                    "Td4 bloque l'échec et rien n'arrête d8=D. Si les Noirs prennent en d4, ton roi reprend.",
                ),
                hint = t("Use your rook as a shield.", "Sers-toi de ta tour comme bouclier."),
                alsoAccepted = listOf("d5e6", "d5c6"),
            ),
            FindMove(
                "8/3P2k1/8/4K3/5R2/8/8/3r4 b - - 0 1",
                t("Black to play: White's king left its pawn. Save the game.", "Aux Noirs : le roi blanc a quitté son pion. Sauve la partie."),
                listOf("d1d7"),
                t(
                    "Rxd7! Rook against rook is a draw. That's why White must block with Rd4 instead of stepping away.",
                    "Txd7 ! Tour contre tour, c'est nulle. Voilà pourquoi les Blancs doivent bloquer par Td4 au lieu de s'écarter.",
                ),
            ),
            PlayOut(
                "3K4/3P1k2/8/8/8/8/2r5/4R3 w - - 0 1",
                t("Win the Lucena: build the bridge and promote.", "Gagne la Lucena : construis le pont et va à dame."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            FindMove(
                "8/1k2P3/8/4K3/2R5/8/8/4r3 w - - 0 1",
                t("White to play: the same idea on the other wing.", "Aux Blancs : la même idée de l'autre côté."),
                listOf("c4e4"),
                t(
                    "Re4 blocks the check: the bridge again. Black can only trade rooks, and the pawn queens.",
                    "Te4 bloque l'échec : encore le pont. Les Noirs ne peuvent qu'échanger les tours, et le pion va à dame.",
                ),
                alsoAccepted = listOf("e5d6", "e5f6"),
            ),
            PlayOut(
                "4K3/2k1P3/8/8/8/8/5r2/3R4 w - - 0 1",
                t("Win this Lucena: the bridge works on this side too.", "Gagne cette Lucena : le pont marche aussi de ce côté."),
                PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                "2K5/2P1k3/8/8/8/8/1r6/3R4 w - - 0 1",
                t("Win again: cut, bridge, promote.", "Gagne encore : coupe, pont, promotion."),
                PlayGoal.PROMOTE,
                engineElo = 1800,
                maxMoves = 30,
            ),
        ),
    ),
    // The Philidor position
    Lesson(
        "w05-06",
        listOf(
            Show(
                "4k3/R7/1r6/4PK2/8/8/8/8 w - - 0 1",
                t(
                    "The Philidor position: Black's king stands in front of the pawn and the rook guards the 6th rank. White's king can't come forward.",
                    "La position de Philidor : le roi noir est devant le pion et la tour garde la 6e rangée. Le roi blanc ne peut pas avancer.",
                ),
                highlights = listOf("b6", "c6", "d6", "e6", "f6"),
            ),
            FindMove(
                "4k3/R7/1r2P3/5K2/8/8/8/8 b - - 0 1",
                t("Black to play: the pawn has moved to e6. Now what?", "Aux Noirs : le pion est passé en e6. Et maintenant ?"),
                listOf("b6b1"),
                t(
                    "Drop the rook back (Rb1) and check from behind. With the pawn on e6, White's king has nowhere to hide from the checks.",
                    "Recule la tour (Tb1) et donne des échecs par derrière. Avec le pion en e6, le roi blanc ne peut plus s'abriter.",
                ),
                hint = t("Your rook's job on the 6th rank is over.", "Le travail de ta tour sur la 6e rangée est terminé."),
                alsoAccepted = listOf("b6b2", "b6b3", "b6b4"),
            ),
            FindMove(
                "4k3/R7/4PK2/8/8/8/8/1r6 b - - 0 1",
                t("Black to play: White threatens Ra8 mate.", "Aux Noirs : les Blancs menacent Ta8 mat."),
                listOf("b1f1"),
                t(
                    "Rf1+ starts the checks from behind. The white king can't escape them without leaving its pawn: draw.",
                    "Tf1+ lance les échecs par derrière. Le roi blanc ne peut y échapper sans abandonner son pion : nulle.",
                ),
            ),
            Show(
                "4k3/R7/4P3/4K3/8/8/8/4r3 w - - 0 1",
                t(
                    "This is the second half of the defence. The pawn on e6 gives White's king no shelter, so the checks from behind never end.",
                    "C'est la seconde moitié de la défense. Le pion en e6 n'offre aucun abri au roi blanc : les échecs par derrière ne finissent jamais.",
                ),
                arrows = listOf("e1e5"),
            ),
            FindMove(
                "4k3/7R/3KP3/8/8/8/8/5r2 b - - 0 1",
                t("Black to play: White threatens Rh8 mate.", "Aux Noirs : les Blancs menacent Th8 mat."),
                listOf("f1d1"),
                t(
                    "Rd1+! Check from behind again. Kf8? Rh8+ and the white king gets to d7: lost.",
                    "Td1+ ! Encore un échec par derrière. Rf8 ? Th8+ et le roi blanc arrive en d7 : perdu.",
                ),
            ),
            FindMove(
                "1r2k3/R7/4K3/4P3/8/8/8/8 b - - 0 1",
                t("Black to play: White's king got to e6. Find the only save.", "Aux Noirs : le roi blanc est arrivé en e6. Trouve le seul sauvetage."),
                listOf("b8b6"),
                t(
                    "Rb6+! Checks from the side drive the king away from its pawn, and e5 falls next. A passive rook on b8 would lose.",
                    "Tb6+ ! Les échecs de côté éloignent le roi de son pion, et e5 tombe ensuite. Une tour passive en b8 perdrait.",
                ),
            ),
            PlayOut(
                "4k3/R7/1r6/4PK2/8/8/8/8 b - - 0 1",
                t("Hold the Philidor: draw.", "Tiens la Philidor : nulle."),
                PlayGoal.DRAW,
                engineElo = 1800,
                maxMoves = 30,
            ),
            PlayOut(
                "4k3/R7/1r2P3/5K2/8/8/8/8 b - - 0 1",
                t("The pawn is on e6: hold the draw.", "Le pion est en e6 : tiens la nulle."),
                PlayGoal.DRAW,
                engineElo = 1800,
                maxMoves = 30,
            ),
        ),
    ),
    // Queen vs pawn
    Lesson(
        "w05-08",
        listOf(
            Show(
                "7K/8/8/8/8/4Q3/3p4/3k4 w - - 0 1",
                t(
                    "Queen vs pawn on the 7th: check until the king must stand in front of its pawn, as here. That gives you a free move: bring your king closer. Repeat.",
                    "Dame contre pion en 7e : fais échec jusqu'à ce que le roi doive se placer devant son pion, comme ici. Tu gagnes un temps : rapproche ton roi. Recommence.",
                ),
                arrows = listOf("h8g7"),
            ),
            FindMove(
                "7K/8/8/8/8/8/3pk3/6Q1 w - - 0 1",
                t("White to play: stop the pawn from queening.", "Aux Blancs : empêche le pion d'aller à dame."),
                listOf("g1g4"),
                t(
                    "Check! While you keep checking, the pawn can't queen. Keep going until the king has to step in front of it on d1.",
                    "Échec ! Tant que tu fais échec, le pion ne peut pas aller à dame. Continue jusqu'à ce que le roi doive se placer devant lui en d1.",
                ),
                hint = t("Every check gains time.", "Chaque échec fait gagner du temps."),
                alsoAccepted = listOf("g1g2", "g1h2"),
            ),
            FindMove(
                "Q7/8/8/8/8/2K5/3p4/3k4 w - - 0 1",
                t("White to play: your king has arrived. Mate in 2.", "Aux Blancs : ton roi est arrivé. Mat en 2."),
                listOf("a8e4", "d1c1", "e4c2"),
                t(
                    "Qe4 takes the whole e-file: Black's king can only go to c1, and Qc2 is mate.",
                    "De4 prend toute la colonne e : le roi noir ne peut aller qu'en c1, et Dc2 est mat.",
                ),
                hint = t("Take away e1 and e2 first.", "Enlève d'abord e1 et e2."),
            ),
            Show(
                "7K/8/8/8/8/1Q6/2p5/k7 w - - 0 1",
                t(
                    "The bishop pawn trick: Black's king hides on a1. Qxc2 would be stalemate, and White's king is too far away to help. Draw.",
                    "Le piège du pion de fou : le roi noir se cache en a1. Dxc2 serait pat, et le roi blanc est trop loin pour aider. Nulle.",
                ),
                highlights = listOf("a1", "c2"),
            ),
            FindMove(
                "7K/8/8/8/8/8/1kpQ4/8 b - - 0 1",
                t("Black to play: your c-pawn is pinned. Hold the draw.", "Aux Noirs : ton pion c est cloué. Tiens la nulle."),
                listOf("b2b1"),
                t(
                    "Kb1 guards the pawn and c1. When the queen checks, answer ...Ka1: taking on c2 would be stalemate.",
                    "Rb1 protège le pion et c1. Quand la dame fait échec, réponds ...Ra1 : prendre en c2 serait pat.",
                ),
                hint = t("Your king belongs next to the pawn.", "Ta place est à côté du pion."),
            ),
            FindMove(
                "7K/8/8/8/3Q4/8/pk6/8 b - - 0 1",
                t("Black to play: hold the draw with the rook pawn.", "Aux Noirs : tiens la nulle avec le pion de tour."),
                listOf("b2b1"),
                t(
                    "Kb1! The king hides in front of its pawn. If the queen comes too close, ...Ka1 and Black is stalemated.",
                    "Rb1 ! Le roi se cache devant son pion. Si la dame s'approche trop, ...Ra1 et les Noirs sont pat.",
                ),
                hint = t("Get in front of your pawn.", "Place-toi devant ton pion."),
            ),
            PlayOut(
                "8/8/8/K7/8/8/3pk3/7Q w - - 0 1",
                t("Win it: stop the pawn, win it, then mate.", "Gagne : arrête le pion, prends-le, puis fais mat."),
                PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 50,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
