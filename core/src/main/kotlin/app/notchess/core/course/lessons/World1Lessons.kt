package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.Collect
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 1: the basics (move, capture, checkmate). */
internal val world1Lessons: List<Lesson> = listOf(
    // The board and the pieces
    Lesson(
        "w01-01",
        listOf(
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t("The board has 64 squares. White starts at the bottom, Black at the top, and White always moves first.", "L'échiquier a 64 cases. Les Blancs sont en bas, les Noirs en haut, et les Blancs jouent toujours en premier."),
                highlights = listOf("h1"),
            ),
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t("Rooks in the corners, then knights, then bishops. The queen stands on her own color (d1), the king next to her (e1).", "Les tours dans les coins, puis les cavaliers, puis les fous. La dame est sur sa couleur (d1), le roi à côté d'elle (e1)."),
                highlights = listOf("d1", "e1"),
            ),
            Show(
                fen = "4k3/8/8/8/8/8/8/4K3 w - - 0 1",
                text = t("Files go from a to h, ranks from 1 to 8. A square is named by both: this one is e4.", "Les colonnes vont de a à h, les rangées de 1 à 8. Une case porte les deux : celle-ci est e4."),
                highlights = listOf("e4"),
            ),
            Collect(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                prompt = t("Move a pawn to the star on e4.", "Amène un pion sur l'étoile en e4."),
                targets = listOf("e4"),
                maxMoves = 1,
            ),
            Collect(
                fen = "7k/8/8/n3p3/8/8/8/R5K1 w - - 0 1",
                prompt = t("To capture, move onto an enemy piece. Take both black pieces.", "Pour prendre, va sur la case d'une pièce adverse. Prends les deux pièces noires."),
                targets = listOf("a5", "e5"),
                maxMoves = 2,
            ),
            FindMove(
                fen = "6k1/5ppp/8/3q4/8/8/5PPP/3R2K1 w - - 0 1",
                prompt = t("White to play: capture the black queen.", "Aux Blancs : prends la dame noire."),
                line = listOf("d1d5"),
                explanation = t("Rxd5: the rook lands on the queen's square and the queen leaves the board.", "Txd5 : la tour arrive sur la case de la dame, et la dame quitte l'échiquier."),
                hint = t("Your rook moves along the d-file.", "Ta tour se déplace sur la colonne d."),
            ),
            Collect(
                fen = "8/5k2/8/8/8/3K4/8/R7 w - - 0 1",
                prompt = t("Your rook stands in the corner a1. Visit the other three corners: a8, h8 and h1.", "Ta tour est dans le coin a1. Visite les trois autres coins : a8, h8 et h1."),
                targets = listOf("a8", "h8", "h1"),
                maxMoves = 3,
            ),
            Collect(
                fen = "5k2/8/3p3b/8/8/8/6K1/R2n4 w - - 0 1",
                prompt = t("Take the three black pieces with your rook in 3 moves.", "Prends les trois pièces noires avec ta tour en 3 coups."),
                targets = listOf("d1", "d6", "h6"),
                maxMoves = 3,
            ),
            Collect(
                fen = "r7/5k2/8/b2p3p/8/8/6K1/R2n4 w - - 0 1",
                prompt = t("Take all five black pieces in 5 moves. Plan the order before you start!", "Prends les cinq pièces noires en 5 coups. Prévois l'ordre avant de commencer !"),
                targets = listOf("d1", "d5", "h5", "a5", "a8"),
                maxMoves = 5,
            ),
        ),
    ),
    // The pawn
    Lesson(
        "w01-02",
        listOf(
            Show(
                fen = "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1",
                text = t("A pawn moves straight ahead, one square at a time. On its very first move, it may jump two squares.", "Le pion avance tout droit, d'une case à la fois. À son tout premier coup, il peut avancer de deux cases."),
                arrows = listOf("e2e3", "e2e4"),
            ),
            Show(
                fen = "4k3/8/8/3ppp2/4P3/8/8/4K3 w - - 0 1",
                text = t("A pawn captures one square diagonally forward. It can't capture straight ahead: the pawn on e5 blocks it.", "Le pion prend en diagonale, une case vers l'avant. Il ne prend jamais tout droit : le pion e5 le bloque."),
                arrows = listOf("e4d5", "e4f5"),
                highlights = listOf("e5"),
            ),
            Collect(
                fen = "7k/8/8/8/8/8/4P3/6K1 w - - 0 1",
                prompt = t("Push your pawn to the star in 3 moves.", "Pousse ton pion jusqu'à l'étoile en 3 coups."),
                targets = listOf("e6"),
                maxMoves = 3,
            ),
            Collect(
                fen = "k7/8/5b2/4n3/3P4/8/8/6K1 w - - 0 1",
                prompt = t("Capture diagonally: take both stars with your pawn.", "Prends en diagonale : attrape les deux étoiles avec ton pion."),
                targets = listOf("e5", "f6"),
                maxMoves = 2,
            ),
            FindMove(
                fen = "6k1/6pp/8/3n1p2/4P3/8/5PPP/6K1 w - - 0 1",
                prompt = t("Your pawn can take two things. Take the better one.", "Ton pion peut prendre deux choses. Prends la meilleure."),
                line = listOf("e4d5"),
                explanation = t("exd5 wins a knight. Taking the f5 pawn would only win a pawn.", "exd5 gagne un cavalier. Prendre le pion f5 ne gagnerait qu'un pion."),
                hint = t("A knight is worth more than a pawn.", "Un cavalier vaut plus qu'un pion."),
            ),
            FindMove(
                fen = "r5k1/p4ppp/3n1n2/8/3PP3/8/PB3PPP/2R3K1 w - - 0 1",
                prompt = t("Push a pawn to attack both knights.", "Pousse un pion pour attaquer les deux cavaliers."),
                line = listOf("e4e5", "d6e8", "e5f6"),
                explanation = t("e5 attacks d6 and f6 at once. Black saves one knight, you take the other.", "e5 attaque d6 et f6 à la fois. Les Noirs sauvent un cavalier, tu prends l'autre."),
                hint = t("A pawn on e5 would attack d6 and f6.", "Un pion en e5 attaquerait d6 et f6."),
            ),
            Collect(
                fen = "7k/8/8/1n1p1b2/2P1P1P1/8/8/6K1 w - - 0 1",
                prompt = t("Three pawns, three pieces, 3 moves: each pawn takes one. Who takes what?", "Trois pions, trois pièces, 3 coups : chaque pion en prend une. Qui prend quoi ?"),
                targets = listOf("b5", "d5", "f5"),
                maxMoves = 3,
            ),
            FindMove(
                fen = "6k1/pp3ppp/2p5/n3p3/8/2NP4/PPP2PPP/6K1 w - - 0 1",
                prompt = t("White to play: win the knight with a pawn.", "Aux Blancs : gagne le cavalier avec un pion."),
                line = listOf("b2b4"),
                explanation = t("b4! The a5 knight is attacked and has nowhere to go: your pawns guard b3 and c4, its own pawns block b7 and c6.", "b4 ! Le cavalier a5 est attaqué et n'a aucune case : tes pions gardent b3 et c4, ses propres pions bloquent b7 et c6."),
                hint = t("Where could the a5 knight go?", "Où le cavalier a5 pourrait-il aller ?"),
            ),
            FindMove(
                fen = "6k1/pp4pp/2r1n3/3p1p2/4P3/8/PPP2PPP/2B2RK1 w - - 0 1",
                prompt = t("White to play: your pawn can take on d5 or on f5. Which capture wins more?", "Aux Blancs : ton pion peut prendre en d5 ou en f5. Quelle prise gagne le plus ?"),
                line = listOf("e4d5", "c6c2", "d5e6"),
                explanation = t("exd5! From d5 the pawn attacks the rook and the knight. Black saves the rook, you take the knight. exf5 would attack only the knight.", "exd5 ! En d5, le pion attaque la tour et le cavalier. Les Noirs sauvent la tour, tu prends le cavalier. exf5 n'attaquerait que le cavalier."),
                hint = t("Look at what the pawn attacks after its capture.", "Regarde ce que le pion attaque après sa prise."),
            ),
            FindMove(
                fen = "6k1/pp2qppp/1n1r1n2/8/2P1P3/2N5/PPQ1B1PP/5R1K w - - 0 1",
                prompt = t("White to play: two pawn pushes attack two pieces. Only one of them works.", "Aux Blancs : deux poussées de pion attaquent deux pièces. Une seule marche."),
                line = listOf("c4c5", "d6d8", "c5b6"),
                explanation = t("c5 hits the rook and the b6 knight: Black saves the rook, cxb6. e5? fails, the e7 queen simply takes the pawn.", "c5 attaque la tour et le cavalier b6 : les Noirs sauvent la tour, cxb6. e5 ? échoue, la dame e7 prend simplement le pion."),
                hint = t("Before pushing, check that the pawn can't be taken.", "Avant de pousser, vérifie que le pion ne peut pas être pris."),
            ),
        ),
    ),
    // The rook and the bishop
    Lesson(
        "w01-03",
        listOf(
            Show(
                fen = "8/1k6/8/8/3R4/8/6K1/8 w - - 0 1",
                text = t("The rook moves in straight lines, along files and ranks, as far as it likes. It can't jump over pieces.", "La tour se déplace en ligne droite, sur les colonnes et les rangées, aussi loin qu'elle veut. Elle ne saute pas."),
                arrows = listOf("d4d8", "d4d1", "d4a4", "d4h4"),
            ),
            Collect(
                fen = "8/8/8/7k/8/2K5/8/R7 w - - 0 1",
                prompt = t("Take all the stars with your rook in 3 moves.", "Prends toutes les étoiles avec ta tour en 3 coups."),
                targets = listOf("a7", "g7", "g2"),
                maxMoves = 3,
            ),
            Show(
                fen = "3k4/8/8/8/3B4/8/7K/8 w - - 0 1",
                text = t("The bishop moves diagonally, as far as it likes. It stays on squares of one color for the whole game.", "Le fou se déplace en diagonale, aussi loin qu'il veut. Il reste sur les cases d'une seule couleur toute la partie."),
                arrows = listOf("d4a7", "d4h8", "d4a1", "d4g1"),
            ),
            Collect(
                fen = "7k/8/8/8/8/8/6K1/2B5 w - - 0 1",
                prompt = t("Take all the stars with your bishop in 3 moves.", "Prends toutes les étoiles avec ton fou en 3 coups."),
                targets = listOf("g5", "d8", "a5"),
                maxMoves = 3,
            ),
            FindMove(
                fen = "6k1/5ppp/4p3/3n4/8/8/5PPP/b2R2K1 w - - 0 1",
                prompt = t("Your rook can take two pieces. Take the one nobody defends.", "Ta tour peut prendre deux pièces. Prends celle que personne ne défend."),
                line = listOf("d1a1"),
                explanation = t("Rxa1 wins a bishop for free. Rxd5 would lose the rook to exd5.", "Txa1 gagne un fou gratuitement. Txd5 perdrait la tour après exd5."),
                hint = t("The e6 pawn guards d5.", "Le pion e6 protège d5."),
            ),
            FindMove(
                fen = "7r/5p1p/2k5/8/8/8/1B3PPP/6K1 w - - 0 1",
                prompt = t("White to play: win the rook.", "Aux Blancs : gagne la tour."),
                line = listOf("b2h8"),
                explanation = t("Bxh8: the bishop crosses the whole board along the long diagonal.", "Fxh8 : le fou traverse tout l'échiquier sur la grande diagonale."),
                hint = t("Follow the diagonal from b2.", "Suis la diagonale depuis b2."),
            ),
            Collect(
                fen = "8/8/3k4/8/8/2K5/8/RB6 w - - 0 1",
                prompt = t("Take the 4 stars in 4 moves. Your rook and bishop must not block each other.", "Prends les 4 étoiles en 4 coups. Ta tour et ton fou ne doivent pas se gêner."),
                targets = listOf("e4", "g6", "g1", "g8"),
                maxMoves = 4,
            ),
            FindMove(
                fen = "8/5ppk/7p/n6b/8/8/5PPP/3R2K1 w - - 0 1",
                prompt = t("White to play: your rook is attacked. Move it and win a piece.", "Aux Blancs : ta tour est attaquée. Déplace-la et gagne une pièce."),
                line = listOf("d1d5", "h5g6", "d5a5"),
                explanation = t("Rd5! The rook escapes and attacks the knight and the bishop along the 5th rank. Black can save only one of them.", "Td5 ! La tour s'échappe et attaque le cavalier et le fou sur la 5e rangée. Les Noirs ne peuvent en sauver qu'un."),
                hint = t("The knight and the bishop stand on the same rank.", "Le cavalier et le fou sont sur la même rangée."),
            ),
            FindMove(
                fen = "4r3/p7/1p6/2p1k3/8/8/5PPP/R5K1 w - - 0 1",
                prompt = t("White to play: win the black rook.", "Aux Blancs : gagne la tour noire."),
                line = listOf("a1e1", "e5d5", "e1e8"),
                explanation = t("Re1+! The king must leave the e-file, and Rxe8 takes the rook that stood behind it. The check went through the king.", "Te1+ ! Le roi doit quitter la colonne e, et Txe8 prend la tour qui se tenait derrière lui. L'échec a traversé le roi."),
                hint = t("Check the king along the line of its rook.", "Fais échec au roi sur la ligne de sa tour."),
            ),
            FindMove(
                fen = "r7/5ppp/8/3k4/8/8/5PPP/3B2K1 w - - 0 1",
                prompt = t("White to play: you have two bishop checks. One of them wins the rook.", "Aux Blancs : tu as deux échecs de fou. L'un d'eux gagne la tour."),
                line = listOf("d1f3", "d5d4", "f3a8"),
                explanation = t("Bf3+! The a8 rook stands on the same diagonal, behind the king. The king steps aside, Bxa8. Bb3+ only aims at the f7 pawn.", "Ff3+ ! La tour a8 est sur la même diagonale, derrière le roi. Le roi s'écarte, Fxa8. Fb3+ ne vise que le pion f7."),
                hint = t("Which diagonal through the king also reaches a8?", "Quelle diagonale passant par le roi mène aussi en a8 ?"),
            ),
        ),
    ),
    // The queen, the king and the knight
    Lesson(
        "w01-04",
        listOf(
            Show(
                fen = "1k6/8/8/8/3Q4/8/7K/8 w - - 0 1",
                text = t("The queen moves like a rook and a bishop together: any straight line or diagonal, as far as she likes.", "La dame se déplace comme une tour et un fou réunis : toute ligne droite ou diagonale, aussi loin qu'elle veut."),
                arrows = listOf("d4d8", "d4d1", "d4a4", "d4h4", "d4a7", "d4h8", "d4a1", "d4g1"),
            ),
            Collect(
                fen = "8/8/8/8/8/8/1k6/3Q2K1 w - - 0 1",
                prompt = t("Take all the stars with your queen in 3 moves.", "Prends toutes les étoiles avec ta dame en 3 coups."),
                targets = listOf("h5", "a5", "d8"),
                maxMoves = 3,
            ),
            Show(
                fen = "8/8/1k6/8/4K3/8/8/8 w - - 0 1",
                text = t("The king moves one square in any direction. It may never step onto a square where it would be attacked.", "Le roi se déplace d'une case dans n'importe quelle direction. Il ne va jamais sur une case attaquée."),
                highlights = listOf("d5", "e5", "f5", "d4", "f4", "d3", "e3", "f3"),
            ),
            Collect(
                fen = "7k/8/8/5p2/3p4/8/2K5/8 w - - 0 1",
                prompt = t("Take both pawns with your king. Never step where a pawn attacks.", "Prends les deux pions avec ton roi. Ne va jamais où un pion attaque."),
                targets = listOf("d4", "f5"),
                maxMoves = 4,
            ),
            Show(
                fen = "8/8/1k6/8/3N4/8/8/6K1 w - - 0 1",
                text = t("The knight jumps in an L: two squares one way, then one to the side. It is the only piece that jumps over others.", "Le cavalier saute en L : deux cases dans un sens, puis une sur le côté. C'est la seule pièce qui saute par-dessus les autres."),
                arrows = listOf("d4b5", "d4c6", "d4e6", "d4f5", "d4f3", "d4e2", "d4c2", "d4b3"),
            ),
            Collect(
                fen = "k7/8/8/8/8/8/8/1N4K1 w - - 0 1",
                prompt = t("Take both stars with your knight in 3 moves.", "Prends les deux étoiles avec ton cavalier en 3 coups."),
                targets = listOf("e4", "f6"),
                maxMoves = 3,
            ),
            Collect(
                fen = "k7/8/8/8/8/8/8/N5K1 w - - 0 1",
                prompt = t("Bring your knight to the star in 4 moves.", "Amène ton cavalier sur l'étoile en 4 coups."),
                targets = listOf("e5"),
                maxMoves = 4,
            ),
            FindMove(
                fen = "6k1/5ppp/8/4q3/4P3/5N2/5PPP/6K1 w - - 0 1",
                prompt = t("White to play: win the queen.", "Aux Blancs : gagne la dame."),
                line = listOf("f3e5"),
                explanation = t("Nxe5: the knight jumps straight onto the queen.", "Cxe5 : le cavalier saute directement sur la dame."),
                hint = t("Which piece attacks e5?", "Quelle pièce attaque e5 ?"),
            ),
            Collect(
                fen = "4k3/8/8/8/8/8/8/6NK w - - 0 1",
                prompt = t("Take the 3 stars with your knight in 5 moves. Plan your route first!", "Prends les 3 étoiles avec ton cavalier en 5 coups. Prévois ta route !"),
                targets = listOf("c1", "d2", "c4"),
                maxMoves = 5,
            ),
            FindMove(
                fen = "r3k3/pp1b1ppp/8/1N6/8/4B3/PP3PPP/6K1 w - - 0 1",
                prompt = t("White to play: your knight is attacked. Save it and win the rook.", "Aux Blancs : ton cavalier est attaqué. Sauve-le et gagne la tour."),
                line = listOf("b5c7", "e8d8", "c7a8"),
                explanation = t("Nc7+! The knight checks the king and attacks the a8 rook at the same time. The king must move: Nxa8.", "Cc7+ ! Le cavalier fait échec au roi et attaque la tour a8 en même temps. Le roi doit bouger : Cxa8."),
                hint = t("Find a knight check that also hits a8.", "Trouve un échec de cavalier qui touche aussi a8."),
            ),
            FindMove(
                fen = "rnbqkb1r/ppp2ppp/4p3/6N1/8/2N5/PPP2PPP/R1BQ1RK1 w - - 0 1",
                prompt = t("White to play: win a rook with your queen and knight.", "Aux Blancs : gagne une tour avec ta dame et ton cavalier."),
                line = listOf("d1d8", "e8d8", "g5f7", "d8e8", "f7h8"),
                explanation = t("Qxd8+ Kxd8 brings the king to d8, then Nxf7+ attacks king and rook: Nxh8. Nxf7 first? Qxd1 Rxd1 Kxf7 and your knight is gone.", "Dxd8+ Rxd8 amène le roi en d8, puis Cxf7+ attaque roi et tour : Cxh8. Cxf7 d'abord ? Dxd1 Txd1 Rxf7 et ton cavalier est perdu."),
                hint = t("Trade queens first: where does the king land?", "Échange d'abord les dames : où le roi arrive-t-il ?"),
            ),
        ),
    ),
    // Check, checkmate and stalemate
    Lesson(
        "w01-06",
        listOf(
            Show(
                fen = "4k3/8/8/8/8/8/8/4R1K1 b - - 0 1",
                text = t("Check! The rook attacks the black king. Black must get out of check at once.", "Échec ! La tour attaque le roi noir. Les Noirs doivent parer l'échec tout de suite."),
                arrows = listOf("e1e8"),
                highlights = listOf("e8"),
            ),
            Show(
                fen = "2b1k3/8/8/8/8/3n4/8/4R1K1 b - - 0 1",
                text = t("Three ways out of check: move the king, block the line, or capture the attacker.", "Trois façons de parer un échec : bouger le roi, s'interposer, ou prendre la pièce qui attaque."),
                arrows = listOf("e8f7", "c8d7", "d3e1"),
            ),
            FindMove(
                fen = "r5k1/ppp2ppp/8/8/8/5n2/PPP2PPP/R5K1 w - - 0 1",
                prompt = t("You are in check. Find the best way out.", "Tu es en échec. Trouve la meilleure parade."),
                line = listOf("g2f3"),
                explanation = t("gxf3: capturing the knight ends the check and wins a piece.", "gxf3 : prendre le cavalier pare l'échec et gagne une pièce."),
                hint = t("Can you take the piece that gives check?", "Peux-tu prendre la pièce qui fait échec ?"),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/4B3/P5PP/r6K w - - 0 1",
                prompt = t("You are in check and your king can't move. Block it safely.", "Tu es en échec et ton roi ne peut pas bouger. Interpose-toi sans risque."),
                line = listOf("e3g1"),
                explanation = t("Bg1: your king guards that square. On c1, the bishop would be taken with mate.", "Fg1 : ton roi protège cette case. En c1, le fou serait pris avec mat."),
                hint = t("Block next to your king.", "Interpose-toi à côté de ton roi."),
            ),
            FindMove(
                fen = "6k1/5ppp/8/2b5/6n1/8/PPP3PP/R2Q2K1 w - - 0 1",
                prompt = t("You are in check. Move your king to the right square.", "Tu es en échec. Mets ton roi sur la bonne case."),
                line = listOf("g1f1"),
                explanation = t("Kf1 is safe. After Kh1?, Nf2+ would attack your king and queen together.", "Rf1 est sûr. Après Rh1 ?, Cf2+ attaquerait ton roi et ta dame à la fois."),
                hint = t("Look where the knight can jump.", "Regarde où le cavalier peut sauter."),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/8/2r2PPP/4R1K1 w - - 0 1",
                prompt = t("Checkmate in 1: check the king so it has no way out.", "Mat en 1 : fais échec au roi sans lui laisser de parade."),
                line = listOf("e1e8"),
                explanation = t("Re8#: the king is in check, its own pawns block it, nothing can block or capture. Checkmate ends the game.", "Te8# : le roi est en échec, ses pions le bloquent, rien ne peut s'interposer ni prendre. Le mat finit la partie."),
                hint = t("The black king is stuck behind its pawns.", "Le roi noir est coincé derrière ses pions."),
            ),
            FindMove(
                fen = "6k1/5p1p/5PpQ/8/8/8/5PPP/6K1 w - - 0 1",
                prompt = t("Checkmate in 1 with the queen.", "Mat en 1 avec la dame."),
                line = listOf("h6g7"),
                explanation = t("Qg7#: the f6 pawn protects the queen, so the king can't take her.", "Dg7# : le pion f6 protège la dame, le roi ne peut pas la prendre."),
                hint = t("Put the queen next to the king, where it is protected.", "Place la dame contre le roi, là où elle est protégée."),
            ),
            FindMove(
                fen = "1r4k1/p2q1ppp/1p6/2b5/4P3/2N5/PP4PP/2Q2RK1 w - - 0 1",
                prompt = t("In check! Block or move the king: only one way keeps all your pieces.", "Échec ! T'interposer ou bouger le roi : une seule parade garde tout."),
                line = listOf("g1h1"),
                explanation = t("Kh1! Blocking costs material: Rf2? Bxf2+ Kxf2 trades your rook for a bishop, Qe3? Bxe3+ gives your queen. The king move costs nothing.", "Rh1 ! S'interposer coûte du matériel : Tf2 ? Fxf2+ Rxf2 donne ta tour contre un fou, De3 ? Fxe3+ donne ta dame. Le coup de roi ne coûte rien."),
                hint = t("Count what each way out costs you.", "Compte ce que te coûte chaque parade."),
            ),
            FindMove(
                fen = "3q1rk1/pp4pp/8/6N1/8/3Q4/PP3PPP/6K1 w - - 0 1",
                prompt = t("White to play: you have four checks. Find the one that mates.", "Aux Blancs : tu as quatre échecs. Trouve celui qui mate."),
                line = listOf("d3h7"),
                explanation = t("Qxh7#: the g5 knight protects the queen and covers f7. Black has an answer to Qd5+, Qc4+ and Qb3+.", "Dxh7# : le cavalier g5 protège la dame et contrôle f7. Les Noirs peuvent parer Dd5+, Dc4+ ou Db3+."),
                hint = t("Your knight guards h7 and f7.", "Ton cavalier garde h7 et f7."),
            ),
            Show(
                fen = "7k/5K2/6Q1/8/8/8/8/8 b - - 0 1",
                text = t("Stalemate: Black has no legal move and is not in check. It is a draw, although White is a queen up! Before each move, make sure the other side can still move.", "Pat : les Noirs n'ont aucun coup légal et ne sont pas en échec. La partie est nulle, malgré la dame de plus ! Vérifie toujours que l'adversaire peut encore jouer."),
                highlights = listOf("h8", "g8", "g7", "h7"),
            ),
            FindMove(
                fen = "8/3Q4/2p2K1k/2P5/8/8/8/8 w - - 0 1",
                prompt = t("White to play: mate in 1. Careful, two queen moves are stalemate!", "Aux Blancs : mat en 1. Attention, deux coups de dame font pat !"),
                line = listOf("d7h3"),
                explanation = t("Qh3#: the queen checks along the h-file, your king covers g5, g6 and g7. Qf7? or Qf5? would take every square without check: stalemate.", "Dh3# : la dame fait échec sur la colonne h, ton roi contrôle g5, g6 et g7. Df7 ? ou Df5 ? prendraient toutes les cases sans échec : pat."),
                hint = t("The c6 pawn is stuck. The king's only squares are h5 and h7.", "Le pion c6 est bloqué. Le roi n'a que les cases h5 et h7."),
            ),
        ),
    ),
    // Castling, en passant, promotion
    Lesson(
        "w01-07",
        listOf(
            Show(
                fen = "r3k2r/pppq1ppp/2npbn2/2b1p3/2B1P3/2NPBN2/PPPQ1PPP/R3K2R w KQkq - 0 1",
                text = t("Castling: the king moves two squares toward a rook, and the rook jumps over it. O-O is kingside, O-O-O queenside.", "Le roque : le roi va de deux cases vers une tour, et la tour saute par-dessus. O-O : petit roque, O-O-O : grand roque."),
                arrows = listOf("e1g1", "h1f1", "e1c1", "a1d1"),
            ),
            FindMove(
                fen = "8/7p/6p1/8/8/3k2N1/BP3P2/R3K3 w Q - 0 1",
                prompt = t("White to play: checkmate in 1.", "Aux Blancs : mat en 1."),
                line = listOf("e1c1"),
                explanation = t("O-O-O#: the rook lands on d1 with check, and the king on c1 takes away c2.", "O-O-O# : la tour arrive en d1 avec échec, et le roi en c1 contrôle c2."),
                hint = t("Your king and rook can move in one go.", "Ton roi et ta tour peuvent bouger en un seul coup."),
            ),
            Show(
                fen = "r3k2r/8/8/8/2b5/8/8/R3K2R w KQkq - 0 1",
                text = t("No castling if the king or that rook has moved, out of check, or across an attacked square. Here f1 is attacked: no O-O.", "Pas de roque si le roi ou cette tour a bougé, si le roi est en échec, ou s'il traverse une case attaquée. Ici f1 l'est : pas de O-O."),
                arrows = listOf("c4f1"),
                highlights = listOf("f1"),
            ),
            Show(
                fen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
                text = t("Black's pawn just jumped from d7 to d5, next to your e5 pawn. Take it en passant, as if it had moved one square: exd6.", "Le pion noir vient de sauter de d7 à d5, à côté de ton pion e5. Prends-le en passant, comme s'il avait avancé d'une case : exd6."),
                arrows = listOf("e5d6"),
                highlights = listOf("d5"),
            ),
            FindMove(
                fen = "6k1/2n1n3/8/3pP3/8/8/PP3PPP/6K1 w - d6 0 1",
                prompt = t("Black just played d7-d5. Win a knight.", "Les Noirs viennent de jouer d7-d5. Gagne un cavalier."),
                line = listOf("e5d6", "c7d5", "d6e7"),
                explanation = t("exd6 en passant attacks both knights. Only possible right after d7-d5.", "exd6 en passant attaque les deux cavaliers. Possible seulement juste après d7-d5."),
                hint = t("Your e5 pawn can capture en passant.", "Ton pion e5 peut prendre en passant."),
            ),
            Show(
                fen = "4k3/1P6/8/8/8/8/8/4K3 w - - 0 1",
                text = t("A pawn that reaches the last rank becomes a queen, rook, bishop or knight: your choice. Almost always a queen.", "Un pion qui atteint la dernière rangée devient dame, tour, fou ou cavalier, au choix. Presque toujours une dame."),
                arrows = listOf("b7b8"),
                highlights = listOf("b8"),
            ),
            FindMove(
                fen = "7k/5P1p/6p1/8/8/2K5/8/r7 w - - 0 1",
                prompt = t("White to play: checkmate in 1.", "Aux Blancs : mat en 1."),
                line = listOf("f7f8q"),
                explanation = t("f8=Q#: the new queen checks along the rank and covers g7. A rook would not cover g7.", "f8=D# : la nouvelle dame fait échec sur la rangée et contrôle g7. Une tour ne contrôlerait pas g7."),
                hint = t("Promote your pawn.", "Fais promouvoir ton pion."),
            ),
            FindMove(
                fen = "8/2q1P1k1/8/8/8/8/6PP/6K1 w - - 0 1",
                prompt = t("Promote, and win the queen.", "Fais promouvoir ton pion et gagne la dame."),
                line = listOf("e7e8n", "g7f7", "e8c7"),
                explanation = t("e8=N+! The new knight checks the king and attacks the queen. A queen on e8 would win nothing.", "e8=C+ ! Le nouveau cavalier fait échec et attaque la dame. Une dame en e8 ne gagnerait rien."),
                hint = t("A knight on e8 would attack g7 and c7.", "Un cavalier en e8 attaquerait g7 et c7."),
            ),
            FindMove(
                fen = "8/8/8/7N/8/1nN1pkpP/P7/R3K2R w KQ - 0 1",
                prompt = t("White to play: mate in 1. On which side may you castle?", "Aux Blancs : mat en 1. De quel côté as-tu le droit de roquer ?"),
                line = listOf("e1g1"),
                explanation = t("O-O#: the rook checks from f1, the king on g1 covers f2 and g2. O-O-O is not allowed: the b3 knight attacks c1.", "O-O# : la tour fait échec depuis f1, le roi en g1 contrôle f2 et g2. O-O-O est interdit : le cavalier b3 attaque c1."),
                hint = t("The king may not land on an attacked square.", "Le roi ne peut pas arriver sur une case attaquée."),
            ),
            FindMove(
                fen = "7k/8/1p6/1Pp5/8/8/8/7K w - c6 0 1",
                prompt = t("Black just played c7-c5. White to play and win: now or never.", "Les Noirs viennent de jouer c7-c5. Aux Blancs de gagner : maintenant ou jamais."),
                line = listOf("b5c6"),
                explanation = t("bxc6 en passant! Otherwise the c-pawn runs to c1, your king is too far. Now your new pawn queens first. One move later it is too late.", "bxc6 en passant ! Sinon le pion c file en c1, ton roi est trop loin. Ton nouveau pion va à dame le premier. Un coup plus tard, c'est trop tard."),
                hint = t("Your b5 pawn is blocked, but it can still capture.", "Ton pion b5 est bloqué, mais il peut encore prendre."),
            ),
            FindMove(
                fen = "8/6P1/8/8/8/8/2K5/k7 w - - 0 1",
                prompt = t("White to play: promote and mate in 2. Watch out for stalemate!", "Aux Blancs : fais promouvoir ton pion et mate en 2. Gare au pat !"),
                line = listOf("g7g8r", "a1a2", "g8a8"),
                explanation = t("g8=R! A queen on g8 would also cover a2: stalemate. The rook leaves a2 free, the king goes there, and Ra8# follows.", "g8=T ! Une dame en g8 contrôlerait aussi a2 : pat. La tour laisse a2 libre, le roi y va, et Ta8# suit."),
                hint = t("Which squares would a queen on g8 take from the king?", "Quelles cases une dame en g8 prendrait-elle au roi ?"),
            ),
        ),
    ),
    // What the pieces are worth
    Lesson(
        "w01-09",
        listOf(
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t("Pawn 1, knight 3, bishop 3, rook 5, queen 9. The king has no price: lose it and you lose the game.", "Pion 1, cavalier 3, fou 3, tour 5, dame 9. Le roi n'a pas de prix : le perdre, c'est perdre la partie."),
                highlights = listOf("a2", "b1", "c1", "a1", "d1"),
            ),
            FindMove(
                fen = "6k1/3r1ppp/2n5/4N3/8/8/5PPP/6K1 w - - 0 1",
                prompt = t("Your knight can take a rook or a knight. Take the right one.", "Ton cavalier peut prendre une tour ou un cavalier. Prends le bon."),
                line = listOf("e5d7"),
                explanation = t("Nxd7 wins a rook: 5 points instead of 3.", "Cxd7 gagne une tour : 5 points au lieu de 3."),
                hint = t("Which piece is worth more?", "Quelle pièce vaut le plus ?"),
            ),
            FindMove(
                fen = "6k1/2p2ppp/3r4/7n/8/7P/5PP1/3Q2K1 w - - 0 1",
                prompt = t("Your queen can take a rook or a knight. Which one?", "Ta dame peut prendre une tour ou un cavalier. Laquelle ?"),
                line = listOf("d1h5"),
                explanation = t("Qxh5 wins a free knight. Qxd6? cxd6 gives your 9 for their 5.", "Dxh5 gagne un cavalier gratuit. Dxd6 ? cxd6 donne ton 9 contre leur 5."),
                hint = t("Is the rook defended?", "La tour est-elle défendue ?"),
            ),
            FindMove(
                fen = "r4rk1/5ppp/8/8/8/5B2/P4PPP/3R2K1 w - - 0 1",
                prompt = t("Win material, even if your piece is taken back.", "Gagne du matériel, même si ta pièce est reprise."),
                line = listOf("f3a8"),
                explanation = t("Bxa8 Rxa8: you give a bishop (3) for a rook (5). You are 2 points up.", "Fxa8 Txa8 : tu donnes un fou (3) contre une tour (5). Tu gagnes 2 points."),
                hint = t("Look along the long diagonal.", "Regarde la grande diagonale."),
            ),
            FindMove(
                fen = "r5k1/5ppp/4p3/3n4/4P3/8/5PPP/3Q2K1 w - - 0 1",
                prompt = t("Take the knight with the right piece.", "Prends le cavalier avec la bonne pièce."),
                line = listOf("e4d5"),
                explanation = t("exd5: take with your cheapest piece. Qxd5? exd5 would give the queen for a knight.", "exd5 : prends avec ta pièce la moins chère. Dxd5 ? exd5 donnerait la dame contre un cavalier."),
                hint = t("The e6 pawn guards d5.", "Le pion e6 protège d5."),
            ),
            FindMove(
                fen = "3r4/p1k2ppp/1p6/3n4/8/8/3R1PPP/3R2K1 w - - 0 1",
                prompt = t("Count attackers and defenders on d5, then win the knight.", "Compte attaquants et défenseurs sur d5, puis gagne le cavalier."),
                line = listOf("d2d5", "d8d5", "d1d5"),
                explanation = t("Two attackers against one defender: after the trades on d5, you are a knight up.", "Deux attaquants contre un défenseur : après les échanges en d5, tu as un cavalier de plus."),
                hint = t("Your two rooks both aim at d5.", "Tes deux tours visent d5."),
            ),
            FindMove(
                fen = "2r2k2/ppp1rppp/5b2/3N4/8/1B6/PPP2PPP/3R2K1 w - - 0 1",
                prompt = t("White to play: your knight can take a rook or a bishop. Both are defended.", "Aux Blancs : ton cavalier peut prendre une tour ou un fou. Les deux sont défendus."),
                line = listOf("d5e7"),
                explanation = t("Nxe7: you give a knight (3) for a rook (5), 2 points up. This is called winning the exchange. Nxf6 gxf6 is only an even swap.", "Cxe7 : tu donnes un cavalier (3) contre une tour (5), 2 points de gagnés. C'est le gain de la qualité. Cxf6 gxf6 n'est qu'un échange égal."),
                hint = t("Compare what you give with what you get.", "Compare ce que tu donnes et ce que tu reçois."),
            ),
            FindMove(
                fen = "2b2rk1/pp3ppp/2pb4/8/6n1/8/PPP2PPP/3Q1RK1 w - - 0 1",
                prompt = t("White to play: your queen can take a bishop or a knight. Count the defenders.", "Aux Blancs : ta dame peut prendre un fou ou un cavalier. Compte les défenseurs."),
                line = listOf("d1d6"),
                explanation = t("Qxd6 wins a free bishop. Qxg4? Bxg4: the c8 bishop guards g4 from the other side of the board, and you lose your queen.", "Dxd6 gagne un fou gratuit. Dxg4 ? Fxg4 : le fou c8 garde g4 depuis l'autre bout de l'échiquier, et tu perds ta dame."),
                hint = t("Follow the diagonal from c8.", "Suis la diagonale depuis c8."),
            ),
            FindMove(
                fen = "6rk/5ppp/8/q5N1/8/8/1P3PPP/R5K1 w - - 0 1",
                prompt = t("White to play: the black queen hangs. Is there something better?", "Aux Blancs : la dame noire est en prise. Y a-t-il mieux ?"),
                line = listOf("g5f7"),
                explanation = t("Nxf7#! The king is walled in by its own pieces. The king has no price: mate beats any material, even a free queen.", "Cxf7# ! Le roi est emmuré par ses propres pièces. Le roi n'a pas de prix : le mat vaut plus que tout, même une dame gratuite."),
                hint = t("Look at the black king and the squares around it.", "Regarde le roi noir et les cases autour de lui."),
            ),
            FindMove(
                fen = "2kr4/ppp2ppp/6n1/8/8/4B2P/PPP3P1/5RK1 w - - 0 1",
                prompt = t("White to play: win a pawn. Careful, one of them is poisoned.", "Aux Blancs : gagne un pion. Attention, l'un d'eux est empoisonné."),
                line = listOf("f1f7"),
                explanation = t("Rxf7 wins a pawn safely. Bxa7? b6! locks the bishop in: b8 and b6 are guarded, and Kb7 wins it. A pawn for a bishop is a bad deal.", "Txf7 gagne un pion sans risque. Fxa7 ? b6 ! enferme le fou : b8 et b6 sont gardées, et Rb7 le gagne. Un pion contre un fou, mauvaise affaire."),
                hint = t("Before you take, check that your piece can get back out.", "Avant de prendre, vérifie que ta pièce pourra ressortir."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
