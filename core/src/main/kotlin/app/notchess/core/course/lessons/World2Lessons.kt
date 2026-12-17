package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 2: the basic checkmates, with the authored practice stages w02-02, w02-04 and w02-06. */
internal val world2Lessons: List<Lesson> = listOf(
    // w02-01: The ladder mate
    Lesson(
        "w02-01",
        listOf(
            Show(
                fen = "8/8/8/4k3/R7/7R/8/6K1 w - - 0 1",
                text = t(
                    "Ladder mate: one rook walls off a rank, the other checks on the next one. Rank after rank, the king is pushed to the edge.",
                    "Le mat de l'escalier : une tour barre une rangée, l'autre fait échec sur la suivante. Rangée après rangée, le roi recule jusqu'au bord.",
                ),
                arrows = listOf("a4h4", "h3h5"),
            ),
            FindMove(
                fen = "3k4/R7/8/8/8/8/8/1R4K1 w - - 0 1",
                prompt = t(
                    "Mate in 1. The a7 rook already walls off the 7th rank.",
                    "Mat en 1. La tour a7 barre déjà la 7e rangée.",
                ),
                line = listOf("b1b8"),
                explanation = t(
                    "Rb8#: one rook holds the 7th rank, the other checks on the 8th. The king has nowhere to go.",
                    "Tb8# : une tour tient la 7e rangée, l'autre fait échec sur la 8e. Le roi n'a plus de case.",
                ),
                hint = t("Check on the last rank.", "Fais échec sur la dernière rangée."),
            ),
            FindMove(
                fen = "8/4k3/R7/8/8/8/8/1R4K1 w - - 0 1",
                prompt = t("Mate in 2: climb the ladder.", "Mat en 2 : monte l'escalier."),
                line = listOf("b1b7", "e7d8", "a6a8"),
                explanation = t(
                    "Rb7+ pushes the king to the last rank, then Ra8#. The two rooks take turns.",
                    "Tb7+ repousse le roi sur la dernière rangée, puis Ta8#. Les deux tours jouent chacune leur tour.",
                ),
                hint = t(
                    "Check with the rook that is not holding the wall.",
                    "Fais échec avec la tour qui ne tient pas le mur.",
                ),
            ),
            FindMove(
                fen = "8/5k2/6R1/8/8/8/1RK5/8 w - - 0 1",
                prompt = t(
                    "The king attacks your rook. Keep the wall and mate in 3.",
                    "Le roi attaque ta tour. Garde le mur et mate en 3.",
                ),
                line = listOf("g6a6", "f7e7", "b2b7", "e7d8", "a6a8"),
                explanation = t(
                    "Ra6! keeps the wall on the 6th rank, far from the king. Then Rb7+ and Ra8#.",
                    "Ta6 ! garde le mur sur la 6e rangée, loin du roi. Puis Tb7+ et Ta8#.",
                ),
                hint = t(
                    "Slide the attacked rook far along its rank.",
                    "Fais glisser la tour attaquée loin sur sa rangée.",
                ),
            ),
            FindMove(
                fen = "8/8/6k1/R7/8/2RK4/8/8 w - - 0 1",
                prompt = t("Mate in 3 with the ladder.", "Mat en 3 avec l'escalier."),
                line = listOf("c3c6", "g6f7", "a5a7", "f7e8", "c6c8"),
                explanation = t(
                    "Rc6+, Ra7+, Rc8#: each check pushes the king up one rank while the other rook keeps the wall.",
                    "Tc6+, Ta7+, Tc8# : chaque échec fait monter le roi d'une rangée, l'autre tour garde le mur.",
                ),
                hint = t("Start with a check on the 6th rank.", "Commence par un échec sur la 6e rangée."),
            ),
            PlayOut(
                fen = "8/8/8/4k3/8/8/8/R5RK w - - 0 1",
                prompt = t("Mate the king with your two rooks.", "Mate le roi avec tes deux tours."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
        ),
    ),
    // w02-02: The ladder, solo
    Lesson(
        "w02-02",
        listOf(
            PlayOut(
                fen = "8/8/8/3k4/8/8/8/R3K2R w - - 0 1",
                prompt = t("Mate with your two rooks.", "Mate avec tes deux tours."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/2k5/8/8/8/6R1/5RK1 w - - 0 1",
                prompt = t("Mate with your two rooks.", "Mate avec tes deux tours."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/5k2/8/8/8/8/8/1R1R2K1 w - - 0 1",
                prompt = t("Mate with your two rooks.", "Mate avec tes deux tours."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/8/8/4k3/8/8/Q5RK w - - 0 1",
                prompt = t("Mate with your queen and rook.", "Mate avec ta dame et ta tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/8/8/8/2k5/8/R3K2R w - - 0 1",
                prompt = t("Mate with your two rooks.", "Mate avec tes deux tours."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/8/5k2/8/8/1R6/Q5K1 w - - 0 1",
                prompt = t("Mate with your queen and rook.", "Mate avec ta dame et ta tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
        ),
    ),
    // w02-03: King and queen mate
    Lesson(
        "w02-03",
        listOf(
            Show(
                fen = "8/8/8/4k3/2Q5/8/8/4K3 w - - 0 1",
                text = t(
                    "A knight's jump away, the queen locks the king in a box: here it can't cross the 4th rank or the c-file. Shrink the box.",
                    "À un saut de cavalier, la dame enferme le roi dans une boîte : ici, il ne franchit ni la 4e rangée, ni la colonne c. Réduis la boîte.",
                ),
                arrows = listOf("c4h4", "c4c8"),
            ),
            FindMove(
                fen = "6k1/8/6K1/8/8/8/8/4Q3 w - - 0 1",
                prompt = t("Mate in 1.", "Mat en 1."),
                line = listOf("e1e8"),
                explanation = t(
                    "Qe8#: your king covers f7, g7 and h7, the queen checks along the last rank.",
                    "De8# : ton roi contrôle f7, g7 et h7, la dame fait échec sur la dernière rangée.",
                ),
                hint = t("Your king guards the 7th rank.", "Ton roi garde la 7e rangée."),
            ),
            FindMove(
                fen = "8/6Q1/8/8/8/5K2/7k/8 w - - 0 1",
                prompt = t("Mate in 1.", "Mat en 1."),
                line = listOf("g7g2"),
                explanation = t(
                    "Qg2#: the queen touches the king, and your king protects her.",
                    "Dg2# : la dame touche le roi, et ton roi la protège.",
                ),
                hint = t("Put the queen right next to the king.", "Mets la dame juste à côté du roi."),
            ),
            FindMove(
                fen = "8/8/6Q1/k7/8/2K5/8/8 w - - 0 1",
                prompt = t("Mate in 2. Careful: no stalemate!", "Mat en 2. Attention : pas de pat !"),
                line = listOf("c3c4", "a5a4", "g6a6"),
                explanation = t(
                    "Qc6? would be stalemate: Black has no legal move but isn't in check. Kc4 first, then Qa6#.",
                    "Dc6 ? serait pat : les Noirs n'ont aucun coup mais ne sont pas en échec. D'abord Rc4, puis Da6#.",
                ),
                hint = t("Bring your king closer first.", "Rapproche d'abord ton roi."),
            ),
            FindMove(
                fen = "2k5/8/4K3/8/1Q6/8/8/8 w - - 0 1",
                prompt = t(
                    "Mate in 2: the queen holds the box, bring your king.",
                    "Mat en 2 : la dame tient la boîte, amène ton roi.",
                ),
                line = listOf("e6d6", "c8d8", "b4b8"),
                explanation = t(
                    "Kd6 takes away c7, d7 and e7. The king must go to d8, then Qb8#.",
                    "Rd6 enlève c7, d7 et e7. Le roi doit aller en d8, puis Db8#.",
                ),
                hint = t("Your king goes to the 6th rank.", "Ton roi va sur la 6e rangée."),
            ),
            FindMove(
                fen = "4k3/7Q/8/8/5K2/8/8/8 w - - 0 1",
                prompt = t("Mate in 3: walk your king up.", "Mat en 3 : fais monter ton roi."),
                line = listOf("f4e5", "e8d8", "e5d6", "d8c8", "h7c7"),
                explanation = t(
                    "The queen on the 7th rank keeps the king on the edge. Ke5, Kd6, then Qc7#.",
                    "La dame sur la 7e rangée garde le roi au bord. Re5, Rd6, puis Dc7#.",
                ),
                hint = t(
                    "The queen is already in place: move your king.",
                    "La dame est déjà en place : bouge ton roi.",
                ),
                alsoAccepted = listOf("f4f5"),
            ),
            FindMove(
                fen = "7Q/8/1k6/3K4/8/8/8/8 w - - 0 1",
                prompt = t("Mate in 3.", "Mat en 3."),
                line = listOf("h8b8", "b6a5", "d5c5", "a5a4", "b8b4"),
                explanation = t(
                    "Qb8+ drives the king to the edge, Kc5 comes close, and Qb4# finishes.",
                    "Db8+ repousse le roi au bord, Rc5 s'approche, et Db4# conclut.",
                ),
                hint = t(
                    "Start with a check that pushes the king back.",
                    "Commence par un échec qui fait reculer le roi.",
                ),
            ),
            PlayOut(
                fen = "8/8/8/4k3/8/8/8/3QK3 w - - 0 1",
                prompt = t("Mate with king and queen. No stalemate!", "Mate avec roi et dame. Pas de pat !"),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
        ),
    ),
    // w02-04: King and queen mate, solo
    Lesson(
        "w02-04",
        listOf(
            PlayOut(
                fen = "8/8/3k4/8/8/8/8/4K2Q w - - 0 1",
                prompt = t("Mate with king and queen.", "Mate avec roi et dame."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/8/8/8/2k5/8/4K2Q w - - 0 1",
                prompt = t("Mate with king and queen.", "Mate avec roi et dame."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "1k6/8/8/8/8/8/8/Q3K3 w - - 0 1",
                prompt = t("Mate with king and queen.", "Mate avec roi et dame."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/8/8/4k3/8/8/Q6K w - - 0 1",
                prompt = t("Mate with king and queen.", "Mate avec roi et dame."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/6k1/8/8/8/8/8/K6Q w - - 0 1",
                prompt = t("Mate with king and queen.", "Mate avec roi et dame."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
            PlayOut(
                fen = "8/8/3Q4/8/8/8/5k2/1K6 w - - 0 1",
                prompt = t("Mate with king and queen.", "Mate avec roi et dame."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 30,
            ),
        ),
    ),
    // w02-05: King and rook mate
    Lesson(
        "w02-05",
        listOf(
            Show(
                fen = "8/8/8/4k3/8/8/8/3R2K1 w - - 0 1",
                text = t(
                    "The rook cuts the king off: here it can't cross the d-file. The rook alone can't mate: your king must come and help.",
                    "La tour coupe le roi : ici, il ne franchit pas la colonne d. Seule, la tour ne mate pas : ton roi doit venir l'aider.",
                ),
                arrows = listOf("d1d8"),
            ),
            FindMove(
                fen = "3k4/8/1R1K4/8/8/8/8/8 w - - 0 1",
                prompt = t("Mate in 1.", "Mat en 1."),
                line = listOf("b6b8"),
                explanation = t(
                    "Rb8#: the kings face each other, so a rook check on the edge is mate.",
                    "Tb8# : les rois se font face, alors un échec de la tour sur le bord est mat.",
                ),
                hint = t("Your king already guards the 7th rank.", "Ton roi garde déjà la 7e rangée."),
            ),
            FindMove(
                fen = "7k/8/6K1/8/8/8/8/R7 w - - 0 1",
                prompt = t("Mate in 1.", "Mat en 1."),
                line = listOf("a1a8"),
                explanation = t(
                    "Ra8#: in the corner, your king on g6 covers g7 and h7.",
                    "Ta8# : dans le coin, ton roi en g6 contrôle g7 et h7.",
                ),
                hint = t("Check along the last rank.", "Fais échec sur la dernière rangée."),
            ),
            FindMove(
                fen = "2k5/8/3K4/8/6R1/8/8/8 w - - 0 1",
                prompt = t("Mate in 2. A quiet rook move does it.", "Mat en 2. Un coup de tour tranquille suffit."),
                line = listOf("g4b4", "c8d8", "b4b8"),
                explanation = t(
                    "Rb4! The king's only move is d8, in front of your king. Then Rb8#.",
                    "Tb4 ! Le roi n'a plus que d8, face à ton roi. Puis Tb8#.",
                ),
                hint = t("Take the b-file away from the king.", "Prends la colonne b au roi."),
            ),
            FindMove(
                fen = "2k5/8/1R6/4K3/8/8/8/8 w - - 0 1",
                prompt = t("Mate in 2: bring your king.", "Mat en 2 : amène ton roi."),
                line = listOf("e5d6", "c8d8", "b6b8"),
                explanation = t(
                    "Kd6 leaves the king only d8, facing yours. Then Rb8#.",
                    "Rd6 ne laisse au roi que d8, face au tien. Puis Tb8#.",
                ),
                hint = t("Put your king in front of the black king.", "Place ton roi face au roi noir."),
            ),
            FindMove(
                fen = "8/8/8/8/2K4R/8/8/2k5 w - - 0 1",
                prompt = t("Mate in 3.", "Mat en 3."),
                line = listOf("c4c3", "c1b1", "h4a4", "b1c1", "a4a1"),
                explanation = t(
                    "Kc3 keeps the king on the edge. Ra4 takes the a-file, so it must go back to c1, facing yours: Ra1#.",
                    "Rc3 garde le roi au bord. Ta4 prend la colonne a : il doit revenir en c1, face au tien. Ta1#.",
                ),
                hint = t("Bring your king in front of the black king.", "Amène ton roi face au roi noir."),
            ),
            FindMove(
                fen = "3k4/8/8/3K4/8/8/8/5R2 w - - 0 1",
                prompt = t("Mate in 3.", "Mat en 3."),
                line = listOf("d5d6", "d8c8", "f1b1", "c8d8", "b1b8"),
                explanation = t(
                    "Kd6, then Rb1! takes the b-file. The king must step back in front of yours: Rb8#.",
                    "Rd6, puis Tb1 ! prend la colonne b. Le roi doit revenir face au tien : Tb8#.",
                ),
                hint = t("First put your king in front of the black king.", "Place d'abord ton roi face au roi noir."),
            ),
            PlayOut(
                fen = "8/8/8/4k3/8/8/8/R3K3 w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
        ),
    ),
    // w02-06: King and rook mate, solo
    Lesson(
        "w02-06",
        listOf(
            PlayOut(
                fen = "8/8/2k5/8/8/8/8/5RK1 w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
            PlayOut(
                fen = "8/8/8/8/8/5k2/8/K6R w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
            PlayOut(
                fen = "7k/8/8/8/8/8/8/K2R4 w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
            PlayOut(
                fen = "8/8/8/3k4/8/8/8/6KR w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
            PlayOut(
                fen = "8/8/8/8/3k4/8/8/R6K w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
            PlayOut(
                fen = "8/1R6/8/8/8/5k2/8/2K5 w - - 0 1",
                prompt = t("Mate with king and rook.", "Mate avec roi et tour."),
                goal = PlayGoal.MATE,
                engineElo = 1500,
                maxMoves = 35,
            ),
        ),
    ),
    // w02-07: The back-rank mate
    Lesson(
        "w02-07",
        listOf(
            Show(
                fen = "6k1/5ppp/8/8/8/8/5PPP/3r2K1 w - - 0 1",
                text = t(
                    "Back-rank mate: the king is locked in by its own pawns, and a rook checks along the last rank.",
                    "Le mat du couloir : le roi est enfermé par ses propres pions, et une tour fait échec sur la dernière rangée.",
                ),
                arrows = listOf("d1g1"),
                highlights = listOf("f2", "g2", "h2"),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/8/1q3PPP/3R2K1 w - - 0 1",
                prompt = t("Mate in 1.", "Mat en 1."),
                line = listOf("d1d8"),
                explanation = t(
                    "Rd8#: the black king is shut in by its own pawns.",
                    "Td8# : le roi noir est enfermé par ses propres pions.",
                ),
                hint = t("Look at the last rank.", "Regarde la dernière rangée."),
            ),
            FindMove(
                fen = "2r3k1/5ppp/q7/3Q4/8/8/5PPP/3R2K1 w - - 0 1",
                prompt = t(
                    "Mate in 2. The c8 rook guards the back rank.",
                    "Mat en 2. La tour c8 garde la dernière rangée.",
                ),
                line = listOf("d5d8", "c8d8", "d1d8"),
                explanation = t(
                    "Qd8+! Rxd8 forced, then Rxd8#. The queen dragged the only defender away.",
                    "Dd8+ ! Txd8 forcé, puis Txd8#. La dame a attiré le seul défenseur.",
                ),
                hint = t("Sacrifice the queen on d8.", "Sacrifie la dame en d8."),
            ),
            FindMove(
                fen = "4r1k1/3q1ppp/8/8/8/8/4RPPP/4R1K1 w - - 0 1",
                prompt = t(
                    "Mate in 2. Count attackers and defenders on e8.",
                    "Mat en 2. Compte attaquants et défenseurs en e8.",
                ),
                line = listOf("e2e8", "d7e8", "e1e8"),
                explanation = t(
                    "Rxe8+ Qxe8 Rxe8#: two attackers beat two defenders, because the last capture is mate.",
                    "Txe8+ Dxe8 Txe8# : deux attaquants battent deux défenseurs, car la dernière prise est mat.",
                ),
                hint = t("Start by taking on e8.", "Commence par prendre en e8."),
            ),
            Show(
                fen = "6k1/5ppp/8/8/8/7P/5PP1/3r2K1 w - - 0 1",
                text = t(
                    "The cure: luft. With h3 played, the same check is no longer mate: the king steps to h2.",
                    "Le remède : une case de fuite. Avec h3 déjà joué, le même échec n'est plus mat : le roi va en h2.",
                ),
                arrows = listOf("g1h2"),
                highlights = listOf("h2"),
            ),
            FindMove(
                fen = "6k1/5ppp/8/8/8/4r3/2R1rPPP/4Q1K1 w - - 0 1",
                prompt = t("Mate in 3 along the back rank.", "Mat en 3 sur la dernière rangée."),
                line = listOf("c2c8", "e3e8", "c8e8", "e2e8", "e1e8"),
                explanation = t(
                    "Rc8+ Re8 Rxe8+ Rxe8 Qxe8#: every block on the back rank is taken, and the last one with mate.",
                    "Tc8+ Te8 Txe8+ Txe8 Dxe8# : chaque pièce qui s'interpose est prise, la dernière avec mat.",
                ),
                hint = t("Check on c8 first.", "Fais d'abord échec en c8."),
            ),
        ),
    ),
    // w02-09: Mate in 2
    Lesson(
        "w02-09",
        listOf(
            Show(
                fen = "6rk/5Npp/8/8/8/8/5PPP/6K1 b - - 0 1",
                text = t(
                    "Smothered mate: the king is walled in by its own pieces, and a knight checks. Many mates in 2 start with a sacrifice.",
                    "Le mat à l'étouffée : le roi est emmuré par ses propres pièces, et un cavalier fait échec. Beaucoup de mats en 2 commencent par un sacrifice.",
                ),
                highlights = listOf("h8"),
            ),
            FindMove(
                fen = "5r1k/6pp/7N/3Q4/8/8/5PPP/6K1 w - - 0 1",
                prompt = t("Mate in 2.", "Mat en 2."),
                line = listOf("d5g8", "f8g8", "h6f7"),
                explanation = t(
                    "Qg8+! The rook must take and walls its own king in: Nf7#, smothered mate.",
                    "Dg8+ ! La tour doit prendre et emmure son propre roi : Cf7#, mat à l'étouffée.",
                ),
                hint = t("Sacrifice the queen on g8.", "Sacrifie la dame en g8."),
            ),
            FindMove(
                fen = "r5k1/p4p1p/5Pp1/8/8/8/5PPP/2Q3K1 w - - 0 1",
                prompt = t(
                    "Mate in 2. The first move is not a check.",
                    "Mat en 2. Le premier coup n'est pas un échec.",
                ),
                line = listOf("c1h6", "a8e8", "h6g7"),
                explanation = t(
                    "Qh6! threatens Qg7#, and Black can't stop it. The f6 pawn guards g7.",
                    "Dh6 ! menace Dg7#, et les Noirs ne peuvent rien. Le pion f6 protège g7.",
                ),
                hint = t("Prepare a mate on g7.", "Prépare un mat en g7."),
            ),
            FindMove(
                fen = "5r1k/4Nppp/8/7Q/8/3R4/5PPP/6K1 w - - 0 1",
                prompt = t("Mate in 2.", "Mat en 2."),
                line = listOf("h5h7", "h8h7", "d3h3"),
                explanation = t(
                    "Qxh7+! Kxh7, then Rh3#. The e7 knight covers g6 and g8.",
                    "Dxh7+ ! Rxh7, puis Th3#. Le cavalier e7 contrôle g6 et g8.",
                ),
                hint = t("Open the h-file for your rook.", "Ouvre la colonne h pour ta tour."),
            ),
            FindMove(
                fen = "2kr3r/pp1n1ppp/2n5/8/5B2/5Q2/4BPPP/6K1 w - - 0 1",
                prompt = t("Mate in 2.", "Mat en 2."),
                line = listOf("f3c6", "b7c6", "e2a6"),
                explanation = t(
                    "Qxc6+! bxc6 opens the diagonal: Ba6#. The two bishops cross on the king.",
                    "Dxc6+ ! bxc6 ouvre la diagonale : Fa6#. Les deux fous se croisent sur le roi.",
                ),
                hint = t("Sacrifice the queen on c6.", "Sacrifie la dame en c6."),
            ),
            FindMove(
                fen = "4kb1r/p2n1ppp/4q3/6B1/4P3/1Q6/PPP2PPP/2KR4 w - - 0 1",
                prompt = t("Mate in 2.", "Mat en 2."),
                line = listOf("b3b8", "d7b8", "d1d8"),
                explanation = t(
                    "Qb8+! Nxb8, and Rd8# protected by the g5 bishop. Morphy, 1858.",
                    "Db8+ ! Cxb8, et Td8#, protégée par le fou g5. Morphy, 1858.",
                ),
                hint = t("Lure the knight away from d7.", "Attire le cavalier loin de d7."),
            ),
            FindMove(
                fen = "rn1qkbnr/ppp2p1p/3p2p1/4N3/2B1P3/2N5/PPPP1PPP/R1BbK2R w KQkq - 0 6",
                prompt = t(
                    "Black just took your queen. Mate in 2.",
                    "Les Noirs viennent de prendre ta dame. Mat en 2.",
                ),
                line = listOf("c4f7", "e8e7", "c3d5"),
                explanation = t(
                    "Bxf7+ Ke7, Nd5#: Légal's mate. The queen was bait.",
                    "Fxf7+ Re7, Cd5# : le mat de Légal. La dame était un appât.",
                ),
                hint = t("Check on f7.", "Fais échec en f7."),
            ),
            FindMove(
                fen = "rnb1kb1r/pp3ppp/2p5/4q3/4n3/3Q4/PPPB1PPP/2KR1BNR w kq - 0 9",
                prompt = t("Mate in 3. Start with a queen sacrifice.", "Mat en 3. Commence par un sacrifice de dame."),
                line = listOf("d3d8", "e8d8", "d2g5", "d8c7", "g5d8"),
                explanation = t(
                    "Qd8+!! Kxd8, Bg5+ is a double check, and Bd8#. Réti–Tartakower, 1910.",
                    "Dd8+ !! Rxd8, Fg5+ est un échec double, et Fd8#. Réti–Tartakower, 1910.",
                ),
                hint = t(
                    "The d-file rook and the d2 bishop work together.",
                    "La tour de la colonne d et le fou d2 travaillent ensemble.",
                ),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
