package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 3: the basic tactics (double attack, fork, pin, skewer, discovered attack, removing and overloading defenders). */
internal val world3Lessons: List<Lesson> = listOf(
    // w03-01: The double attack
    Lesson(
        "w03-01",
        listOf(
            Show(
                fen = "r5k1/5ppp/8/3Q3n/8/7P/5PPK/8 b - - 0 1",
                text = t(
                    "Double attack: one move, two threats. The queen on d5 hits the rook and the knight. Black can save only one of them.",
                    "Attaque double : un coup, deux menaces. La dame d5 attaque la tour et le cavalier. Les Noirs ne peuvent en sauver qu'un.",
                ),
                arrows = listOf("d5a8", "d5h5"),
            ),
            FindMove(
                fen = "rn2k2r/ppp2ppp/8/8/7b/2P2P2/PP4PP/R2Q2K1 w kq - 0 1",
                prompt = t("Win a piece with a double attack.", "Gagne une pièce avec une attaque double."),
                line = listOf("d1a4", "b8c6", "a4h4"),
                explanation = t(
                    "Qa4+ checks the king and attacks the bishop on h4. Black must answer the check, then Qxh4.",
                    "Da4+ fait échec et attaque le fou h4. Les Noirs doivent parer l'échec, puis Dxh4.",
                ),
                hint = t("Find a queen check that also hits h4.", "Trouve un échec de la dame qui vise aussi h4."),
            ),
            FindMove(
                fen = "8/r4pkp/4b1p1/8/8/8/5PPP/3Q2K1 w - - 0 1",
                prompt = t("Win the rook with a double attack.", "Gagne la tour avec une attaque double."),
                line = listOf("d1d4"),
                explanation = t(
                    "Qd4+ checks the king on g7 and attacks the rook on a7. After the check, Qxa7.",
                    "Dd4+ fait échec au roi g7 et attaque la tour a7. Après l'échec, Dxa7.",
                ),
                hint = t("Look for a check on the long diagonal.", "Cherche un échec sur la grande diagonale."),
            ),
            FindMove(
                fen = "r2b1r1k/5ppp/p7/8/8/3B4/PP2QPPP/6K1 w - - 0 1",
                prompt = t("Threaten mate and a rook at the same time.", "Menace le mat et une tour en même temps."),
                line = listOf("e2e4", "g7g6", "e4a8"),
                explanation = t(
                    "Qe4 threatens Qxh7# and Qxa8. g6 stops the mate, but the rook on a8 falls.",
                    "De4 menace Dxh7# et Dxa8. g6 arrête le mat, mais la tour a8 tombe.",
                ),
                hint = t(
                    "The queen and the bishop can aim at h7 together.",
                    "La dame et le fou peuvent viser h7 ensemble.",
                ),
            ),
            FindMove(
                fen = "8/1b3k1p/p5p1/4p3/8/8/5PPP/3R2K1 w - - 0 1",
                prompt = t("Win the bishop.", "Gagne le fou."),
                line = listOf("d1d7"),
                explanation = t(
                    "Rd7+ checks the king and attacks the bishop on b7. The king moves, then Rxb7.",
                    "Td7+ fait échec et attaque le fou b7. Le roi bouge, puis Txb7.",
                ),
                hint = t("A rook check on the 7th rank.", "Un échec de la tour sur la 7e rangée."),
            ),
            FindMove(
                fen = "r2q1rk1/ppp2ppp/3b1n2/8/3PP3/2P5/1P3PP1/RNBQ1RK1 w - - 0 1",
                prompt = t(
                    "A pawn can attack two pieces. Win one.",
                    "Un pion peut attaquer deux pièces. Gagnes-en une.",
                ),
                line = listOf("e4e5", "d6e5", "d4e5"),
                explanation = t(
                    "e5 attacks the bishop and the knight. After Bxe5 dxe5, the knight is attacked again: Black loses a piece.",
                    "e5 attaque le fou et le cavalier. Après Fxe5 dxe5, le cavalier est encore attaqué : les Noirs perdent une pièce.",
                ),
                hint = t("Push a pawn.", "Avance un pion."),
            ),
            FindMove(
                fen = "2r1r1k1/5ppp/3P4/8/8/1B6/5PPP/3R2K1 w - - 0 1",
                prompt = t("White to play: win a rook.", "Aux Blancs : gagne une tour."),
                line = listOf("d6d7"),
                explanation = t(
                    "d7 attacks the rooks on c8 and e8, and the rook on d1 protects the pawn. Black can't save both.",
                    "d7 attaque les tours c8 et e8, et la tour d1 protège le pion. Les Noirs ne peuvent pas sauver les deux.",
                ),
                hint = t("Your passed pawn can do it.", "Ton pion passé peut le faire."),
            ),
        ),
    ),
    // w03-02: The fork
    Lesson(
        "w03-02",
        listOf(
            Show(
                fen = "r3k3/2N2ppp/8/8/8/8/5PPP/6K1 b - - 0 1",
                text = t(
                    "A fork: one piece attacks two at once. The knight on c7 checks the king and attacks the rook. The king moves, then Nxa8.",
                    "Une fourchette : une pièce en attaque deux à la fois. Le cavalier c7 fait échec au roi et attaque la tour. Le roi bouge, puis Cxa8.",
                ),
                arrows = listOf("c7e8", "c7a8"),
            ),
            FindMove(
                fen = "r3kb1r/pp3ppp/5n2/1N6/8/8/PPP2PPP/R3KB1R w KQkq - 0 1",
                prompt = t("Find the knight fork.", "Trouve la fourchette du cavalier."),
                line = listOf("b5c7", "e8d7", "c7a8"),
                explanation = t(
                    "Nc7+ forks the king and the rook on a8. After the king moves, Nxa8.",
                    "Cc7+ fait une fourchette sur le roi et la tour a8. Le roi bouge, puis Cxa8.",
                ),
                hint = t("Check the king with the knight.", "Fais échec avec le cavalier."),
            ),
            FindMove(
                fen = "4k3/1q3ppp/8/1N6/8/8/5PPP/6K1 w - - 0 1",
                prompt = t("Win the queen with a fork.", "Gagne la dame avec une fourchette."),
                line = listOf("b5d6", "e8e7", "d6b7"),
                explanation = t(
                    "Nd6+ hits the king and the queen on b7. The king moves, then Nxb7.",
                    "Cd6+ attaque le roi et la dame b7. Le roi bouge, puis Cxb7.",
                ),
            ),
            FindMove(
                fen = "r5k1/3q1p1p/6p1/8/4N3/7P/2Q2PP1/6K1 w - - 0 1",
                prompt = t("Win the queen.", "Gagne la dame."),
                line = listOf("e4f6", "g8g7", "f6d7"),
                explanation = t(
                    "Nf6+ forks the king on g8 and the queen on d7. After Kg7, Nxd7.",
                    "Cf6+ fait une fourchette sur le roi g8 et la dame d7. Après Rg7, Cxd7.",
                ),
                hint = t("Which knight check also hits d7?", "Quel échec du cavalier vise aussi d7 ?"),
            ),
            FindMove(
                fen = "4r1k1/5ppp/8/6N1/2B5/8/5PPP/6K1 w - - 0 1",
                prompt = t("Bishops fork too. Win the rook.", "Les fous aussi font des fourchettes. Gagne la tour."),
                line = listOf("c4f7", "g8f8", "f7e8"),
                explanation = t(
                    "Bxf7+ checks the king and attacks the rook on e8. The knight on g5 protects f7. After Kf8, Bxe8.",
                    "Fxf7+ fait échec et attaque la tour e8. Le cavalier g5 protège f7. Après Rf8, Fxe8.",
                ),
            ),
            FindMove(
                fen = "6k1/p4ppp/2n1b3/8/2PP4/8/5PPP/R5K1 w - - 0 1",
                prompt = t("Pawns fork too. Win a piece.", "Les pions aussi font des fourchettes. Gagne une pièce."),
                line = listOf("d4d5"),
                explanation = t(
                    "d5 attacks the knight and the bishop. The pawn is protected by c4, so one piece falls.",
                    "d5 attaque le cavalier et le fou. Le pion est protégé par c4 : une pièce tombe.",
                ),
            ),
            FindMove(
                fen = "2kr3r/ppp2p1p/3b4/6N1/8/8/PPP2PPP/R4RK1 w - - 0 1",
                prompt = t("Win material with a knight fork.", "Gagne du matériel avec une fourchette du cavalier."),
                line = listOf("g5f7"),
                explanation = t(
                    "Nxf7 grabs a pawn and attacks both rooks and the bishop on d6. Black can't save everything.",
                    "Cxf7 prend un pion et attaque les deux tours et le fou d6. Les Noirs ne peuvent pas tout sauver.",
                ),
                hint = t("Look at f7.", "Regarde f7."),
            ),
            FindMove(
                fen = "rnbqk2r/ppp2ppp/5n2/6N1/8/8/PPP2PPP/RNBQK2R w KQkq - 0 1",
                prompt = t("Trade queens to set up a fork.", "Échange les dames pour préparer une fourchette."),
                line = listOf("d1d8", "e8d8", "g5f7", "d8e7", "f7h8"),
                explanation = t(
                    "Qxd8+ Kxd8 puts the king on d8. Then Nxf7+ forks king and rook, and Nxh8 wins it.",
                    "Dxd8+ Rxd8 place le roi en d8. Puis Cxf7+ fait une fourchette roi-tour, et Cxh8 la gagne.",
                ),
                hint = t("Start by capturing on d8.", "Commence par prendre en d8."),
            ),
        ),
    ),
    // w03-04: The pin
    Lesson(
        "w03-04",
        listOf(
            Show(
                fen = "r1bqk2r/ppp2ppp/2n2n2/1B2p3/4P3/5N2/PPP2PPP/RNBQK2R b KQkq - 0 1",
                text = t(
                    "A pin: the knight on c6 can't move, because the bishop would then attack the king behind it.",
                    "Un clouage : le cavalier c6 ne peut pas bouger, sinon le fou attaquerait le roi derrière lui.",
                ),
                arrows = listOf("b5e8"),
                highlights = listOf("c6"),
            ),
            FindMove(
                fen = "4k3/pp3ppp/2np4/1B2p3/2PP4/8/PP3PPP/6K1 w - - 0 1",
                prompt = t("The knight is pinned. Attack it.", "Le cavalier est cloué. Attaque-le."),
                line = listOf("d4d5"),
                explanation = t(
                    "d5 attacks the pinned knight. It can't run away: next move, dxc6 wins it.",
                    "d5 attaque le cavalier cloué. Il ne peut pas fuir : au coup suivant, dxc6 le gagne.",
                ),
                hint = t("Use a pawn.", "Utilise un pion."),
            ),
            FindMove(
                fen = "r3kb1r/pp1q1ppp/5n2/8/3P4/2N5/PPP2PPP/R2QKB1R w KQkq - 0 1",
                prompt = t("Pin the queen to the king.", "Cloue la dame au roi."),
                line = listOf("f1b5"),
                explanation = t(
                    "Bb5 pins the queen to the king. Black must give it up for the bishop.",
                    "Fb5 cloue la dame au roi. Les Noirs doivent la donner contre le fou.",
                ),
            ),
            FindMove(
                fen = "rn2k2r/ppp1qppp/8/8/1b6/2N5/PPP2PPP/R2Q1RK1 w - - 0 1",
                prompt = t("Pin and win the queen.", "Cloue et gagne la dame."),
                line = listOf("f1e1"),
                explanation = t(
                    "Re1 pins the queen on e7 to the king on e8. The queen is lost: at best Black gets the rook for it.",
                    "Te1 cloue la dame e7 au roi e8. La dame est perdue : au mieux, les Noirs prennent la tour en échange.",
                ),
                hint = t("Put a rook on the e-file.", "Place une tour sur la colonne e."),
            ),
            FindMove(
                fen = "r4rk1/1pp2pp1/6n1/8/2B5/3Q4/PP4PP/6K1 w - - 0 1",
                prompt = t(
                    "A pinned pawn can't capture. Win a piece.",
                    "Un pion cloué ne peut pas prendre. Gagne une pièce.",
                ),
                line = listOf("d3g6"),
                explanation = t(
                    "The f7 pawn is pinned by the bishop on c4, so it can't take on g6. Qxg6 wins the knight for free.",
                    "Le pion f7 est cloué par le fou c4 : il ne peut pas prendre en g6. Dxg6 gagne le cavalier gratuitement.",
                ),
            ),
            FindMove(
                fen = "4k3/ppp2ppp/3p4/2p1n3/8/8/PPP2PPP/4R1K1 w - - 0 1",
                prompt = t("The knight is pinned. Win it.", "Le cavalier est cloué. Gagne-le."),
                line = listOf("f2f4"),
                explanation = t(
                    "The rook pins the knight on e5 to the king. f4 attacks it, and it can't move.",
                    "La tour cloue le cavalier e5 au roi. f4 l'attaque, et il ne peut pas bouger.",
                ),
            ),
            FindMove(
                fen = "6k1/r5pp/8/3q4/8/1P6/P5PP/R4BK1 w - - 0 1",
                prompt = t("Pin the queen.", "Cloue la dame."),
                line = listOf("f1c4"),
                explanation = t(
                    "Bc4 pins the queen to the king on g8. Black loses the queen for the bishop.",
                    "Fc4 cloue la dame au roi g8. Les Noirs perdent la dame contre le fou.",
                ),
                hint = t(
                    "The queen and the king are on the same diagonal.",
                    "La dame et le roi sont sur la même diagonale.",
                ),
            ),
            FindMove(
                fen = "1q4k1/p4ppp/1n2b3/8/P7/8/5PPP/1R1Q2K1 w - - 0 1",
                prompt = t("The knight is pinned to the queen. Win it.", "Le cavalier est cloué à la dame. Gagne-le."),
                line = listOf("a4a5"),
                explanation = t(
                    "The rook pins the knight to the queen on b8. After a5, if the knight moves, Rxb8+; if not, axb6.",
                    "La tour cloue le cavalier à la dame b8. Après a5, si le cavalier bouge, Txb8+ ; sinon, axb6.",
                ),
            ),
        ),
    ),
    // w03-06: The skewer
    Lesson(
        "w03-06",
        listOf(
            Show(
                fen = "8/8/8/R2k3r/8/8/8/6K1 b - - 0 1",
                text = t(
                    "A skewer: the rook checks the king, the king must step aside, and the rook behind it is lost.",
                    "Une enfilade : la tour fait échec au roi, le roi doit s'écarter, et la tour derrière lui est perdue.",
                ),
                arrows = listOf("a5h5"),
            ),
            FindMove(
                fen = "8/8/4k2r/2p3p1/1p6/8/5PPP/R5K1 w - - 0 1",
                prompt = t("Win the rook with a skewer.", "Gagne la tour avec une enfilade."),
                line = listOf("a1a6"),
                explanation = t(
                    "Ra6+ checks the king on e6. It steps off the 6th rank, then Rxh6.",
                    "Ta6+ fait échec au roi e6. Il quitte la 6e rangée, puis Txh6.",
                ),
            ),
            FindMove(
                fen = "6r1/8/8/3k4/8/8/5PPP/3B2K1 w - - 0 1",
                prompt = t("Bishops skewer too. Win the rook.", "Les fous aussi font des enfilades. Gagne la tour."),
                line = listOf("d1b3"),
                explanation = t(
                    "Bb3+ checks the king on d5 along the diagonal. The king moves, and Bxg8 wins the rook.",
                    "Fb3+ fait échec au roi d5 sur la diagonale. Le roi bouge, et Fxg8 gagne la tour.",
                ),
            ),
            FindMove(
                fen = "4r3/8/8/8/4k3/8/6PP/R5K1 w - - 0 1",
                prompt = t("Find the skewer on the e-file.", "Trouve l'enfilade sur la colonne e."),
                line = listOf("a1e1"),
                explanation = t(
                    "Re1+ checks the king on e4, with the rook on e8 behind it. The king steps aside, then Rxe8.",
                    "Te1+ fait échec au roi e4, avec la tour e8 derrière lui. Le roi s'écarte, puis Txe8.",
                ),
            ),
            FindMove(
                fen = "8/8/8/8/3k3q/8/6PP/1Q4K1 w - - 0 1",
                prompt = t("Win the queen.", "Gagne la dame."),
                line = listOf("b1b4"),
                explanation = t(
                    "Qb4+ checks the king on d4, with the queen on h4 behind it. After the king moves, Qxh4.",
                    "Db4+ fait échec au roi d4, avec la dame h4 derrière lui. Après le coup du roi, Dxh4.",
                ),
                hint = t("King and queen are on the same rank.", "Le roi et la dame sont sur la même rangée."),
            ),
            FindMove(
                fen = "r2k4/5pp1/8/8/8/8/5PP1/6KR w - - 0 1",
                prompt = t("Skewer the king and the rook.", "Enfile le roi et la tour."),
                line = listOf("h1h8"),
                explanation = t(
                    "Rh8+ checks along the 8th rank. The king steps off it, and Rxa8 wins the rook.",
                    "Th8+ fait échec sur la 8e rangée. Le roi la quitte, et Txa8 gagne la tour.",
                ),
            ),
            FindMove(
                fen = "R7/P4k2/8/8/8/8/r7/6K1 w - - 0 1",
                prompt = t(
                    "A skewer in a rook ending. Win the black rook.",
                    "Une enfilade en finale de tours. Gagne la tour noire.",
                ),
                line = listOf("a8h8", "a2a7", "h8h7", "f7e6", "h7a7"),
                explanation = t(
                    "Rh8! frees a8 for the pawn. After Rxa7, Rh7+ skewers the king and the rook on a7.",
                    "Th8 ! libère a8 pour le pion. Après Txa7, Th7+ enfile le roi et la tour a7.",
                ),
                hint = t("Free the a8 square for your pawn.", "Libère la case a8 pour ton pion."),
            ),
        ),
    ),
    // w03-08: The discovered attack
    Lesson(
        "w03-08",
        listOf(
            Show(
                fen = "r3k3/8/8/8/4B3/8/8/4R1K1 w - - 0 1",
                text = t(
                    "Discovered attack: when the bishop moves, the rook behind it gives check. Here Bxa8+ wins the rook with check.",
                    "Attaque à la découverte : quand le fou bouge, la tour derrière lui fait échec. Ici, Fxa8+ gagne la tour avec échec.",
                ),
                arrows = listOf("e4a8", "e1e8"),
            ),
            FindMove(
                fen = "4k3/pp3ppp/3q4/4B3/8/8/PP3PPP/4R1K1 w - - 0 1",
                prompt = t("Win the queen with a discovered check.", "Gagne la dame avec un échec à la découverte."),
                line = listOf("e5d6"),
                explanation = t(
                    "Any bishop move gives check from the rook on e1. So the bishop simply takes the queen: Bxd6+.",
                    "Tout coup du fou donne échec par la tour e1. Le fou prend donc simplement la dame : Fxd6+.",
                ),
            ),
            FindMove(
                fen = "3q2k1/5ppp/8/3B4/8/8/5PPP/3R2K1 w - - 0 1",
                prompt = t(
                    "The bishop blocks your rook. Move it with check.",
                    "Le fou bloque ta tour. Déplace-le avec échec.",
                ),
                line = listOf("d5f7", "g8f7", "d1d8"),
                explanation = t(
                    "Bxf7+ uncovers the rook on d1. Black must deal with the check, then Rxd8 wins the queen.",
                    "Fxf7+ démasque la tour d1. Les Noirs doivent parer l'échec, puis Txd8 gagne la dame.",
                ),
            ),
            FindMove(
                fen = "3q2k1/pp2rppp/8/8/8/3B1N2/PP3PPP/3R2K1 w - - 0 1",
                prompt = t("Win the queen.", "Gagne la dame."),
                line = listOf("d3h7", "g8h7", "d1d8"),
                explanation = t(
                    "Bxh7+ opens the d-file with check. After Kxh7, Rxd8 wins the queen.",
                    "Fxh7+ ouvre la colonne d avec échec. Après Rxh7, Txd8 gagne la dame.",
                ),
                hint = t("Move the bishop with check.", "Déplace le fou avec échec."),
            ),
            FindMove(
                fen = "r4rk1/pp2qppp/2n5/7Q/4N3/8/PP3PPP/2R1R1K1 w - - 0 1",
                prompt = t(
                    "Uncover an attack on the queen, with a threat.",
                    "Démasque une attaque sur la dame, avec une menace.",
                ),
                line = listOf("e4g5"),
                explanation = t(
                    "Ng5 uncovers the rook's attack on the queen and threatens Qxh7#. Black can't parry both: the queen is lost.",
                    "Cg5 démasque l'attaque de la tour sur la dame et menace Dxh7#. Les Noirs ne peuvent pas tout parer : la dame est perdue.",
                ),
                hint = t("The knight blocks the e-file.", "Le cavalier bloque la colonne e."),
            ),
            FindMove(
                fen = "rnbqkb1r/pppp1ppp/5n2/4N3/8/8/PPPPQPPP/RNB1KB1R w KQkq - 2 5",
                prompt = t("A famous opening trap. Win the queen.", "Un piège d'ouverture célèbre. Gagne la dame."),
                line = listOf("e5c6", "f8e7", "c6d8"),
                explanation = t(
                    "Nc6+ uncovers check from the queen on e2 and attacks the queen on d8. After the block, Nxd8.",
                    "Cc6+ démasque l'échec de la dame e2 et attaque la dame d8. Après la parade, Cxd8.",
                ),
                hint = t(
                    "Your queen and the black king share the e-file.",
                    "Ta dame et le roi noir sont sur la colonne e.",
                ),
            ),
            FindMove(
                fen = "rnbqkb1r/ppp2ppp/8/8/4N3/8/PPP2PPP/R1B1R1K1 w kq - 0 1",
                prompt = t("Mate in 1 with a double check.", "Mat en 1 par un échec double."),
                line = listOf("e4f6"),
                explanation = t(
                    "Nf6# is a double check: the knight and the rook on e1 both attack the king, and it has no square left.",
                    "Cf6# est un échec double : le cavalier et la tour e1 attaquent le roi, et il n'a plus de case.",
                ),
            ),
            FindMove(
                fen = "3q1rk1/6pp/8/3R4/8/1B6/5PPP/6K1 w - - 0 1",
                prompt = t("Mate in 2. The rook hides a bishop.", "Mat en 2. La tour cache un fou."),
                line = listOf("d5d8", "g8h8", "d8f8"),
                explanation = t(
                    "Rxd8+ is a discovered check from the bishop on b3. After Kh8, Rxf8# finishes.",
                    "Txd8+ est un échec à la découverte du fou b3. Après Rh8, Txf8# conclut.",
                ),
            ),
        ),
    ),
    // w03-10: Remove the defender
    Lesson(
        "w03-10",
        listOf(
            Show(
                fen = "5rk1/5ppp/5n2/8/7Q/3B4/5PPP/6K1 w - - 0 1",
                text = t(
                    "The queen and the bishop aim at h7, but the knight on f6 guards it. Remove that defender and Qxh7 is mate.",
                    "La dame et le fou visent h7, mais le cavalier f6 le défend. Élimine ce défenseur et Dxh7 est mat.",
                ),
                arrows = listOf("h4h7", "d3h7"),
                highlights = listOf("f6"),
            ),
            FindMove(
                fen = "r4rk1/ppp2ppp/5n2/6B1/7Q/3B3P/5PP1/6K1 w - - 0 1",
                prompt = t("Remove the defender of h7.", "Élimine le défenseur de h7."),
                line = listOf("g5f6"),
                explanation = t(
                    "Bxf6 takes the knight that guarded h7. Now Qxh7# is threatened, and gxf6 allows it at once.",
                    "Fxf6 prend le cavalier qui gardait h7. Dxh7# est menacé, et gxf6 le permet tout de suite.",
                ),
            ),
            FindMove(
                fen = "2q2rk1/5ppp/4Rn2/8/7Q/3B3P/5PP1/6K1 w - - 0 1",
                prompt = t(
                    "Your rook is attacked. Use it to remove a defender.",
                    "Ta tour est attaquée. Utilise-la pour éliminer un défenseur.",
                ),
                line = listOf("e6f6"),
                explanation = t(
                    "Rxf6 removes the guard of h7. If gxf6, Qxh7#. So Black stays a knight down.",
                    "Txf6 élimine le gardien de h7. Si gxf6, Dxh7#. Les Noirs restent donc avec un cavalier de moins.",
                ),
            ),
            FindMove(
                fen = "q4rk1/5ppp/4n3/8/6Q1/8/1B3PPP/4R1K1 w - - 0 1",
                prompt = t("Find the defender of g7 and take it.", "Trouve le défenseur de g7 et prends-le."),
                line = listOf("e1e6"),
                explanation = t(
                    "The knight on e6 guards g7. Rxe6 removes it: if fxe6, Qxg7#.",
                    "Le cavalier e6 garde g7. Txe6 l'élimine : si fxe6, Dxg7#.",
                ),
                hint = t("The queen and the bishop both aim at g7.", "La dame et le fou visent tous deux g7."),
            ),
            FindMove(
                fen = "6k1/ppp2ppp/3n4/8/5B2/8/PPr2PPP/4R1K1 w - - 0 1",
                prompt = t("Take the piece that guards e8.", "Prends la pièce qui garde e8."),
                line = listOf("f4d6"),
                explanation = t(
                    "The knight on d6 is the only guard of e8. After Bxd6, cxd6 allows Re8#.",
                    "Le cavalier d6 est le seul gardien de e8. Après Fxd6, cxd6 permet Te8#.",
                ),
            ),
            FindMove(
                fen = "r4rk1/pp3ppp/1q3n2/8/4P2Q/3B4/PPP2PPP/R3R1K1 w - - 0 1",
                prompt = t("Chase away the defender of h7.", "Chasse le défenseur de h7."),
                line = listOf("e4e5"),
                explanation = t(
                    "e5 attacks the knight that guards h7. It can't leave without allowing mate or being taken: Black loses a piece.",
                    "e5 attaque le cavalier qui garde h7. Il ne peut pas partir sans permettre le mat ou être pris : les Noirs perdent une pièce.",
                ),
                hint = t("Use a pawn.", "Utilise un pion."),
            ),
            FindMove(
                fen = "3q1rk1/pp3ppp/2n5/1B6/1b6/1Q6/5PPP/R4RK1 w - - 0 1",
                prompt = t(
                    "Remove the defender, then take what it guarded.",
                    "Élimine le défenseur, puis prends ce qu'il gardait.",
                ),
                line = listOf("b5c6", "b7c6", "b3b4"),
                explanation = t(
                    "The knight on c6 guards the bishop on b4. Bxc6 bxc6, then Qxb4 wins a piece.",
                    "Le cavalier c6 garde le fou b4. Fxc6 bxc6, puis Dxb4 gagne une pièce.",
                ),
                hint = t("Which piece protects the bishop on b4?", "Quelle pièce protège le fou b4 ?"),
            ),
        ),
    ),
    // w03-11: Overloading
    Lesson(
        "w03-11",
        listOf(
            Show(
                fen = "3r2k1/5ppp/8/3n4/8/8/5PPP/3RR1K1 w - - 0 1",
                text = t(
                    "Overloading: the rook on d8 guards the knight and the back rank. After Rxd5, Rxd5 allows Re8#. One defender can't do two jobs.",
                    "Surcharge : la tour d8 garde le cavalier et la dernière rangée. Après Txd5, Txd5 permet Te8#. Un défenseur ne fait pas deux tâches.",
                ),
                arrows = listOf("d1d5", "e1e8"),
                highlights = listOf("d8"),
            ),
            FindMove(
                fen = "2r3k1/5ppp/2n5/1B6/8/8/5PPP/4R1K1 w - - 0 1",
                prompt = t("The rook on c8 has two jobs. Win a piece.", "La tour c8 a deux tâches. Gagne une pièce."),
                line = listOf("b5c6"),
                explanation = t(
                    "The rook guards the knight and the back rank. After Bxc6, Rxc6 allows Re8#.",
                    "La tour garde le cavalier et la dernière rangée. Après Fxc6, Txc6 permet Te8#.",
                ),
            ),
            FindMove(
                fen = "3r2k1/5ppp/3q4/8/8/3Q4/5PPP/4R1K1 w - - 0 1",
                prompt = t(
                    "Win the queen. The rook on d8 is overloaded.",
                    "Gagne la dame. La tour d8 est surchargée.",
                ),
                line = listOf("d3d6"),
                explanation = t(
                    "Qxd6! If Rxd6, Re8# because the rook left the back rank. Black stays a queen down.",
                    "Dxd6 ! Si Txd6, Te8# car la tour a quitté la dernière rangée. Les Noirs restent avec une dame de moins.",
                ),
            ),
            FindMove(
                fen = "3q2k1/ppb2ppp/8/8/8/8/2Q2PPP/4R1K1 w - - 0 1",
                prompt = t("Win the bishop.", "Gagne le fou."),
                line = listOf("c2c7"),
                explanation = t(
                    "The queen guards the bishop and the e8 square. Qxc7! If Qxc7, Re8#.",
                    "La dame garde le fou et la case e8. Dxc7 ! Si Dxc7, Te8#.",
                ),
                hint = t("What else does the black queen guard?", "Que garde aussi la dame noire ?"),
            ),
            FindMove(
                fen = "r4rk1/5ppp/5n2/3b4/7Q/8/2B2PPP/3R2K1 w - - 0 1",
                prompt = t(
                    "The knight on f6 has two jobs. Win a piece.",
                    "Le cavalier f6 a deux tâches. Gagne une pièce.",
                ),
                line = listOf("d1d5"),
                explanation = t(
                    "The knight guards the bishop on d5 and the h7 square. After Rxd5, Nxd5 allows Qxh7#.",
                    "Le cavalier garde le fou d5 et la case h7. Après Txd5, Cxd5 permet Dxh7#.",
                ),
            ),
            FindMove(
                fen = "6k1/5ppp/4p3/3n1b2/8/2N5/6PP/5RK1 w - - 0 1",
                prompt = t("The e6 pawn guards two pieces. Win one.", "Le pion e6 garde deux pièces. Gagnes-en une."),
                line = listOf("c3d5", "e6d5", "f1f5"),
                explanation = t(
                    "Nxd5 exd5 pulls the pawn away from f5. Then Rxf5 wins the bishop.",
                    "Cxd5 exd5 éloigne le pion de f5. Puis Txf5 gagne le fou.",
                ),
            ),
            FindMove(
                fen = "4r1k1/1b3ppp/2q5/8/8/1Q5P/3B1PP1/4R1K1 w - - 0 1",
                prompt = t(
                    "The queen on c6 guards two pieces. Win one.",
                    "La dame c6 garde deux pièces. Gagnes-en une.",
                ),
                line = listOf("e1e8", "c6e8", "b3b7"),
                explanation = t(
                    "Rxe8+ forces Qxe8, and the queen no longer guards b7. Then Qxb7.",
                    "Txe8+ force Dxe8, et la dame ne garde plus b7. Puis Dxb7.",
                ),
                hint = t("Start with a capture that gives check.", "Commence par une prise avec échec."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
