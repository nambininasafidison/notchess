package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.PlayOut
import app.notchess.core.course.LessonStep.Show
import app.notchess.core.course.PlayGoal

/** Lessons of world 9: advanced endgames. */
internal val world9Lessons: List<Lesson> = listOf(
    // Rook and pawns vs rook
    Lesson(
        "w09-01",
        listOf(
            Show(
                fen = "4k3/R7/7r/3KP3/8/8/8/8 w - - 0 1",
                text = t("Philidor's defence: the black rook holds the 6th rank, so the white king can't advance. Once the pawn goes to e6, the rook drops back and checks from behind.", "La défense Philidor : la tour noire tient la 6e rangée, le roi blanc ne peut pas avancer. Quand le pion va en e6, la tour recule et fait échec par derrière."),
                arrows = listOf("h6h1"),
                highlights = listOf("e6", "d6", "f6"),
            ),
            FindMove(
                fen = "4k2r/R7/8/3KP3/8/8/8/8 w - - 0 1",
                prompt = t("White to play: punish the passive rook.", "Aux Blancs : punis la tour passive."),
                line = listOf("a7a8"),
                explanation = t("Ra8+ and Rxh8 next: a skewer. That's why the defender's rook must leave h8 and go to the 6th rank at once.", "Ta8+ puis Txh8 : une enfilade. Voilà pourquoi la tour du défenseur doit quitter h8 et aller tout de suite en 6e rangée."),
                hint = t("Check on the 8th rank.", "Fais échec sur la 8e rangée."),
            ),
            PlayOut(
                fen = "4k2r/R7/8/3KP3/8/8/8/8 b - - 0 1",
                prompt = t("Black to play: hold the draw with Philidor's method.", "Aux Noirs : annule avec la méthode Philidor."),
                goal = PlayGoal.DRAW,
                engineElo = 1500,
                maxMoves = 30,
            ),
            Show(
                fen = "3K4/3P2k1/8/8/8/8/2r5/5R2 w - - 0 1",
                text = t("Lucena: the white king must leave d8. Rf4! prepares a bridge: Ke7, Kd6, and when the checks come, the rook blocks on d4.", "Lucena : le roi blanc doit quitter d8. Tf4 ! prépare un pont : Re7, Rd6, et quand les échecs arrivent, la tour s'interpose en d4."),
                arrows = listOf("f1f4", "f4d4"),
            ),
            PlayOut(
                fen = "3K4/3P2k1/8/8/8/8/2r5/5R2 w - - 0 1",
                prompt = t("White to play: promote the pawn.", "Aux Blancs : fais promouvoir le pion."),
                goal = PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 40,
            ),
            Show(
                fen = "R7/P4k2/8/8/2K5/8/r7/8 w - - 0 1",
                text = t("A trap to know: with the black king on f7, Rh8! wins. If Rxa7, Rh7+ skewers the king and the rook.", "Un piège à connaître : avec le roi noir en f7, Th8 ! gagne. Si Txa7, Th7+ enfile le roi et la tour."),
                arrows = listOf("a8h8", "h8h7"),
                highlights = listOf("f7", "a7"),
            ),
            FindMove(
                fen = "R7/P4k2/8/8/2K5/8/r7/8 b - - 0 1",
                prompt = t("Black to play: avoid the trap.", "Aux Noirs : évite le piège."),
                line = listOf("f7g7"),
                explanation = t("Kg7! On g7 or h7 the king covers h7 and h8, so the rook can't leave the a-file. It's a draw.", "Rg7 ! En g7 ou h7, le roi couvre h7 et h8 : la tour ne peut pas quitter la colonne a. C'est nul."),
                hint = t("Where is the king safe from Rh8 tricks?", "Où le roi est-il à l'abri des pièges Th8 ?"),
            ),
            FindMove(
                fen = "R7/6k1/P7/8/1K6/8/8/5r2 b - - 0 1",
                prompt = t("Black to play: find the drawing setup.", "Aux Noirs : trouve la position de nulle."),
                line = listOf("f1f6"),
                explanation = t("Rf6! attacks the pawn from the side (the Vancura position). The white king can't approach without losing the pawn.", "Tf6 ! attaque le pion de côté (la position Vancura). Le roi blanc ne peut pas s'approcher sans perdre le pion."),
                hint = t("Attack the pawn from the side.", "Attaque le pion de côté."),
                alsoAccepted = listOf("f1f4"),
            ),
        ),
    ),
    // Opposite-colored bishops
    Lesson(
        "w09-02",
        listOf(
            Show(
                fen = "3b4/6k1/8/5PP1/4BK2/8/8/8 w - - 0 1",
                text = t("Opposite-colored bishops often draw, even two pawns down. The bishop holds f6 and g5, the king holds the light squares. The pawns are stuck.", "Les fous de couleurs opposées annulent souvent, même avec deux pions de moins. Le fou tient f6 et g5, le roi les cases blanches. Les pions sont bloqués."),
                highlights = listOf("f6", "g6", "g5"),
            ),
            PlayOut(
                fen = "3b4/6k1/8/5PP1/4BK2/8/8/8 b - - 0 1",
                prompt = t("Black to play: hold the blockade.", "Aux Noirs : tiens le blocus."),
                goal = PlayGoal.DRAW,
                engineElo = 1500,
                maxMoves = 25,
            ),
            FindMove(
                fen = "8/4b3/8/P2k3P/5K2/3B4/8/8 b - - 0 1",
                prompt = t("Black to play: save the game.", "Aux Noirs : sauve la partie."),
                line = listOf("d5e6"),
                explanation = t("Ke6! The king runs to the h-pawn, while the bishop alone stops the a-pawn on a dark square.", "Re6 ! Le roi court vers le pion h, pendant que le fou seul arrête le pion a sur une case noire."),
                hint = t("Split the work: king on one pawn, bishop on the other.", "Partage le travail : le roi sur un pion, le fou sur l'autre."),
            ),
            Show(
                fen = "8/4b3/8/P2k3P/5K2/3B4/8/8 w - - 0 1",
                text = t("Same position, but White to move: now it's lost. Passed pawns far apart win: one bishop can't stop both, and the king can't be in two places.", "Même position, mais trait aux Blancs : c'est perdu. Des pions passés éloignés gagnent : un fou ne peut pas tout arrêter, et le roi n'est pas partout."),
                arrows = listOf("a5a8", "h5h8"),
            ),
            PlayOut(
                fen = "8/4b3/8/P2k3P/5K2/3B4/8/8 w - - 0 1",
                prompt = t("White to play: promote a pawn.", "Aux Blancs : fais promouvoir un pion."),
                goal = PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 40,
            ),
            Show(
                fen = "3r2k1/p1q2p1p/1p2b1p1/8/3B4/1P2Q3/P4PPP/5RK1 w - - 0 1",
                text = t("With more pieces, opposite bishops help the attacker: your bishop hits squares the enemy bishop can never cover. Look at the dark squares around g7.", "Avec plus de pièces, les fous opposés aident l'attaquant : ton fou frappe des cases que le fou adverse ne couvrira jamais. Regarde les cases noires autour de g7."),
                highlights = listOf("g7", "f6", "h6"),
            ),
            FindMove(
                fen = "3r2k1/p1q2p1p/1p2b1p1/8/3B4/1P2Q3/P4PPP/5RK1 w - - 0 1",
                prompt = t("White to play: use your bishop.", "Aux Blancs : utilise ton fou."),
                line = listOf("d4f6"),
                explanation = t("Bf6! hits the rook and eyes g7: Qh6 and Qg7# are coming. Black's light bishop can't help.", "Ff6 ! attaque la tour et vise g7 : Dh6 et Dg7# arrivent. Le fou blanc des Noirs ne peut pas aider."),
                hint = t("Aim at g7.", "Vise g7."),
            ),
        ),
    ),
    // The knight in the endgame
    Lesson(
        "w09-03",
        listOf(
            Show(
                fen = "8/8/8/8/7K/2N5/1p5k/8 w - - 0 1",
                text = t("Knight against pawn: the knight stops a pawn best from in front. On c3 it covers b1. Count knight moves like king moves: the route matters.", "Cavalier contre pion : le cavalier arrête un pion de préférence par devant. En c3, il couvre b1. Compte les sauts comme des pas de roi : le chemin compte."),
                arrows = listOf("c3b1"),
                highlights = listOf("b1"),
            ),
            FindMove(
                fen = "8/8/6NK/8/8/1p6/7k/8 w - - 0 1",
                prompt = t("White to play: stop the pawn.", "Aux Blancs : arrête le pion."),
                line = listOf("g6e5"),
                explanation = t("Ne5! heads for d3, from where it covers b2 and c1. Any other route is one move too slow.", "Ce5 ! file vers d3, d'où il couvre b2 et c1. Tout autre chemin a un temps de retard."),
                hint = t("Aim for d3.", "Vise d3."),
            ),
            FindMove(
                fen = "8/8/8/7K/8/p7/7k/6N1 w - - 0 1",
                prompt = t("White to play: stop the pawn.", "Aux Blancs : arrête le pion."),
                line = listOf("g1f3"),
                explanation = t("Nf3+! A check gains a tempo: the king must move, then Nd2 or Nd4 catches the pawn in time.", "Cf3+ ! Un échec gagne un temps : le roi doit bouger, puis Cd2 ou Cd4 rattrape le pion à temps."),
                hint = t("Gain time with a check.", "Gagne du temps avec un échec."),
            ),
            FindMove(
                fen = "8/3N4/8/7K/8/p7/7k/8 w - - 0 1",
                prompt = t("White to play: stop the pawn.", "Aux Blancs : arrête le pion."),
                line = listOf("d7c5"),
                explanation = t("Nc5! heads for b3, where it covers a1. The knight arrives just in time.", "Cc5 ! file vers b3, d'où il couvre a1. Le cavalier arrive juste à temps."),
                hint = t("Head for b3.", "Vise b3."),
            ),
            Show(
                fen = "8/8/2n1k1p1/P6p/4K2P/2N3P1/8/8 w - - 0 1",
                text = t("Knight endings are like pawn endings: an outside passed pawn is a big asset. The knight that stops it is far from the other wing.", "Les finales de cavaliers ressemblent aux finales de pions : un pion passé éloigné est un gros atout. Le cavalier qui l'arrête est loin de l'autre aile."),
                highlights = listOf("a5"),
            ),
            FindMove(
                fen = "8/8/2n1k1p1/P6p/4K2P/2N3P1/8/8 w - - 0 1",
                prompt = t("White to play: use the outside pawn.", "Aux Blancs : utilise le pion éloigné."),
                line = listOf("a5a6"),
                explanation = t("a6! The black knight must stay near a7 or b8. Then the white king walks to the kingside and wins the pawns.", "a6 ! Le cavalier noir doit rester près de a7 ou b8. Puis le roi blanc va à l'aile roi et gagne les pions."),
                hint = t("Push the passed pawn.", "Pousse le pion passé."),
            ),
            PlayOut(
                fen = "8/8/3n2p1/P3k2p/7P/2N1K1P1/8/8 w - - 0 1",
                prompt = t("White to play: promote a pawn.", "Aux Blancs : fais promouvoir un pion."),
                goal = PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 50,
            ),
        ),
    ),
    // Zugzwang and triangulation
    Lesson(
        "w09-05",
        listOf(
            Show(
                fen = "8/8/8/3Kp3/4Pk2/8/8/8 w - - 0 1",
                text = t("Mutual zugzwang: each king attacks a pawn and defends its own. Whoever must move loses his pawn, and the game. Here White is to move and loses.", "Zugzwang mutuel : chaque roi attaque un pion et défend le sien. Celui qui doit jouer perd son pion, et la partie. Ici, les Blancs jouent et perdent."),
                highlights = listOf("e4", "e5"),
            ),
            FindMove(
                fen = "8/8/8/2K1p3/4Pk2/8/8/8 w - - 0 1",
                prompt = t("White to play: win.", "Aux Blancs : gagne."),
                line = listOf("c5d5"),
                explanation = t("Kd5! reaches the zugzwang position with Black to move. Black's king must let go of e5.", "Rd5 ! atteint la position de zugzwang avec le trait aux Noirs. Le roi noir doit lâcher e5."),
                hint = t("Make it Black's turn in the key position.", "Laisse le trait aux Noirs dans la position clé."),
            ),
            FindMove(
                fen = "8/8/p7/3Kp3/4Pk2/8/P7/8 w - - 0 1",
                prompt = t("White to play: win.", "Aux Blancs : gagne."),
                line = listOf("a2a3"),
                explanation = t("a3! passes the move. If a5, a4 and Black must still move. a4? a5 gives the move back to White.", "a3 ! passe le trait. Si a5, a4 et les Noirs doivent encore jouer. a4 ? a5 rend le trait aux Blancs."),
                hint = t("Use a pawn move to pass.", "Utilise un coup de pion pour passer."),
            ),
            Show(
                fen = "8/3k4/1p6/pP1K4/P7/8/8/8 w - - 0 1",
                text = t("The opposition: kings face each other with one square between. The side to move must give way. If it's your move, lose a tempo: a spare pawn move or a king triangle.", "L'opposition : les rois se font face avec une case entre eux. Le camp au trait doit céder. Si c'est à toi, perds un temps : un coup de pion ou un triangle du roi."),
                highlights = listOf("d5", "d7"),
            ),
            FindMove(
                fen = "8/2k5/1p6/pP2K3/P7/8/8/8 w - - 0 1",
                prompt = t("White to play: win.", "Aux Blancs : gagne."),
                line = listOf("e5e6"),
                explanation = t("Ke6! heads for d6 and c6: Kc8 Kd6 Kd8 Kc6 and b6 falls. Kd5? Kd7! takes the opposition and draws.", "Re6 ! vise d6 et c6 : Rc8 Rd6 Rd8 Rc6 et b6 tombe. Rd5 ? Rd7 ! prend l'opposition et annule."),
                hint = t("Opposition on a diagonal.", "Opposition en diagonale."),
            ),
            FindMove(
                fen = "8/3k4/4p3/1K2P3/8/8/8/8 w - - 0 1",
                prompt = t("White to play: win.", "Aux Blancs : gagne."),
                line = listOf("b5b6"),
                explanation = t("Kb6! outflanks: Ke8 Kc6 Kd8 Kd6 and e6 falls. Kc5? Kc7! keeps the black king in the way.", "Rb6 ! déborde : Re8 Rc6 Rd8 Rd6 et e6 tombe. Rc5 ? Rc7 ! garde le roi noir sur le chemin."),
                hint = t("Go around, not straight.", "Contourne, ne fonce pas."),
            ),
            FindMove(
                fen = "8/2k5/2p5/2P5/8/3K4/8/8 w - - 0 1",
                prompt = t("White to play: win.", "Aux Blancs : gagne."),
                line = listOf("d3e4"),
                explanation = t("Ke4! The king goes round by f5 and e6 to d7, and c6 falls. Kd4? Kd7! and Black holds the opposition.", "Re4 ! Le roi fait le tour par f5 et e6 jusqu'en d7, et c6 tombe. Rd4 ? Rd7 ! et les Noirs tiennent l'opposition."),
                hint = t("Not the obvious square.", "Pas la case évidente."),
            ),
            PlayOut(
                fen = "8/4k3/8/3K4/4P3/8/8/8 w - - 0 1",
                prompt = t("White to play: promote the pawn.", "Aux Blancs : fais promouvoir le pion."),
                goal = PlayGoal.PROMOTE,
                engineElo = 1500,
                maxMoves = 30,
            ),
        ),
    ),
    // Fortresses
    Lesson(
        "w09-06",
        listOf(
            Show(
                fen = "7k/8/5K1P/8/8/3B4/8/8 w - - 0 1",
                text = t("The wrong bishop: h8 is dark, the bishop is light. Once the black king reaches the corner, White can't win, even with an extra bishop.", "Le mauvais fou : h8 est une case noire, le fou est blanc. Une fois le roi noir dans le coin, les Blancs ne gagnent pas, même avec un fou de plus."),
                highlights = listOf("h8"),
            ),
            FindMove(
                fen = "8/8/8/7P/2K1k3/3B4/8/8 b - - 0 1",
                prompt = t("Black to play: save the game.", "Aux Noirs : sauve la partie."),
                line = listOf("e4e5"),
                explanation = t("Ke5! heads for f6, g7 and h8. The bishop can never drive the king out of the dark corner.", "Re5 ! file vers f6, g7 et h8. Le fou ne pourra jamais chasser le roi du coin noir."),
                hint = t("Run for the corner.", "Cours vers le coin."),
            ),
            PlayOut(
                fen = "8/4k3/8/2K4P/8/3B4/8/8 b - - 0 1",
                prompt = t("Black to play: reach the fortress.", "Aux Noirs : atteins la forteresse."),
                goal = PlayGoal.DRAW,
                engineElo = 1500,
                maxMoves = 20,
            ),
            Show(
                fen = "8/8/8/5K2/4Q3/8/1kp5/8 b - - 0 1",
                text = t("Queen against a c-pawn on the 7th: if the queen takes c2 while the king sits on a1, it's stalemate. With the white king far away, it's a draw.", "Dame contre un pion c en 7e rangée : si la dame prend c2 quand le roi est en a1, c'est pat. Avec le roi blanc loin, c'est nul."),
                highlights = listOf("a1", "c2"),
            ),
            PlayOut(
                fen = "8/8/8/5K2/4Q3/8/1kp5/8 b - - 0 1",
                prompt = t("Black to play: hold the draw.", "Aux Noirs : tiens la nulle."),
                goal = PlayGoal.DRAW,
                engineElo = 1500,
                maxMoves = 20,
            ),
            Show(
                fen = "7k/2R5/5K2/3b4/8/8/8/8 b - - 0 1",
                text = t("Rook against bishop: hide the king in the corner the bishop does not control (here h8). Checks on the 8th rank are met by Bg8.", "Tour contre fou : cache le roi dans le coin que le fou ne contrôle pas (ici h8). Les échecs sur la 8e rangée sont parés par Fg8."),
                highlights = listOf("h8", "g8"),
            ),
            PlayOut(
                fen = "7k/2R5/5K2/3b4/8/8/8/8 b - - 0 1",
                prompt = t("Black to play: hold the draw.", "Aux Noirs : tiens la nulle."),
                goal = PlayGoal.DRAW,
                engineElo = 1500,
                maxMoves = 25,
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
