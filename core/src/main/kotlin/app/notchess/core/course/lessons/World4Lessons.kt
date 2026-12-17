package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** Lessons of world 4: openings. */
internal val world4Lessons: List<Lesson> = listOf(
    // The center
    Lesson(
        "w04-01",
        listOf(
            Show(
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                t(
                    "The center: d4, e4, d5 and e5. Pawns and pieces there control the most squares. Open with a center pawn, 1.e4 or 1.d4.",
                    "Le centre : d4, e4, d5 et e5. Pions et pièces y contrôlent le plus de cases. Commence par un pion central, 1.e4 ou 1.d4.",
                ),
                arrows = listOf("e2e4", "d2d4"),
                highlights = listOf("d4", "e4", "d5", "e5"),
            ),
            FindMove(
                "r2qkbnr/ppp2ppp/2npb3/4p3/3PP3/2N2N2/PPP2PPP/R1BQKB1R w KQkq - 2 5",
                t("White to play: your d-pawn can win a piece.", "Aux Blancs : ton pion d peut gagner une pièce."),
                listOf("d4d5", "e6d7", "d5c6"),
                t(
                    "d5 forks the knight on c6 and the bishop on e6. Black saves one, and dxc6 wins the other.",
                    "d5 attaque à la fois le cavalier c6 et le fou e6. Les Noirs en sauvent un, et dxc6 gagne l'autre.",
                ),
                hint = t("Which pawn attacks c6 and e6 at once?", "Quel pion attaque c6 et e6 à la fois ?"),
            ),
            FindMove(
                "r1bqk1nr/pppp1ppp/8/2b1n3/4P3/2N5/PPPP1PPP/R1BQKB1R w KQkq - 0 5",
                t("White to play: you gave a knight for a pawn. Win it back.", "Aux Blancs : tu as donné un cavalier contre un pion. Récupère-le."),
                listOf("d2d4", "c5d6", "d4e5"),
                t(
                    "The fork trick: d4 hits bishop and knight together. After Bd6 dxe5 Bxe5, material is level and White keeps a fine pawn on e4.",
                    "Le coup de la fourchette : d4 attaque fou et cavalier. Après Fd6 dxe5 Fxe5, le matériel est égal et les Blancs gardent un beau pion e4.",
                ),
                hint = t("A center pawn can attack two pieces.", "Un pion central peut attaquer deux pièces."),
            ),
            FindMove(
                "r1bqkb1r/pppp1ppp/2n5/4p3/2B1N3/5N2/PPPP1PPP/R1BQK2R b KQkq - 0 5",
                t("Black to play: you took on e4. Win your piece back.", "Aux Noirs : tu as pris en e4. Récupère ta pièce."),
                listOf("d7d5"),
                t(
                    "d5 forks bishop and knight: the same fork trick, for Black. After Bd3 dxe4 Bxe4, material is level.",
                    "d5 attaque fou et cavalier : le même coup de la fourchette, côté noir. Après Fd3 dxe4 Fxe4, le matériel est égal.",
                ),
            ),
            Show(
                "r1bqk2r/pppp1ppp/2n2n2/2b5/2BPP3/5N2/PP3PPP/RNBQK2R b KQkq - 0 6",
                t(
                    "Pawns side by side on d4 and e4: the ideal center. They take c5, d5, e5 and f5 from Black's pieces. Black must hit back fast.",
                    "Des pions côte à côte en d4 et e4 : le centre idéal. Ils enlèvent c5, d5, e5 et f5 aux pièces noires. Les Noirs doivent vite réagir.",
                ),
                highlights = listOf("c5", "d5", "e5", "f5"),
            ),
            FindMove(
                "r1bqkb1r/pppp1ppp/2n5/8/2Bpn3/5N2/PPP2PPP/RNBQR1K1 b kq - 1 6",
                t("Black to play: your knight on e4 is pinned. Strike in the center.", "Aux Noirs : ton cavalier e4 est cloué. Frappe au centre."),
                listOf("d7d5"),
                t(
                    "d5! It guards the pinned knight and attacks the bishop on c4: one center pawn doing two jobs.",
                    "d5 ! Il protège le cavalier cloué et attaque le fou c4 : un pion central qui fait deux choses à la fois.",
                ),
            ),
        ),
    ),
    // Develop your pieces
    Lesson(
        "w04-02",
        listOf(
            Show(
                "r1bqk2r/ppp2ppp/2np1n2/2b1p3/2B1P3/3P1N2/PPP2PPP/RNBQ1RK1 w kq - 0 6",
                t(
                    "Develop: knights and bishops out toward the center, castle, then connect your rooks. Each opening move should bring a new piece into play.",
                    "Développe : cavaliers et fous vers le centre, roque, puis relie tes tours. Chaque coup d'ouverture doit faire entrer une nouvelle pièce en jeu.",
                ),
            ),
            Show(
                "r1bqkb1r/pppp1p1p/2n2np1/4p3/2B1P3/5Q2/PPPP1PPP/RNB1K1NR w KQkq - 2 5",
                t(
                    "An early queen wastes time: Black defended f7 while developing two knights, and White's queen now stands in the way of its own knight.",
                    "Sortir la dame tôt fait perdre du temps : les Noirs ont défendu f7 en développant deux cavaliers, et la dame blanche gêne son propre cavalier.",
                ),
                highlights = listOf("f3", "g1"),
            ),
            FindMove(
                "r1bqkb1r/pppp1p1p/2n2np1/4p3/2B1P3/1Q6/PPPP1PPP/RNB1K1NR b KQkq - 3 5",
                t("Black to play: develop with a threat.", "Aux Noirs : développe avec une menace."),
                listOf("c6d4"),
                t(
                    "Nd4 brings a piece into play and hits both the queen and c2. White must spend yet another move on the queen.",
                    "Cd4 fait entrer une pièce en jeu et attaque à la fois la dame et c2. Les Blancs doivent encore déplacer leur dame.",
                ),
                hint = t("Look at c2.", "Regarde la case c2."),
            ),
            FindMove(
                "r1b1kb1r/ppp2ppp/2n5/3q4/3pn3/5N2/PPP2PPP/RNBQR1K1 w kq - 0 8",
                t("White to play: develop with a double attack.", "Aux Blancs : développe avec une double attaque."),
                listOf("b1c3"),
                t(
                    "Nc3 develops and attacks the queen. The knight on e4 is pinned, so once the queen moves, Nxe4 wins the piece back.",
                    "Cc3 développe et attaque la dame. Le cavalier e4 est cloué : une fois la dame partie, Cxe4 récupère la pièce.",
                ),
                hint = t("The knight on e4 can't move.", "Le cavalier e4 ne peut pas bouger."),
            ),
            FindMove(
                "r1b1kbnr/pppp1ppp/2n5/4P3/8/2B2N2/PqP1PPPP/RN1QKB1R b KQkq - 1 6",
                t("Black to play: develop with a pin.", "Aux Noirs : développe avec un clouage."),
                listOf("f8b4"),
                t(
                    "Bb4 develops and pins the bishop on c3 to the king. If Qd2 Bxc3 Qxc3??, Qc1 is mate: White's undeveloped pieces block their own king.",
                    "Fb4 développe et cloue le fou c3 au roi. Si Dd2 Fxc3 Dxc3 ??, Dc1 est mat : les pièces blanches non développées bloquent leur roi.",
                ),
                hint = t("Your bishop on f8 hasn't moved yet.", "Ton fou f8 n'a pas encore joué."),
            ),
            FindMove(
                "rnb1kb1r/pp1ppppp/5n2/2pP2B1/8/2N5/PqP1PPPP/R2QKBNR w KQkq - 0 5",
                t("White to play: the queen took b2. Develop and defend.", "Aux Blancs : la dame a pris b2. Développe et défends."),
                listOf("g5d2"),
                t(
                    "Bd2 develops and guards the knight on c3, and your queen now protects a1. Black's queen has spent two moves on one pawn.",
                    "Fd2 développe et protège le cavalier c3, et ta dame protège maintenant a1. La dame noire a dépensé deux coups pour un pion.",
                ),
                hint = t("Your knight on c3 is attacked.", "Ton cavalier c3 est attaqué."),
            ),
        ),
    ),
    // Keep your king safe
    Lesson(
        "w04-03",
        listOf(
            Show(
                "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/3P1N2/PPP2PPP/RNBQK2R w KQkq - 1 5",
                t(
                    "Castle early: the king hides behind its pawns and a rook comes toward the center. A king left in the middle becomes a target once lines open.",
                    "Roque tôt : le roi s'abrite derrière ses pions et une tour vient vers le centre. Un roi resté au milieu devient une cible dès que les lignes s'ouvrent.",
                ),
                arrows = listOf("e1g1"),
            ),
            FindMove(
                "rnbqkbnr/pppp1ppp/8/4p3/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq - 0 2",
                t("Black to play: punish White's weak king.", "Aux Noirs : punis le roi blanc affaibli."),
                listOf("d8h4"),
                t(
                    "Qh4#. f3 and g4 opened the diagonal to the white king. Leave the pawns in front of your king alone.",
                    "Dh4#. f3 et g4 ont ouvert la diagonale vers le roi blanc. Ne touche pas aux pions devant ton roi.",
                ),
            ),
            FindMove(
                "rnbqkbnr/pppp2pp/8/4p3/4P3/8/PPPP1PPP/RNBQKB1R w KQkq - 0 4",
                t("White to play: ...f6 weakened Black's king. Go for it.", "Aux Blancs : ...f6 a affaibli le roi noir. Fonce."),
                listOf("d1h5", "e8e7", "h5e5"),
                t(
                    "Qh5+ drives the king out, and Qxe5+ wins the pawn back with a strong attack. After ...g6 instead, Qxe5+ forks king and rook.",
                    "Dh5+ fait sortir le roi, et Dxe5+ reprend le pion avec une forte attaque. Après ...g6, Dxe5+ attaque le roi et la tour.",
                ),
                hint = t("Check on the weakened diagonal.", "Fais échec sur la diagonale affaiblie."),
            ),
            FindMove(
                "rnbqkb1r/pppp1ppp/5n2/4N3/8/8/PPPPQPPP/RNB1KB1R w KQkq - 2 5",
                t("White to play: Black's king is on the open e-file.", "Aux Blancs : le roi noir est sur la colonne e ouverte."),
                listOf("e5c6", "f8e7", "c6d8"),
                t(
                    "Nc6+ is a discovered check from your queen, and the knight also attacks d8. Black's queen falls.",
                    "Cc6+ est un échec à la découverte par ta dame, et le cavalier attaque aussi d8. La dame noire tombe.",
                ),
                hint = t("Move the knight with check.", "Déplace le cavalier en faisant échec."),
            ),
            Show(
                "r1bqkbnr/pp1npppp/2p5/8/3PN3/8/PPP1QPPP/R1B1KBNR b KQkq - 2 5",
                t(
                    "An uncastled king can be trapped by its own pieces. Here e7, d7 and f7 are all blocked: one wrong knight move and Nd6 is mate.",
                    "Un roi qui n'a pas roqué peut être enfermé par ses propres pièces. Ici e7, d7 et f7 sont bloquées : un mauvais coup de cavalier et Cd6 est mat.",
                ),
                highlights = listOf("d6", "e7"),
            ),
            FindMove(
                "r1bqkb1r/pp1npppp/2p2n2/8/3PN3/8/PPP1QPPP/R1B1KBNR w KQkq - 3 6",
                t("White to play: Black's king has no room.", "Aux Blancs : le roi noir n'a pas de place."),
                listOf("e4d6"),
                t(
                    "Nd6#. The pawn on e7 is pinned by your queen, and Black's own pieces fill every escape square.",
                    "Cd6#. Le pion e7 est cloué par ta dame, et les propres pièces noires bouchent toutes les cases de fuite.",
                ),
            ),
        ),
    ),
    // Traps to avoid
    Lesson(
        "w04-05",
        listOf(
            Show(
                "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 3 3",
                t(
                    "Most opening traps aim at f7 (or f2), guarded only by the king. Here White threatens Qxf7, Scholar's mate.",
                    "La plupart des pièges d'ouverture visent f7 (ou f2), défendu par le seul roi. Ici les Blancs menacent Dxf7, le coup du berger.",
                ),
                arrows = listOf("h5f7", "c4f7"),
            ),
            FindMove(
                "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 3 3",
                t("Black to play: stop Scholar's mate.", "Aux Noirs : pare le coup du berger."),
                listOf("g7g6"),
                t(
                    "g6 blocks the queen's path to f7 and hits the queen. Qe7, Qf6 or Nh6 also hold. Never Nf6?? Qxf7#.",
                    "g6 coupe la route de la dame vers f7 et l'attaque. De7, Df6 ou Ch6 tiennent aussi. Jamais Cf6 ?? Dxf7#.",
                ),
                hint = t("Block the queen's diagonal or guard f7.", "Coupe la diagonale de la dame ou protège f7."),
                alsoAccepted = listOf("d8e7", "d8f6", "g8h6"),
            ),
            FindMove(
                "r1bq1b1r/ppp2kpp/2n5/3np3/2B5/8/PPPP1PPP/RNBQK2R w KQ - 0 7",
                t("White to play: the Fried Liver. Hunt the king.", "Aux Blancs : le Foie frit. Chasse le roi."),
                listOf("d1f3", "f7e6", "b1c3"),
                t(
                    "Qf3+ drags the king to e6, then Nc3 piles on the pinned knight on d5. Black's king is caught in the middle. As Black, avoid 5...Nxd5.",
                    "Df3+ attire le roi en e6, puis Cc3 attaque encore le cavalier cloué en d5. Le roi noir est pris au centre. Avec les Noirs, évite 5...Cxd5.",
                ),
                hint = t("Check, and attack d5.", "Fais échec, puis attaque d5."),
            ),
            FindMove(
                "rn1qkbnr/ppp2p1p/3p2p1/4N3/2B1P3/2N5/PPPP1PPP/R1BbK2R w KQkq - 0 6",
                t("White to play: Légal's mate. Black took your queen.", "Aux Blancs : le mat de Légal. Les Noirs ont pris ta dame."),
                listOf("c4f7", "e8e7", "c3d5"),
                t(
                    "Bxf7+ Ke7 Nd5#: three minor pieces mate. Black's bishop on g4 wasn't pinning anything: the queen was bait.",
                    "Fxf7+ Re7 Cd5# : trois pièces mineures font mat. Le fou g4 ne clouait rien : la dame était un appât.",
                ),
                hint = t("Start with a check on f7.", "Commence par un échec en f7."),
            ),
            FindMove(
                "r1bqkb1r/pppp1pp1/2n5/1B2p3/4P1p1/8/PPPP1PP1/RNBQNRK1 b kq - 1 7",
                t("Black to play: the fishing pole. White took the bait.", "Aux Noirs : la canne à pêche. Les Blancs ont mordu."),
                listOf("d8h4"),
                t(
                    "Qh4! The open h-file and the g4-pawn bring mate on h2 or h1. Taking the knight on g4 opened the line to White's king.",
                    "Dh4 ! La colonne h ouverte et le pion g4 amènent le mat en h2 ou h1. Prendre le cavalier g4 a ouvert la ligne vers le roi blanc.",
                ),
                hint = t("Use the open h-file.", "Utilise la colonne h ouverte."),
            ),
            FindMove(
                "r1b1kbnr/pppp1Npp/8/8/2BnP3/8/PPPP1PqP/RNBQKR2 b Qkq - 1 6",
                t("Black to play: White grabbed too much. Punish it.", "Aux Noirs : les Blancs ont trop pris. Punis-les."),
                listOf("g2e4"),
                t(
                    "Qxe4+! If Be2, Nf3 is a smothered mate, so White must give the queen with Qe2. ...d5 also wins. Lesson for White: after 3...Nd4, don't take on e5.",
                    "Dxe4+ ! Si Fe2, Cf3 est un mat étouffé : les Blancs doivent donner la dame par De2. ...d5 gagne aussi. Leçon : après 3...Cd4, ne prends pas en e5.",
                ),
                hint = t("Take a pawn with check.", "Prends un pion en faisant échec."),
                alsoAccepted = listOf("d7d5"),
            ),
            FindMove(
                "r1b1kbnr/pp3ppp/4p3/3pP3/3q4/3B4/PP3PPP/RNBQK2R w KQkq - 0 9",
                t("White to play: Black's queen took on d4.", "Aux Blancs : la dame noire a pris en d4."),
                listOf("d3b5"),
                t(
                    "Bb5+ with a discovered attack: your queen on d1 now hits the queen on d4. Black must answer the check and loses the queen.",
                    "Fb5+ avec attaque à la découverte : ta dame d1 vise maintenant la dame d4. Les Noirs doivent parer l'échec et perdent la dame.",
                ),
                hint = t("Uncover your queen with check.", "Démasque ta dame en faisant échec."),
            ),
            FindMove(
                "rnbqk1nr/ppp2ppp/8/4P3/1BP5/4p3/PP3PPP/RN1QKBNR b KQkq - 0 6",
                t("Black to play: the Lasker trap. White took your bishop.", "Aux Noirs : le piège de Lasker. Les Blancs ont pris ton fou."),
                listOf("e3f2", "e1e2", "f2g1n"),
                t(
                    "exf2+ Ke2 fxg1=N+! Promote to a knight with check; a queen would lose to Qxd8+. Next comes Bg4+ and Black wins.",
                    "exf2+ Re2 fxg1=C+ ! Promotion en cavalier avec échec ; une dame perdrait sur Dxd8+. Ensuite Fg4+ et les Noirs gagnent.",
                ),
                hint = t("Your pawn on e3 is close to promoting.", "Ton pion e3 est près de la promotion."),
            ),
        ),
    ),
    // Your repertoire as White
    Lesson(
        "w04-07",
        listOf(
            Show(
                "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3",
                t(
                    "Your White repertoire: 1.e4 and the Italian Game. Nf3 hits e5, Bc4 aims at f7, then c3, d3 or d4 and castling. Fast, classical development.",
                    "Ton répertoire avec les Blancs : 1.e4 et la partie italienne. Cf3 attaque e5, Fc4 vise f7, puis c3, d3 ou d4 et le roque. Un développement rapide et classique.",
                ),
                arrows = listOf("c4f7"),
            ),
            FindMove(
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                t("Play the first moves of the Italian Game.", "Joue les premiers coups de la partie italienne."),
                listOf("e2e4", "e7e5", "g1f3", "b8c6", "f1c4"),
                t(
                    "1.e4 takes the center, 2.Nf3 attacks e5, 3.Bc4 develops toward f7. Three useful moves, castling is next.",
                    "1.e4 prend le centre, 2.Cf3 attaque e5, 3.Fc4 se développe vers f7. Trois coups utiles, le roque suit.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqk1nr/pppp1ppp/2n5/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
                t("Black played 3...Bc5. Play the quiet main line.", "Les Noirs ont joué 3...Fc5. Joue la ligne principale calme."),
                listOf("c2c3", "g8f6", "d2d3", "d7d6", "e1g1"),
                t(
                    "c3 and d3 build a solid center, then castle. Later Re1, Nbd2-f1-g3 and a timely d4.",
                    "c3 et d3 bâtissent un centre solide, puis tu roques. Ensuite Te1, Cbd2-f1-g3 et d4 au bon moment.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
                t("Black played 3...Nf6. Keep it simple and solid.", "Les Noirs ont joué 3...Cf6. Reste simple et solide."),
                listOf("d2d3", "f8e7", "e1g1", "e8g8", "f1e1"),
                t(
                    "d3 protects e4 and avoids sharp lines. Castle, then Re1 adds a defender to e4.",
                    "d3 protège e4 et évite les lignes tranchantes. Roque, puis Te1 ajoute un défenseur à e4.",
                ),
                repertoire = true,
            ),
            Show(
                "r1bq1rk1/1pp2ppp/p1np1n2/2b1p3/P1B1P3/2PP1N2/1P3PPP/RNBQR1K1 b - - 0 8",
                t(
                    "Your plan in the Italian: Re1, Nbd2-f1-g3, h3, and a4 to stop ...b5. Then push d4 when you are ready.",
                    "Ton plan dans l'italienne : Te1, Cbd2-f1-g3, h3, et a4 pour empêcher ...b5. Puis pousse d4 quand tu es prêt.",
                ),
                arrows = listOf("d3d4"),
            ),
            FindMove(
                "rnbqkbnr/ppp2ppp/3p4/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 0 3",
                t("Black played 2...d6, the Philidor. Take more space.", "Les Noirs ont joué 2...d6, la Philidor. Prends plus d'espace."),
                listOf("d2d4", "e5d4", "f3d4", "g8f6", "b1c3", "f8e7", "f1e2"),
                t(
                    "d4 opens the center while you are better developed. Nxd4, Nc3, Be2 and castle: Black is a little cramped.",
                    "d4 ouvre le centre pendant que tu es mieux développé. Cxd4, Cc3, Fe2 et roque : les Noirs sont un peu à l'étroit.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                t("Black played 1...c5, the Sicilian. Play c3 and build a center.", "Les Noirs ont joué 1...c5, la sicilienne. Joue c3 et bâtis un centre."),
                listOf("c2c3", "d7d5", "e4d5", "d8d5", "d2d4", "g8f6", "g1f3"),
                t(
                    "c3 prepares d4. If Black takes on d5 with the queen, d4 and Nf3 develop with a fine center.",
                    "c3 prépare d4. Si les Noirs reprennent en d5 avec la dame, d4 et Cf3 se développent avec un beau centre.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/pppp1ppp/4p3/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                t("Black played 1...e6, the French. Gain space.", "Les Noirs ont joué 1...e6, la française. Gagne de l'espace."),
                listOf("d2d4", "d7d5", "e4e5", "c7c5", "c2c3", "b8c6", "g1f3"),
                t(
                    "The Advance: e5 cramps Black. c3 and Nf3 hold d4; Black's light-squared bishop is stuck behind e6.",
                    "L'avance : e5 gêne les Noirs. c3 et Cf3 tiennent d4 ; le fou de cases blanches noir est bloqué derrière e6.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/pp1ppppp/2p5/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                t("Black played 1...c6, the Caro-Kann. Take the center.", "Les Noirs ont joué 1...c6, la Caro-Kann. Prends le centre."),
                listOf("d2d4", "d7d5", "b1c3", "d5e4", "c3e4", "c8f5", "e4g3", "f5g6", "g1f3"),
                t(
                    "d4, Nc3 and Nxe4: you keep the d4-pawn in the center. Ng3 chases the bishop and you develop with tempo.",
                    "d4, Cc3 et Cxe4 : tu gardes le pion d4 au centre. Cg3 chasse le fou et tu te développes avec gain de temps.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                t("Black played 1...d5, the Scandinavian. Gain time on the queen.", "Les Noirs ont joué 1...d5, la scandinave. Gagne du temps sur la dame."),
                listOf("e4d5", "d8d5", "b1c3", "d5a5", "d2d4", "g8f6", "g1f3"),
                t(
                    "exd5 and Nc3 chase the queen early. Then d4 and Nf3: you are ahead in development.",
                    "exd5 et Cc3 chassent la dame tout de suite. Puis d4 et Cf3 : tu as de l'avance en développement.",
                ),
                repertoire = true,
            ),
        ),
    ),
    // Your repertoire against 1.e4
    Lesson(
        "w04-08",
        listOf(
            Show(
                "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1",
                t(
                    "Against 1.e4, answer 1...e5: a pawn in the center at once. Then develop Nc6, Nf6 or Bc5, and castle.",
                    "Contre 1.e4, réponds 1...e5 : un pion au centre tout de suite. Puis développe Cc6, Cf6 ou Fc5, et roque.",
                ),
                arrows = listOf("e7e5"),
            ),
            FindMove(
                "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1",
                t("Black to play: meet the Italian.", "Aux Noirs : affronte l'italienne."),
                listOf("e7e5", "g1f3", "b8c6", "f1c4", "f8c5", "c2c3", "g8f6"),
                t(
                    "e5, Nc6 and Bc5 mirror White's development; Nf6 hits e4. Next comes ...d6 and castling.",
                    "e5, Cc6 et Fc5 répondent au développement blanc ; Cf6 attaque e4. Ensuite ...d6 et le roque.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2BPP3/2P2N2/PP3PPP/RNBQK2R b KQkq - 0 5",
                t("White plays d4 at once. Black to play.", "Les Blancs jouent d4 tout de suite. Aux Noirs."),
                listOf("e5d4", "c3d4", "c5b4", "c1d2", "b4d2", "b1d2", "d7d5"),
                t(
                    "Take, check, trade bishops, then strike with d5: White's big center is broken up.",
                    "Prends, fais échec, échange les fous, puis frappe avec d5 : le grand centre blanc est cassé.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqkbnr/pppp1ppp/2n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3",
                t("Black to play: meet the Spanish (Ruy Lopez).", "Aux Noirs : affronte l'espagnole."),
                listOf("a7a6", "b5a4", "g8f6", "e1g1", "f8e7"),
                t(
                    "a6 asks the bishop, Nf6 hits e4, Be7 prepares castling. This is the classical Closed Spanish.",
                    "a6 questionne le fou, Cf6 attaque e4, Fe7 prépare le roque. C'est l'espagnole fermée classique.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqkbnr/pppp1ppp/2n5/4p3/3PP3/5N2/PPP2PPP/RNBQKB1R b KQkq - 0 3",
                t("Black to play: meet the Scotch.", "Aux Noirs : affronte l'écossaise."),
                listOf("e5d4", "f3d4", "g8f6", "b1c3", "f8b4"),
                t(
                    "Take on d4, then Nf6 hits e4 and Bb4 pins the knight that guards it.",
                    "Prends en d4, puis Cf6 attaque e4 et Fb4 cloue le cavalier qui le protège.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqk1nr/pppp1ppp/2n5/2b1p3/1PB1P3/5N2/P1PP1PPP/RNBQK2R b KQkq - 0 4",
                t("Black to play: White offers a pawn, the Evans Gambit.", "Aux Noirs : les Blancs offrent un pion, le gambit Evans."),
                listOf("c5b4", "c2c3", "b4a5", "d2d4", "e5d4"),
                t(
                    "Take the pawn, keep the bishop on a5, and take on d4 too. Then develop fast and give a pawn back if needed.",
                    "Prends le pion, garde le fou en a5, et prends aussi en d4. Puis développe vite et rends un pion si besoin.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/pppp1ppp/8/4p3/4PP2/8/PPPP2PP/RNBQKBNR b KQkq - 0 2",
                t("Black to play: meet the King's Gambit.", "Aux Noirs : affronte le gambit du roi."),
                listOf("e5f4", "g1f3", "g7g5"),
                t(
                    "Take the pawn and keep it with g5. Then develop with Bg7, d6 and Nc6. With f2 gone, White's king is the more exposed one.",
                    "Prends le pion et garde-le avec g5. Puis développe Fg7, d6 et Cc6. Sans le pion f2, c'est le roi blanc le plus exposé.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/pppp1ppp/8/4p3/4P3/2N5/PPPP1PPP/R1BQKBNR b KQkq - 1 2",
                t("Black to play: meet the Vienna.", "Aux Noirs : affronte la viennoise."),
                listOf("g8f6", "f1c4", "f6e4", "d1h5", "e4d6"),
                t(
                    "Nf6, and against Bc4 the fork trick Nxe4! After Qh5, Nd6 guards f7 and hits the bishop.",
                    "Cf6, et contre Fc4 le coup de la fourchette Cxe4 ! Après Dh5, Cd6 protège f7 et attaque le fou.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/pppp1ppp/8/4p3/3PP3/8/PPP2PPP/RNBQKBNR b KQkq - 0 2",
                t("Black to play: White opens the center early.", "Aux Noirs : les Blancs ouvrent le centre tôt."),
                listOf("e5d4", "d1d4", "b8c6", "d4e3", "g8f6"),
                t(
                    "Take, then develop with tempo: Nc6 hits the queen, Nf6 hits e4. White's queen has moved twice.",
                    "Prends, puis développe avec gain de temps : Cc6 attaque la dame, Cf6 attaque e4. La dame blanche a déjà joué deux fois.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqkbnr/2p2ppp/p2p4/1p6/3QP3/1B6/PPP2PPP/RNB1K2R b KQkq - 0 8",
                t("Black to play: the Noah's Ark trap. Win the bishop.", "Aux Noirs : le piège de l'arche de Noé. Gagne le fou."),
                listOf("c7c5", "d4d5", "c8e6"),
                t(
                    "c5 and c4 trap the bishop on b3 behind your pawns. Be6 chases the queen first, then ...c4 wins the bishop.",
                    "c5 puis c4 enferment le fou b3 derrière tes pions. Fe6 chasse d'abord la dame, puis ...c4 gagne le fou.",
                ),
                hint = t("The bishop on b3 has few squares.", "Le fou b3 a peu de cases."),
            ),
        ),
    ),
    // Your repertoire against 1.d4
    Lesson(
        "w04-09",
        listOf(
            Show(
                "rnbqkbnr/ppp2ppp/4p3/3p4/2PP4/8/PP2PPPP/RNBQKBNR w KQkq - 0 3",
                t(
                    "Against 1.d4, play 1...d5 and meet 2.c4 with 2...e6: the Queen's Gambit Declined. Your pawn on d5 holds the center, and the e6-pawn guards it.",
                    "Contre 1.d4, joue 1...d5 et réponds à 2.c4 par 2...e6 : le gambit dame refusé. Ton pion d5 tient le centre, et le pion e6 le protège.",
                ),
                arrows = listOf("e6d5"),
            ),
            FindMove(
                "rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq - 0 1",
                t("Black to play: the Queen's Gambit Declined.", "Aux Noirs : le gambit dame refusé."),
                listOf("d7d5", "c2c4", "e7e6", "b1c3", "g8f6", "c1g5", "f8e7"),
                t(
                    "d5, e6 and Nf6 hold the center. Against the pin Bg5, Be7 unpins and prepares castling.",
                    "d5, e6 et Cf6 tiennent le centre. Contre le clouage Fg5, Fe7 décloue et prépare le roque.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqk2r/ppp1bppp/4pn2/3p2B1/2PP4/2N1P3/PP3PPP/R2QKBNR b KQkq - 0 5",
                t("Black to play: finish your development.", "Aux Noirs : termine ton développement."),
                listOf("e8g8", "g1f3", "h7h6", "g5h4", "b7b6"),
                t(
                    "Castle, ask the bishop with h6, then b6 and Bb7 develop your problem piece: the light-squared bishop.",
                    "Roque, questionne le fou avec h6, puis b6 et Fb7 développent ta pièce difficile : le fou de cases blanches.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bqkb1r/pppn1ppp/5n2/3N2B1/3P4/8/PP2PPPP/R2QKBNR b KQkq - 0 6",
                t("Black to play: White grabbed d5. Spring the Elephant trap.", "Aux Noirs : les Blancs ont pris d5. Déclenche le piège de l'éléphant."),
                listOf("f6d5", "g5d8", "f8b4"),
                t(
                    "Nxd5! gives the queen: after Bxd8 Bb4+ Qd2 Bxd2+ Kxd2 Kxd8, Black is a knight up. The knight on f6 was not really pinned.",
                    "Cxd5 ! donne la dame : après Fxd8 Fb4+ Dd2 Fxd2+ Rxd2 Rxd8, les Noirs ont un cavalier de plus. Le cavalier f6 n'était pas vraiment cloué.",
                ),
                hint = t("Ignore the pin and take back on d5.", "Ignore le clouage et reprends en d5."),
            ),
            FindMove(
                "rnbqkb1r/ppp2ppp/4pn2/3P4/3P4/2N5/PP2PPPP/R1BQKBNR b KQkq - 0 4",
                t("Black to play: the Exchange Variation.", "Aux Noirs : la variante d'échange."),
                listOf("e6d5", "c1g5", "f8e7", "e2e3", "c7c6", "f1d3", "b8d7"),
                t(
                    "Recapture with the e-pawn: your c8-bishop is free. c6 and Nbd7 make a solid setup.",
                    "Reprends avec le pion e : ton fou c8 est libéré. c6 et Cbd7 forment un dispositif solide.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/ppp1pppp/8/3p4/3P1B2/8/PPP1PPPP/RN1QKBNR b KQkq - 1 2",
                t("Black to play: meet the London System.", "Aux Noirs : affronte le système de Londres."),
                listOf("g8f6", "e2e3", "c7c5", "c2c3", "b8c6", "b1d2", "e7e6"),
                t(
                    "Nf6 and c5 hit the center at once. Nc6 and e6 complete a sound setup; ...Qb6 against b2 is a common idea.",
                    "Cf6 et c5 attaquent tout de suite le centre. Cc6 et e6 complètent un dispositif sain ; ...Db6 contre b2 est une idée fréquente.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkbnr/ppp1pppp/8/3p4/3P4/5N2/PPP1PPPP/RNBQKB1R b KQkq - 1 2",
                t("Black to play: White starts with Nf3.", "Aux Noirs : les Blancs commencent par Cf3."),
                listOf("g8f6", "c2c4", "e7e6", "b1c3", "f8e7"),
                t(
                    "The same setup: d5, Nf6, e6 and Be7. You reach the Queen's Gambit Declined again.",
                    "Le même dispositif : d5, Cf6, e6 et Fe7. Tu retrouves le gambit dame refusé.",
                ),
                repertoire = true,
            ),
            FindMove(
                "rnbqkb1r/ppp2ppp/4pn2/3p4/2PP4/5NP1/PP2PP1P/RNBQKB1R b KQkq - 0 4",
                t("Black to play: meet the Catalan.", "Aux Noirs : affronte la catalane."),
                listOf("f8e7", "f1g2", "e8g8", "e1g1", "d5c4"),
                t(
                    "Develop and castle, then take on c4 when White castles. Try to keep the pawn with ...a6 and ...b5.",
                    "Développe et roque, puis prends en c4 quand les Blancs roquent. Essaie de garder le pion avec ...a6 et ...b5.",
                ),
                repertoire = true,
            ),
            FindMove(
                "r1bq1rk1/pp1nbppp/2p1pn2/3p2B1/2PP4/2NBPN2/PP3PPP/2RQK2R b K - 1 8",
                t("Black to play: free your position.", "Aux Noirs : libère ta position."),
                listOf("d5c4", "d3c4", "f6d5"),
                t(
                    "dxc4 when White's bishop has moved, then Nd5: trade pieces to free your game before ...e5.",
                    "dxc4 quand le fou blanc a déjà bougé, puis Cd5 : échange des pièces pour te libérer avant ...e5.",
                ),
                repertoire = true,
            ),
            Show(
                "rnbq1rk1/p1p1bpp1/1p2p2p/3n4/3P3B/2N1PN2/PP3PPP/R2QKB1R w KQ - 0 9",
                t(
                    "In the Queen's Gambit Declined, your plan is to trade pieces, then free your game with ...c5. Your light-squared bishop comes out on b7.",
                    "Dans le gambit dame refusé, ton plan est d'échanger des pièces puis de te libérer avec ...c5. Ton fou de cases blanches sort en b7.",
                ),
                arrows = listOf("c7c5", "c8b7"),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
