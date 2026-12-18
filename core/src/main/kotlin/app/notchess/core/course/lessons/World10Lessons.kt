package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 10: the complete player. */
internal val world10Lessons: List<Lesson> = listOf(
    // Prophylaxis
    Lesson(
        "w10-01",
        listOf(
            Show(
                fen = "r1bq1rk1/ppp2ppp/2n5/1B1p4/3Pp1n1/2N1P3/PPPN1PP1/R1BQ1R1K w - - 2 3",
                text = t("Prophylaxis: before your own plan, ask what your opponent wants. Here Black wants Qh4+ and Qh2#. A threat like that comes first.", "La prophylaxie : avant ton plan, demande-toi ce que veut l'adversaire. Ici, les Noirs veulent Dh4+ et Dh2#. Une telle menace passe avant tout."),
                arrows = listOf("d8h4", "h4h2"),
            ),
            FindMove(
                fen = "r1bq1rk1/ppp2ppp/2n5/1B1p4/3Pp1n1/2N1P3/PPPN1PP1/R1BQ1R1K w - - 2 3",
                prompt = t("White to play: stop Black's idea.", "Aux Blancs : empêche l'idée noire."),
                line = listOf("g2g3"),
                explanation = t("g3! takes h4 from the queen. Now the knight on g4 is out on a limb and White is better. Qxg4? Bxg4 loses the queen.", "g3 ! enlève h4 à la dame. Le cavalier g4 est alors isolé et les Blancs sont mieux. Dxg4 ? Fxg4 perd la dame."),
                hint = t("Which square does the queen need?", "De quelle case la dame a-t-elle besoin ?"),
            ),
            FindMove(
                fen = "r1bq1r1k/pppn1pp1/2n1p3/3pP1N1/1b1P4/2N5/PPP2PPP/R1BQ1RK1 b - - 2 3",
                prompt = t("Black to play: what does White want? Stop it.", "Aux Noirs : que veulent les Blancs ? Empêche-le."),
                line = listOf("g7g6"),
                explanation = t("g6! White wanted Qh5+ and Qh7#. Now h5 and h7 are covered, and Black keeps the extra piece.", "g6 ! Les Blancs voulaient Dh5+ et Dh7#. Maintenant h5 et h7 sont couverts, et les Noirs gardent la pièce de plus."),
                hint = t("Guard h5 with a pawn.", "Contrôle h5 avec un pion."),
            ),
            Show(
                fen = "r1b1k1nr/p2p1ppp/n2B4/1p1NPN1P/6P1/3P1Q2/P1P1K3/q5b1 b kq - 2 21",
                text = t("The Immortal Game, but Black to move. Black is a queen and two rooks up. What does White want? Nxg7+ Kd8 Qf6+! Nxf6 Be7#.", "L'Immortelle, mais avec le trait aux Noirs. Ils ont une dame et deux tours de plus. Que veulent les Blancs ? Cxg7+ Rd8 Df6+ ! Cxf6 Fe7#."),
                arrows = listOf("f5g7", "f3f6", "d6e7"),
            ),
            FindMove(
                fen = "r1b1k1nr/p2p1ppp/n2B4/1p1NPN1P/6P1/3P1Q2/P1P1K3/q5b1 b kq - 2 21",
                prompt = t("Black to play: stop the mate.", "Aux Noirs : empêche le mat."),
                line = listOf("f7f6"),
                explanation = t("f6! blocks the queen and gives the king f7. Material only counts if you survive.", "f6 ! bloque la dame et donne f7 au roi. Le matériel ne compte que si tu survis."),
                hint = t("Block the queen's path to f6.", "Bloque la route de la dame vers f6."),
            ),
            FindMove(
                fen = "r2qrb1k/1p1b2p1/p3p1Qp/7n/3pN3/1B6/PPP4P/1K3RR1 b - - 0 24",
                prompt = t("Black to play: White threatens Ng5. Stop it.", "Aux Noirs : les Blancs menacent Cg5. Empêche-le."),
                line = listOf("d8h4"),
                explanation = t("Qh4! guards g5 and the knight on h5, and hits e4. Spassky's Ng5!! no longer works.", "Dh4 ! garde g5 et le cavalier h5, et attaque e4. Le Cg5 !! de Spassky ne marche plus."),
                hint = t("Cover g5 and h5 at once.", "Couvre g5 et h5 à la fois."),
            ),
            FindMove(
                fen = "r1b1kbnr/pppp1ppp/2n5/4P3/8/5N2/PqPBPPPP/RN1QKB1R w KQkq - 0 6",
                prompt = t("White to play: Black wants Bb4. Stop the trap.", "Aux Blancs : les Noirs veulent Fb4. Évite le piège."),
                line = listOf("b1c3"),
                explanation = t("Nc3! develops, and Rb1 next chases the queen. Bc3? runs into Bb4!, pinning the bishop to the king, and White loses material.", "Cc3 ! développe, et Tb1 chassera ensuite la dame. Fc3 ? se heurte à Fb4 !, qui cloue le fou sur le roi, et les Blancs perdent du matériel."),
                hint = t("Develop a piece that also defends.", "Développe une pièce qui défend aussi."),
            ),
            Show(
                fen = "3r2k1/p4ppp/1q6/8/8/2R1P3/P3QPPP/6K1 w - - 0 29",
                text = t("Quiet prophylaxis: h3 gives the king air and kills every back-rank trick for the rest of the game. Petrosian and Karpov won many games with such moves.", "Prophylaxie tranquille : h3 donne de l'air au roi et tue les pièges du couloir pour toute la partie. Petrossian et Karpov ont gagné ainsi."),
                arrows = listOf("h2h3"),
                highlights = listOf("e1", "f1"),
            ),
        ),
    ),
    // Initiative and compensation
    Lesson(
        "w10-02",
        listOf(
            Show(
                fen = "rn1qkb1r/ppp2ppp/5n2/4p3/2B1P3/5Q2/PPP2PPP/RNB1K2R w KQkq - 2 7",
                text = t("Morphy, Opera game, 1858. White is ahead in development. The initiative is a lead in time: use it before Black catches up.", "Morphy, partie de l'Opéra, 1858. Les Blancs sont en avance de développement. L'initiative est une avance de temps : utilise-la avant que les Noirs ne rattrapent."),
            ),
            FindMove(
                fen = "rn1qkb1r/ppp2ppp/5n2/4p3/2B1P3/5Q2/PPP2PPP/RNB1K2R w KQkq - 2 7",
                prompt = t("White to play: make a double attack.", "Aux Blancs : fais une double attaque."),
                line = listOf("f3b3"),
                explanation = t("Qb3! hits f7 and b7 at once. Black must defend instead of developing.", "Db3 ! attaque f7 et b7 à la fois. Les Noirs doivent défendre au lieu de se développer."),
                hint = t("Target f7 and b7.", "Vise f7 et b7."),
            ),
            FindMove(
                fen = "rn2kb1r/p3qppp/2p2n2/1p2p1B1/2B1P3/1QN5/PPP2PPP/R3K2R w KQkq - 0 10",
                prompt = t("White to play: keep the initiative.", "Aux Blancs : garde l'initiative."),
                line = listOf("c3b5"),
                explanation = t("Nxb5! gives a piece for two pawns, but cxb5 Bxb5+ pins Black, whose king and pieces are stuck.", "Cxb5 ! donne une pièce pour deux pions, mais cxb5 Fxb5+ cloue les Noirs, dont le roi et les pièces sont bloqués."),
                hint = t("Don't retreat: sacrifice.", "Ne recule pas : sacrifie."),
            ),
            Show(
                fen = "r3kb1r/p2nqppp/5n2/1B2p1B1/4P3/1Q6/PPP2PPP/R3K2R w KQkq - 1 12",
                text = t("Compensation: White is a piece down, yet every white piece attacks, the d7 knight is pinned and the black king can't castle. Bring in the last piece.", "Compensation : les Blancs ont une pièce de moins, mais chaque pièce blanche attaque, le cavalier d7 est cloué et le roi noir ne peut pas roquer. Fais entrer la dernière pièce."),
                highlights = listOf("d7", "e8"),
            ),
            FindMove(
                fen = "r3kb1r/p2nqppp/5n2/1B2p1B1/4P3/1Q6/PPP2PPP/R3K2R w KQkq - 1 12",
                prompt = t("White to play: bring in the last piece.", "Aux Blancs : fais entrer la dernière pièce."),
                line = listOf("e1c1"),
                explanation = t("O-O-O! The rook joins the attack on d7 with gain of time. Every white piece now works.", "O-O-O ! La tour rejoint l'attaque sur d7 avec gain de temps. Toutes les pièces blanches travaillent."),
                hint = t("Castle towards the action.", "Roque du côté de l'action."),
            ),
            FindMove(
                fen = "4kb1r/p2rqppp/5n2/1B2p1B1/4P3/1Q6/PPP2PPP/2K4R w k - 0 14",
                prompt = t("White to play: keep up the pressure.", "Aux Blancs : maintiens la pression."),
                line = listOf("h1d1"),
                explanation = t("Rd1! White gave a rook on d7; now the other rook hits the pinned rook on d7 again. Black can't untangle.", "Td1 ! Les Blancs ont donné une tour en d7 ; l'autre tour attaque de nouveau la tour clouée en d7. Les Noirs ne peuvent pas se dégager."),
                hint = t("Add another attacker on d7.", "Ajoute un attaquant sur d7."),
            ),
            Show(
                fen = "rnbqkbnr/pppp1p1p/8/8/2B1Pp2/5Q2/PPPP2PP/RNB2RK1 b kq - 0 6",
                text = t("The Muzio gambit: White gave a whole knight for a lead in development and the open f-file. That's compensation: time and activity instead of material.", "Le gambit Muzio : les Blancs ont donné un cavalier pour l'avance de développement et la colonne f ouverte. C'est la compensation : temps et activité contre matériel."),
                arrows = listOf("f3f7", "c4f7"),
                highlights = listOf("f7"),
            ),
            PlayOut(
                fen = "3rkb1r/p2nqppp/5n2/1B2p1B1/4P3/1Q6/PPP2PPP/2KR3R w k - 2 13",
                prompt = t("White to play: finish Morphy's attack.", "Aux Blancs : termine l'attaque de Morphy."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 20,
            ),
        ),
    ),
    // Managing your clock
    Lesson(
        "w10-04",
        listOf(
            Show(
                fen = "r1bqkbnr/pppp1ppp/2n5/1B2p3/4P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3",
                text = t("Play the moves you know quickly, like this Ruy Lopez. Save your time for the moments that matter: new positions, captures, sacrifices.", "Joue vite les coups que tu connais, comme cette partie espagnole. Garde ton temps pour les moments importants : positions nouvelles, prises, sacrifices."),
            ),
            Show(
                fen = "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 3 3",
                text = t("Even in blitz, a two-second check: what does he threaten? Here Nf6?? loses to Qxf7#. Look at his checks, captures and threats every move.", "Même en blitz, deux secondes de contrôle : que menace-t-il ? Ici Cf6 ?? perd sur Dxf7#. Regarde ses échecs, prises et menaces à chaque coup."),
                arrows = listOf("h5f7", "c4f7"),
                highlights = listOf("f7"),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1",
                prompt = t("White to play: one second left. Mate!", "Aux Blancs : il te reste une seconde. Mat !"),
                line = listOf("a1a8"),
                explanation = t("Ra8#. In time trouble, look for checks first: they are the fastest way to win.", "Ta8#. En zeitnot, cherche d'abord les échecs : c'est la façon la plus rapide de gagner."),
                hint = t("The back rank.", "La dernière rangée."),
            ),
            Show(
                fen = "8/5pk1/6p1/8/8/6P1/5PK1/8 w - - 0 1",
                text = t("With little time in a quiet position, play simple safe moves and use the increment. Don't start complications you can't calculate.", "Avec peu de temps dans une position calme, joue des coups simples et sûrs et profite de l'incrément. Ne lance pas de complications incalculables."),
            ),
            FindMove(
                fen = "r5k1/5ppp/8/8/8/8/1Q3PPP/1R4K1 w - - 0 1",
                prompt = t("White to play: short on time: mate in 2.", "Aux Blancs : peu de temps : mat en 2."),
                line = listOf("b2b8", "a8b8", "b1b8"),
                explanation = t("Qb8+! Rxb8 Rxb8#. Checks first, even when the clock is ticking.", "Db8+ ! Txb8 Txb8#. Les échecs d'abord, même quand la pendule tourne."),
                hint = t("Sacrifice on b8.", "Sacrifie en b8."),
            ),
            Show(
                fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                text = t("A simple plan for a 15-minute game: about a third of your time for the opening and early middlegame, and always keep a reserve for the end.", "Un plan simple pour une partie de 15 minutes : environ un tiers du temps pour l'ouverture et le début du milieu, et garde toujours une réserve pour la fin."),
            ),
        ),
    ),
    // Preparing for an opponent
    Lesson(
        "w10-05",
        listOf(
            Show(
                fen = "rnbqkbnr/pp1ppppp/2p5/8/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                text = t("Before a game, look at your opponent's games. If he always plays the Caro-Kann, prepare a line and learn its traps.", "Avant une partie, regarde les parties de ton adversaire. S'il joue toujours la Caro-Kann, prépare une ligne et apprends ses pièges."),
            ),
            FindMove(
                fen = "r1bqkb1r/pp1npppp/2p2n2/8/3PN3/8/PPP1QPPP/R1B1KBNR w KQkq - 3 6",
                prompt = t("White to play: punish the routine move.", "Aux Blancs : punis le coup automatique."),
                line = listOf("e4d6"),
                explanation = t("Nd6#! The e7 pawn is pinned by the queen, so it can't take. A trap worth knowing before the game.", "Cd6# ! Le pion e7 est cloué par la dame, il ne peut pas prendre. Un piège à connaître avant la partie."),
                hint = t("A knight check that is mate.", "Un échec de cavalier qui est mat."),
            ),
            Show(
                fen = "rnbqkbnr/pppp1ppp/8/4p3/3P4/8/PPP1PPPP/RNBQKBNR w KQkq - 0 2",
                text = t("If your opponent likes the Englund gambit (1.d4 e5), learn the main line and its traps for both sides. Then you play fast and he has to think.", "Si ton adversaire aime le gambit Englund (1.d4 e5), apprends la ligne principale et ses pièges des deux côtés. Tu joues vite, lui doit réfléchir."),
            ),
            FindMove(
                fen = "r1b1kbnr/pppp1ppp/2n5/4P3/8/2B2N2/PqP1PPPP/RN1QKB1R b KQkq - 1 6",
                prompt = t("Black to play: spring the Englund trap.", "Aux Noirs : déclenche le piège de l'Englund."),
                line = listOf("f8b4"),
                explanation = t("Bb4! pins the c3 bishop. Qd2 Bxc3 Qxc3 Qc1# is the famous finish.", "Fb4 ! cloue le fou c3. Dd2 Fxc3 Dxc3 Dc1# est la fin célèbre."),
                hint = t("Pin the bishop to the queen.", "Cloue le fou sur la dame."),
            ),
            Show(
                fen = "r1bqkb1r/pppn1ppp/4pn2/3p2B1/2PP4/2N5/PP2PPPP/R2QKBNR w KQkq - 3 5",
                text = t("Know the traps of your own lines too. This Queen's Gambit position hides one: after cxd5 exd5, the d5 pawn is poisoned.", "Connais aussi les pièges de tes propres lignes. Cette position du Gambit dame en cache un : après cxd5 exd5, le pion d5 est empoisonné."),
                highlights = listOf("d5"),
            ),
            FindMove(
                fen = "r1bqkb1r/pppn1ppp/5n2/3N2B1/3P4/8/PP2PPPP/R2QKBNR b KQkq - 0 6",
                prompt = t("Black to play: punish Nxd5.", "Aux Noirs : punis Cxd5."),
                line = listOf("f6d5"),
                explanation = t("Nxd5! gives the queen: Bxd8 Bb4+ Qd2 Bxd2+ Kxd2 Kxd8 and Black is a piece up. The Elephant trap.", "Cxd5 ! donne la dame : Fxd8 Fb4+ Dd2 Fxd2+ Rxd2 Rxd8 et les Noirs ont une pièce de plus. Le piège de l'éléphant."),
                hint = t("Let the queen go.", "Laisse partir la dame."),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
