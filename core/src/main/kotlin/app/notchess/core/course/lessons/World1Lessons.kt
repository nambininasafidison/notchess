package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.Collect
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 1: the basics (move, capture, checkmate). */
internal val world1Lessons: List<Lesson> = listOf(
    // w01-01: The board and the pieces
    Lesson(
        "w01-01",
        listOf(
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t(
                    "The board has 64 squares. White starts at the bottom, Black at the top, and White always moves first.",
                    "L'échiquier a 64 cases. Les Blancs sont en bas, les Noirs en haut, et les Blancs jouent toujours en premier.",
                ),
                highlights = listOf("h1"),
            ),
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t(
                    "Rooks in the corners, then knights, then bishops. The queen stands on her own color (d1), the king next to her (e1).",
                    "Les tours dans les coins, puis les cavaliers, puis les fous. La dame est sur sa couleur (d1), le roi à côté d'elle (e1).",
                ),
                highlights = listOf("d1", "e1"),
            ),
            Show(
                fen = "4k3/8/8/8/8/8/8/4K3 w - - 0 1",
                text = t(
                    "Files go from a to h, ranks from 1 to 8. A square is named by both: this one is e4.",
                    "Les colonnes vont de a à h, les rangées de 1 à 8. Une case porte les deux : celle-ci est e4.",
                ),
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
                prompt = t(
                    "To capture, move onto an enemy piece. Take both black pieces.",
                    "Pour prendre, va sur la case d'une pièce adverse. Prends les deux pièces noires.",
                ),
                targets = listOf("a5", "e5"),
                maxMoves = 2,
            ),
            FindMove(
                fen = "6k1/5ppp/8/3q4/8/8/5PPP/3R2K1 w - - 0 1",
                prompt = t("White to play: capture the black queen.", "Aux Blancs : prends la dame noire."),
                line = listOf("d1d5"),
                explanation = t(
                    "Rxd5: the rook lands on the queen's square and the queen leaves the board.",
                    "Txd5 : la tour arrive sur la case de la dame, et la dame quitte l'échiquier.",
                ),
                hint = t("Your rook moves along the d-file.", "Ta tour se déplace sur la colonne d."),
            ),
        ),
    ),
    // w01-02: The pawn
    Lesson(
        "w01-02",
        listOf(
            Show(
                fen = "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1",
                text = t(
                    "A pawn moves straight ahead, one square at a time. On its very first move, it may jump two squares.",
                    "Le pion avance tout droit, d'une case à la fois. À son tout premier coup, il peut avancer de deux cases.",
                ),
                arrows = listOf("e2e3", "e2e4"),
            ),
            Show(
                fen = "4k3/8/8/3ppp2/4P3/8/8/4K3 w - - 0 1",
                text = t(
                    "A pawn captures one square diagonally forward. It can't capture straight ahead: the pawn on e5 blocks it.",
                    "Le pion prend en diagonale, une case vers l'avant. Il ne prend jamais tout droit : le pion e5 le bloque.",
                ),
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
                prompt = t(
                    "Capture diagonally: take both stars with your pawn.",
                    "Prends en diagonale : attrape les deux étoiles avec ton pion.",
                ),
                targets = listOf("e5", "f6"),
                maxMoves = 2,
            ),
            FindMove(
                fen = "6k1/6pp/8/3n1p2/4P3/8/5PPP/6K1 w - - 0 1",
                prompt = t(
                    "Your pawn can take two things. Take the better one.",
                    "Ton pion peut prendre deux choses. Prends la meilleure.",
                ),
                line = listOf("e4d5"),
                explanation = t(
                    "exd5 wins a knight. Taking the f5 pawn would only win a pawn.",
                    "exd5 gagne un cavalier. Prendre le pion f5 ne gagnerait qu'un pion.",
                ),
                hint = t("A knight is worth more than a pawn.", "Un cavalier vaut plus qu'un pion."),
            ),
            FindMove(
                fen = "r5k1/p4ppp/3n1n2/8/3PP3/8/PB3PPP/2R3K1 w - - 0 1",
                prompt = t("Push a pawn to attack both knights.", "Pousse un pion pour attaquer les deux cavaliers."),
                line = listOf("e4e5", "d6e8", "e5f6"),
                explanation = t(
                    "e5 attacks d6 and f6 at once. Black saves one knight, you take the other.",
                    "e5 attaque d6 et f6 à la fois. Les Noirs sauvent un cavalier, tu prends l'autre.",
                ),
                hint = t("A pawn on e5 would attack d6 and f6.", "Un pion en e5 attaquerait d6 et f6."),
            ),
        ),
    ),
    // w01-03: The rook and the bishop
    Lesson(
        "w01-03",
        listOf(
            Show(
                fen = "8/1k6/8/8/3R4/8/6K1/8 w - - 0 1",
                text = t(
                    "The rook moves in straight lines, along files and ranks, as far as it likes. It can't jump over pieces.",
                    "La tour se déplace en ligne droite, sur les colonnes et les rangées, aussi loin qu'elle veut. Elle ne saute pas.",
                ),
                arrows = listOf("d4d8", "d4d1", "d4a4", "d4h4"),
            ),
            Collect(
                fen = "8/8/8/7k/8/2K5/8/R7 w - - 0 1",
                prompt = t(
                    "Take all the stars with your rook in 3 moves.",
                    "Prends toutes les étoiles avec ta tour en 3 coups.",
                ),
                targets = listOf("a7", "g7", "g2"),
                maxMoves = 3,
            ),
            Show(
                fen = "3k4/8/8/8/3B4/8/7K/8 w - - 0 1",
                text = t(
                    "The bishop moves diagonally, as far as it likes. It stays on squares of one color for the whole game.",
                    "Le fou se déplace en diagonale, aussi loin qu'il veut. Il reste sur les cases d'une seule couleur toute la partie.",
                ),
                arrows = listOf("d4a7", "d4h8", "d4a1", "d4g1"),
            ),
            Collect(
                fen = "7k/8/8/8/8/8/6K1/2B5 w - - 0 1",
                prompt = t(
                    "Take all the stars with your bishop in 3 moves.",
                    "Prends toutes les étoiles avec ton fou en 3 coups.",
                ),
                targets = listOf("g5", "d8", "a5"),
                maxMoves = 3,
            ),
            FindMove(
                fen = "6k1/5ppp/4p3/3n4/8/8/5PPP/b2R2K1 w - - 0 1",
                prompt = t(
                    "Your rook can take two pieces. Take the one nobody defends.",
                    "Ta tour peut prendre deux pièces. Prends celle que personne ne défend.",
                ),
                line = listOf("d1a1"),
                explanation = t(
                    "Rxa1 wins a bishop for free. Rxd5 would lose the rook to exd5.",
                    "Txa1 gagne un fou gratuitement. Txd5 perdrait la tour après exd5.",
                ),
                hint = t("The e6 pawn guards d5.", "Le pion e6 protège d5."),
            ),
            FindMove(
                fen = "7r/5p1p/2k5/8/8/8/1B3PPP/6K1 w - - 0 1",
                prompt = t("White to play: win the rook.", "Aux Blancs : gagne la tour."),
                line = listOf("b2h8"),
                explanation = t(
                    "Bxh8: the bishop crosses the whole board along the long diagonal.",
                    "Fxh8 : le fou traverse tout l'échiquier sur la grande diagonale.",
                ),
                hint = t("Follow the diagonal from b2.", "Suis la diagonale depuis b2."),
            ),
        ),
    ),
    // w01-04: The queen, the king and the knight
    Lesson(
        "w01-04",
        listOf(
            Show(
                fen = "1k6/8/8/8/3Q4/8/7K/8 w - - 0 1",
                text = t(
                    "The queen moves like a rook and a bishop together: any straight line or diagonal, as far as she likes.",
                    "La dame se déplace comme une tour et un fou réunis : toute ligne droite ou diagonale, aussi loin qu'elle veut.",
                ),
                arrows = listOf("d4d8", "d4d1", "d4a4", "d4h4", "d4a7", "d4h8", "d4a1", "d4g1"),
            ),
            Collect(
                fen = "8/8/8/8/8/8/1k6/3Q2K1 w - - 0 1",
                prompt = t(
                    "Take all the stars with your queen in 3 moves.",
                    "Prends toutes les étoiles avec ta dame en 3 coups.",
                ),
                targets = listOf("h5", "a5", "d8"),
                maxMoves = 3,
            ),
            Show(
                fen = "8/8/1k6/8/4K3/8/8/8 w - - 0 1",
                text = t(
                    "The king moves one square in any direction. It may never step onto a square where it would be attacked.",
                    "Le roi se déplace d'une case dans n'importe quelle direction. Il ne va jamais sur une case attaquée.",
                ),
                highlights = listOf("d5", "e5", "f5", "d4", "f4", "d3", "e3", "f3"),
            ),
            Collect(
                fen = "7k/8/8/5p2/3p4/8/2K5/8 w - - 0 1",
                prompt = t(
                    "Take both pawns with your king. Never step where a pawn attacks.",
                    "Prends les deux pions avec ton roi. Ne va jamais où un pion attaque.",
                ),
                targets = listOf("d4", "f5"),
                maxMoves = 4,
            ),
            Show(
                fen = "8/8/1k6/8/3N4/8/8/6K1 w - - 0 1",
                text = t(
                    "The knight jumps in an L: two squares one way, then one to the side. It is the only piece that jumps over others.",
                    "Le cavalier saute en L : deux cases dans un sens, puis une sur le côté. C'est la seule pièce qui saute par-dessus les autres.",
                ),
                arrows = listOf("d4b5", "d4c6", "d4e6", "d4f5", "d4f3", "d4e2", "d4c2", "d4b3"),
            ),
            Collect(
                fen = "k7/8/8/8/8/8/8/1N4K1 w - - 0 1",
                prompt = t(
                    "Take both stars with your knight in 3 moves.",
                    "Prends les deux étoiles avec ton cavalier en 3 coups.",
                ),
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
                explanation = t(
                    "Nxe5: the knight jumps straight onto the queen.",
                    "Cxe5 : le cavalier saute directement sur la dame.",
                ),
                hint = t("Which piece attacks e5?", "Quelle pièce attaque e5 ?"),
            ),
        ),
    ),
    // w01-06: Check, and how to escape it
    Lesson(
        "w01-06",
        listOf(
            Show(
                fen = "4k3/8/8/8/8/8/8/4R1K1 b - - 0 1",
                text = t(
                    "Check! The rook attacks the black king. Black must get out of check at once.",
                    "Échec ! La tour attaque le roi noir. Les Noirs doivent parer l'échec tout de suite.",
                ),
                arrows = listOf("e1e8"),
                highlights = listOf("e8"),
            ),
            Show(
                fen = "2b1k3/8/8/8/8/3n4/8/4R1K1 b - - 0 1",
                text = t(
                    "Three ways out of check: move the king, block the line, or capture the attacker.",
                    "Trois façons de parer un échec : bouger le roi, s'interposer, ou prendre la pièce qui attaque.",
                ),
                arrows = listOf("e8f7", "c8d7", "d3e1"),
            ),
            FindMove(
                fen = "r5k1/ppp2ppp/8/8/8/5n2/PPP2PPP/R5K1 w - - 0 1",
                prompt = t("You are in check. Find the best way out.", "Tu es en échec. Trouve la meilleure parade."),
                line = listOf("g2f3"),
                explanation = t(
                    "gxf3: capturing the knight ends the check and wins a piece.",
                    "gxf3 : prendre le cavalier pare l'échec et gagne une pièce.",
                ),
                hint = t("Can you take the piece that gives check?", "Peux-tu prendre la pièce qui fait échec ?"),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/4B3/P5PP/r6K w - - 0 1",
                prompt = t(
                    "You are in check and your king can't move. Block it safely.",
                    "Tu es en échec et ton roi ne peut pas bouger. Interpose-toi sans risque.",
                ),
                line = listOf("e3g1"),
                explanation = t(
                    "Bg1: your king guards that square. On c1, the bishop would be taken with mate.",
                    "Fg1 : ton roi protège cette case. En c1, le fou serait pris avec mat.",
                ),
                hint = t("Block next to your king.", "Interpose-toi à côté de ton roi."),
            ),
            FindMove(
                fen = "6k1/5ppp/8/2b5/6n1/8/PPP3PP/R2Q2K1 w - - 0 1",
                prompt = t(
                    "You are in check. Move your king to the right square.",
                    "Tu es en échec. Mets ton roi sur la bonne case.",
                ),
                line = listOf("g1f1"),
                explanation = t(
                    "Kf1 is safe. After Kh1?, Nf2+ would attack your king and queen together.",
                    "Rf1 est sûr. Après Rh1 ?, Cf2+ attaquerait ton roi et ta dame à la fois.",
                ),
                hint = t("Look where the knight can jump.", "Regarde où le cavalier peut sauter."),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/8/2r2PPP/4R1K1 w - - 0 1",
                prompt = t(
                    "Checkmate in 1: check the king so it has no way out.",
                    "Mat en 1 : fais échec au roi sans lui laisser de parade.",
                ),
                line = listOf("e1e8"),
                explanation = t(
                    "Re8#: the king is in check, its own pawns block it, nothing can block or capture. Checkmate ends the game.",
                    "Te8# : le roi est en échec, ses pions le bloquent, rien ne peut s'interposer ni prendre. Le mat finit la partie.",
                ),
                hint = t("The black king is stuck behind its pawns.", "Le roi noir est coincé derrière ses pions."),
            ),
            FindMove(
                fen = "6k1/5p1p/5PpQ/8/8/8/5PPP/6K1 w - - 0 1",
                prompt = t("Checkmate in 1 with the queen.", "Mat en 1 avec la dame."),
                line = listOf("h6g7"),
                explanation = t(
                    "Qg7#: the f6 pawn protects the queen, so the king can't take her.",
                    "Dg7# : le pion f6 protège la dame, le roi ne peut pas la prendre.",
                ),
                hint = t(
                    "Put the queen next to the king, where it is protected.",
                    "Place la dame contre le roi, là où elle est protégée.",
                ),
            ),
        ),
    ),
    // w01-07: Castling, en passant, promotion
    Lesson(
        "w01-07",
        listOf(
            Show(
                fen = "r3k2r/pppq1ppp/2npbn2/2b1p3/2B1P3/2NPBN2/PPPQ1PPP/R3K2R w KQkq - 0 1",
                text = t(
                    "Castling: the king moves two squares toward a rook, and the rook jumps over it. O-O is kingside, O-O-O queenside.",
                    "Le roque : le roi va de deux cases vers une tour, et la tour saute par-dessus. O-O : petit roque, O-O-O : grand roque.",
                ),
                arrows = listOf("e1g1", "h1f1", "e1c1", "a1d1"),
            ),
            FindMove(
                fen = "8/7p/6p1/8/8/3k2N1/BP3P2/R3K3 w Q - 0 1",
                prompt = t("White to play: checkmate in 1.", "Aux Blancs : mat en 1."),
                line = listOf("e1c1"),
                explanation = t(
                    "O-O-O#: the rook lands on d1 with check, and the king on c1 takes away c2.",
                    "O-O-O# : la tour arrive en d1 avec échec, et le roi en c1 contrôle c2.",
                ),
                hint = t(
                    "Your king and rook can move in one go.",
                    "Ton roi et ta tour peuvent bouger en un seul coup.",
                ),
            ),
            Show(
                fen = "r3k2r/8/8/8/2b5/8/8/R3K2R w KQkq - 0 1",
                text = t(
                    "No castling if the king or that rook has moved, out of check, or across an attacked square. Here f1 is attacked: no O-O.",
                    "Pas de roque si le roi ou cette tour a bougé, si le roi est en échec, ou s'il traverse une case attaquée. Ici f1 l'est : pas de O-O.",
                ),
                arrows = listOf("c4f1"),
                highlights = listOf("f1"),
            ),
            Show(
                fen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
                text = t(
                    "Black's pawn just jumped from d7 to d5, next to your e5 pawn. Take it en passant, as if it had moved one square: exd6.",
                    "Le pion noir vient de sauter de d7 à d5, à côté de ton pion e5. Prends-le en passant, comme s'il avait avancé d'une case : exd6.",
                ),
                arrows = listOf("e5d6"),
                highlights = listOf("d5"),
            ),
            FindMove(
                fen = "6k1/2n1n3/8/3pP3/8/8/PP3PPP/6K1 w - d6 0 1",
                prompt = t(
                    "Black just played d7-d5. Win a knight.",
                    "Les Noirs viennent de jouer d7-d5. Gagne un cavalier.",
                ),
                line = listOf("e5d6", "c7d5", "d6e7"),
                explanation = t(
                    "exd6 en passant attacks both knights. Only possible right after d7-d5.",
                    "exd6 en passant attaque les deux cavaliers. Possible seulement juste après d7-d5.",
                ),
                hint = t("Your e5 pawn can capture en passant.", "Ton pion e5 peut prendre en passant."),
            ),
            Show(
                fen = "4k3/1P6/8/8/8/8/8/4K3 w - - 0 1",
                text = t(
                    "A pawn that reaches the last rank becomes a queen, rook, bishop or knight: your choice. Almost always a queen.",
                    "Un pion qui atteint la dernière rangée devient dame, tour, fou ou cavalier, au choix. Presque toujours une dame.",
                ),
                arrows = listOf("b7b8"),
                highlights = listOf("b8"),
            ),
            FindMove(
                fen = "7k/5P1p/6p1/8/8/2K5/8/r7 w - - 0 1",
                prompt = t("White to play: checkmate in 1.", "Aux Blancs : mat en 1."),
                line = listOf("f7f8q"),
                explanation = t(
                    "f8=Q#: the new queen checks along the rank and covers g7. A rook would not cover g7.",
                    "f8=D# : la nouvelle dame fait échec sur la rangée et contrôle g7. Une tour ne contrôlerait pas g7.",
                ),
                hint = t("Promote your pawn.", "Fais promouvoir ton pion."),
            ),
            FindMove(
                fen = "8/2q1P1k1/8/8/8/8/6PP/6K1 w - - 0 1",
                prompt = t("Promote, and win the queen.", "Fais promouvoir ton pion et gagne la dame."),
                line = listOf("e7e8n", "g7f7", "e8c7"),
                explanation = t(
                    "e8=N+! The new knight checks the king and attacks the queen. A queen on e8 would win nothing.",
                    "e8=C+ ! Le nouveau cavalier fait échec et attaque la dame. Une dame en e8 ne gagnerait rien.",
                ),
                hint = t("A knight on e8 would attack g7 and c7.", "Un cavalier en e8 attaquerait g7 et c7."),
            ),
        ),
    ),
    // w01-09: What the pieces are worth
    Lesson(
        "w01-09",
        listOf(
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t(
                    "Pawn 1, knight 3, bishop 3, rook 5, queen 9. The king has no price: lose it and you lose the game.",
                    "Pion 1, cavalier 3, fou 3, tour 5, dame 9. Le roi n'a pas de prix : le perdre, c'est perdre la partie.",
                ),
                highlights = listOf("a2", "b1", "c1", "a1", "d1"),
            ),
            FindMove(
                fen = "6k1/3r1ppp/2n5/4N3/8/8/5PPP/6K1 w - - 0 1",
                prompt = t(
                    "Your knight can take a rook or a knight. Take the right one.",
                    "Ton cavalier peut prendre une tour ou un cavalier. Prends le bon.",
                ),
                line = listOf("e5d7"),
                explanation = t(
                    "Nxd7 wins a rook: 5 points instead of 3.",
                    "Cxd7 gagne une tour : 5 points au lieu de 3.",
                ),
                hint = t("Which piece is worth more?", "Quelle pièce vaut le plus ?"),
            ),
            FindMove(
                fen = "6k1/2p2ppp/3r4/7n/8/7P/5PP1/3Q2K1 w - - 0 1",
                prompt = t(
                    "Your queen can take a rook or a knight. Which one?",
                    "Ta dame peut prendre une tour ou un cavalier. Laquelle ?",
                ),
                line = listOf("d1h5"),
                explanation = t(
                    "Qxh5 wins a free knight. Qxd6? cxd6 gives your 9 for their 5.",
                    "Dxh5 gagne un cavalier gratuit. Dxd6 ? cxd6 donne ton 9 contre leur 5.",
                ),
                hint = t("Is the rook defended?", "La tour est-elle défendue ?"),
            ),
            FindMove(
                fen = "r4rk1/5ppp/8/8/8/5B2/P4PPP/3R2K1 w - - 0 1",
                prompt = t(
                    "Win material, even if your piece is taken back.",
                    "Gagne du matériel, même si ta pièce est reprise.",
                ),
                line = listOf("f3a8"),
                explanation = t(
                    "Bxa8 Rxa8: you give a bishop (3) for a rook (5). You are 2 points up.",
                    "Fxa8 Txa8 : tu donnes un fou (3) contre une tour (5). Tu gagnes 2 points.",
                ),
                hint = t("Look along the long diagonal.", "Regarde la grande diagonale."),
            ),
            FindMove(
                fen = "r5k1/5ppp/4p3/3n4/4P3/8/5PPP/3Q2K1 w - - 0 1",
                prompt = t("Take the knight with the right piece.", "Prends le cavalier avec la bonne pièce."),
                line = listOf("e4d5"),
                explanation = t(
                    "exd5: take with your cheapest piece. Qxd5? exd5 would give the queen for a knight.",
                    "exd5 : prends avec ta pièce la moins chère. Dxd5 ? exd5 donnerait la dame contre un cavalier.",
                ),
                hint = t("The e6 pawn guards d5.", "Le pion e6 protège d5."),
            ),
            FindMove(
                fen = "3r4/p1k2ppp/1p6/3n4/8/8/3R1PPP/3R2K1 w - - 0 1",
                prompt = t(
                    "Count attackers and defenders on d5, then win the knight.",
                    "Compte attaquants et défenseurs sur d5, puis gagne le cavalier.",
                ),
                line = listOf("d2d5", "d8d5", "d1d5"),
                explanation = t(
                    "Two attackers against one defender: after the trades on d5, you are a knight up.",
                    "Deux attaquants contre un défenseur : après les échanges en d5, tu as un cavalier de plus.",
                ),
                hint = t("Your two rooks both aim at d5.", "Tes deux tours visent d5."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
