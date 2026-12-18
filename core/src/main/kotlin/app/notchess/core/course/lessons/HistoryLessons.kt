package app.notchess.core.course.lessons

import app.notchess.core.LocalizedText
import app.notchess.core.course.History
import app.notchess.core.course.Lesson
import app.notchess.core.course.LessonStep.FindMove
import app.notchess.core.course.LessonStep.Show

/** The world champions, in order (see [History]). */
internal val historyChampions: List<History.Champion> = listOf(
    History.Champion(
        number = 1,
        name = t("Wilhelm Steinitz", "Wilhelm Steinitz"),
        reign = "1886–1894",
        idea = t("The first theorist: weak squares, the centre, and small advantages piled up before any attack.", "Le premier théoricien : cases faibles, centre et petits avantages accumulés avant toute attaque."),
        game = t("Steinitz–Chigorin, Havana 1892", "Steinitz–Tchigorine, La Havane 1892"),
    ),
    History.Champion(
        number = 2,
        name = t("Emanuel Lasker", "Emanuel Lasker"),
        reign = "1894–1921",
        idea = t("The fighter and psychologist: he played the opponent as much as the position, and defended like no one else.", "Le combattant et le psychologue : il jouait l'adversaire autant que la position, et défendait comme personne."),
        game = t("Lasker–Capablanca, St Petersburg 1914", "Lasker–Capablanca, Saint-Pétersbourg 1914"),
    ),
    History.Champion(
        number = 3,
        name = t("José Raúl Capablanca", "José Raúl Capablanca"),
        reign = "1921–1927",
        idea = t("The chess machine: crystal-clear simplicity, perfect endgames and a feel for where each piece belongs.", "La machine à jouer aux échecs : simplicité limpide, finales parfaites, le sens de la place de chaque pièce."),
        game = t("Capablanca–Tartakower, New York 1924", "Capablanca–Tartakower, New York 1924"),
    ),
    History.Champion(
        number = 4,
        name = t("Alexander Alekhine", "Alexandre Alekhine"),
        reign = "1927–1935, 1937–1946",
        idea = t("The attacking genius: combinations of rare depth, prepared by strategy and driven by a ferocious will to win.", "Le génie de l'attaque : des combinaisons d'une rare profondeur, préparées par la stratégie, et une volonté féroce."),
        game = t("Réti–Alekhine, Baden-Baden 1925", "Réti–Alekhine, Baden-Baden 1925"),
    ),
    History.Champion(
        number = 5,
        name = t("Max Euwe", "Max Euwe"),
        reign = "1935–1937",
        idea = t("The scholar: a mathematics teacher whose method, study and opening knowledge beat Alekhine's genius.", "Le savant : un professeur de mathématiques dont la méthode, l'étude et les ouvertures battirent le génie d'Alekhine."),
        game = t("Euwe–Alekhine, Zandvoort 1935", "Euwe–Alekhine, Zandvoort 1935"),
    ),
    History.Champion(
        number = 6,
        name = t("Mikhail Botvinnik", "Mikhaïl Botvinnik"),
        reign = "1948–1957, 1958–1960, 1961–1963",
        idea = t("The patriarch of the Soviet school: scientific preparation, ruthless self-criticism and long-term plans.", "Le patriarche de l'école soviétique : préparation scientifique, autocritique sans pitié et plans à long terme."),
        game = t("Botvinnik–Portisch, Monte Carlo 1968", "Botvinnik–Portisch, Monte-Carlo 1968"),
    ),
    History.Champion(
        number = 7,
        name = t("Vasily Smyslov", "Vassily Smyslov"),
        reign = "1957–1958",
        idea = t("Harmony: natural moves, every piece on its best square, and a master's touch in the endgame.", "L'harmonie : des coups naturels, chaque pièce sur sa meilleure case, et une main de maître en finale."),
        game = t("Smyslov–Botvinnik, Moscow 1954", "Smyslov–Botvinnik, Moscou 1954"),
    ),
    History.Champion(
        number = 8,
        name = t("Mikhail Tal", "Mikhaïl Tal"),
        reign = "1960–1961",
        idea = t("The magician from Riga: sacrifices whose soundness no one could check at the board.", "Le magicien de Riga : des sacrifices que personne ne pouvait vérifier pendant la partie."),
        game = t("Botvinnik–Tal, Moscow 1960", "Botvinnik–Tal, Moscou 1960"),
    ),
    History.Champion(
        number = 9,
        name = t("Tigran Petrosian", "Tigran Petrossian"),
        reign = "1963–1969",
        idea = t("Safety first: he killed plans before they started and made the exchange sacrifice a weapon.", "La sécurité d'abord : il tuait les plans dans l'œuf et fit du sacrifice de qualité une arme."),
        game = t("Spassky–Petrosian, Moscow 1966", "Spassky–Petrossian, Moscou 1966"),
    ),
    History.Champion(
        number = 10,
        name = t("Boris Spassky", "Boris Spassky"),
        reign = "1969–1972",
        idea = t("The universal player: attack, defence and endgames came alike to him, with no weak side to aim at.", "Le joueur universel : attaque, défense et finales lui allaient également, sans point faible à viser."),
        game = t("Spassky–Fischer, Reykjavik 1972", "Spassky–Fischer, Reykjavik 1972"),
    ),
    History.Champion(
        number = 11,
        name = t("Bobby Fischer", "Bobby Fischer"),
        reign = "1972–1975",
        idea = t("One man against a school: deep preparation, crystal-clear play and the will to win every game.", "Un homme contre une école : préparation profonde, jeu limpide et volonté de gagner chaque partie."),
        game = t("Spassky–Fischer, Reykjavik 1972", "Spassky–Fischer, Reykjavik 1972"),
    ),
    History.Champion(
        number = 12,
        name = t("Anatoly Karpov", "Anatoli Karpov"),
        reign = "1975–1985",
        idea = t("The boa constrictor: small edges, a quiet squeeze, and never a breath of counterplay.", "Le boa constricteur : de petits avantages, un étau tranquille, et jamais un souffle de contre-jeu."),
        game = t("Karpov–Korchnoi, Baguio 1978", "Karpov–Kortchnoï, Baguio 1978"),
    ),
    History.Champion(
        number = 13,
        name = t("Garry Kasparov", "Garry Kasparov"),
        reign = "1985–2000",
        idea = t("Dynamic, deeply prepared chess: the initiative counted for more than material.", "Un jeu dynamique, préparé en profondeur : l'initiative comptait plus que le matériel."),
        game = t("Kasparov–Karpov, Lyon 1990", "Kasparov–Karpov, Lyon 1990"),
    ),
    History.Champion(
        number = 14,
        name = t("Vladimir Kramnik", "Vladimir Kramnik"),
        reign = "2000–2007",
        idea = t("Deep positional understanding and the Berlin Wall: he dethroned Kasparov without losing a game.", "Un sens positionnel profond et le mur de Berlin : il a détrôné Kasparov sans perdre une partie."),
        game = t("Kramnik–Kasparov, London 2000", "Kramnik–Kasparov, Londres 2000"),
    ),
    History.Champion(
        number = 15,
        name = t("Viswanathan Anand", "Viswanathan Anand"),
        reign = "2007–2013",
        idea = t("The Tiger of Madras: lightning calculation and a universal style, champion in knockout, tournament and match.", "Le tigre de Madras : calcul éclair et style universel, champion par élimination, en tournoi et en match."),
        game = t("Topalov–Anand, Sofia 2010", "Topalov–Anand, Sofia 2010"),
    ),
    History.Champion(
        number = 16,
        name = t("Magnus Carlsen", "Magnus Carlsen"),
        reign = "2013–2023",
        idea = t("Squeezing wins out of equal positions: endgame technique, stamina and practical play as weapons.", "Gagner des positions égales : la technique de finale, l'endurance et le sens pratique comme armes."),
        game = t("Carlsen–Karjakin, New York 2016", "Carlsen–Kariakine, New York 2016"),
    ),
    History.Champion(
        number = 17,
        name = t("Ding Liren", "Ding Liren"),
        reign = "2023–2024",
        idea = t("Calm, deep calculation and a 100-game unbeaten run; the first Chinese player to hold the open world title.", "Un calcul calme et profond, 100 parties sans défaite ; le premier Chinois à détenir le titre mondial absolu."),
        game = t("Nepomniachtchi–Ding, Astana 2023", "Nepomniachtchi–Ding, Astana 2023"),
    ),
    History.Champion(
        number = 18,
        name = t("Gukesh Dommaraju", "Gukesh Dommaraju"),
        reign = "2024–2026",
        idea = t("The youngest undisputed champion ever: fearless preparation and the will to play for a win to the end.", "Le plus jeune champion incontesté de l'histoire : une préparation sans peur et la volonté de gagner jusqu'au bout."),
        game = t("Gukesh–Ding, Singapore 2024", "Gukesh–Ding, Singapour 2024"),
    ),
    History.Champion(
        number = 19,
        name = t("Javokhir Sindarov", "Javokhir Sindarov"),
        reign = "2026–",
        idea = t("Uzbekistan's first world champion: sharp, concrete attacking chess, after the World Cup and the Candidates.", "Le premier champion du monde ouzbek : un jeu d'attaque tranchant et concret, après la Coupe du monde et les Candidats."),
        game = t("Gukesh–Sindarov, Geneva 2026", "Gukesh–Sindarov, Genève 2026"),
    ),
)

/** The History section: one chapter per world champion, told through one key game. */
internal val historyLessons: List<Lesson> = listOf(
    // Wilhelm Steinitz
    Lesson(
        "h01",
        listOf(
            Show(
                fen = "r1bq1rk1/ppp2pbp/2npn1p1/4p3/4P3/2PPNN2/PPB2PPP/R1BQK2R w KQ - 10 11",
                text = t("Steinitz–Chigorin, Havana 1892, game 4 of the title match. The knight went d2-f1-e3 and the king waits in the centre. Now h4-h5 opens the h-file.", "Steinitz–Tchigorine, La Havane 1892, 4e partie du match pour le titre. Le cavalier est allé de d2 en e3 par f1, le roi attend au centre. Puis h4-h5 ouvre la colonne h."),
                arrows = listOf("h2h4", "h4h5"),
                highlights = listOf("g6"),
            ),
            FindMove(
                fen = "4rr1k/1ppb2bp/2q1n1p1/p3p3/8/1BPPBN2/PP3PP1/2KR1Q1R w - - 0 21",
                prompt = t("White to play: open the centre.", "Aux Blancs : ouvre le centre."),
                line = listOf("d3d4", "e5d4", "f3d4"),
                explanation = t("21.d4! exd4 22.Nxd4. Steinitz opens lines while his rooks already stand on d1 and h1 and the e3 bishop aims at the dark squares.", "21.d4 ! exd4 22.Cxd4. Steinitz ouvre le jeu alors que ses tours sont déjà en d1 et h1 et que le fou e3 vise les cases noires."),
                hint = t("A pawn break, with the rooks ready behind it.", "Une poussée de pion, avec les tours prêtes derrière."),
            ),
            FindMove(
                fen = "4rr1k/1ppb3p/2q1n1p1/p7/3b4/1BP1B3/PP3PP1/2KR1Q1R w - - 0 23",
                prompt = t("White to play: recapture on d4.", "Aux Blancs : reprends en d4."),
                line = listOf("d1d4"),
                explanation = t("23.Rxd4! keeps the bishop that rules the dark squares around the black king. 23.Bxd4+ would trade it away, and the attack with it.", "23.Txd4 ! garde le fou qui règne sur les cases noires autour du roi noir. 23.Fxd4+ l'échangerait, et l'attaque avec lui."),
                hint = t("Which is worth more here: the rook or the bishop?", "Qui vaut le plus ici : la tour ou le fou ?"),
            ),
            FindMove(
                fen = "4rr1k/1ppb3p/2q3p1/p7/3n4/1BP1B3/PP3PP1/2K2Q1R w - - 0 24",
                prompt = t("White to play: break open the king.", "Aux Blancs : ouvre le roi."),
                line = listOf("h1h7", "h8h7", "f1h1"),
                explanation = t("24.Rxh7+! Kxh7 25.Qh1+. The queen enters the h-file with check; after 25...Kg7 26.Bh6+ Kf6 the bishop has joined in too.", "24.Txh7+ ! Rxh7 25.Dh1+. La dame entre sur la colonne h avec échec ; après 25...Rg7 26.Fh6+ Rf6, le fou s'est joint à l'attaque."),
                hint = t("Use the h-file, whatever it costs.", "Utilise la colonne h, quoi qu'il en coûte."),
            ),
            FindMove(
                fen = "4rr2/1ppb4/2q2kpB/p7/3n4/1BP5/PP3PP1/2K4Q w - - 4 27",
                prompt = t("White to play: keep the king running.", "Aux Blancs : fais courir le roi."),
                line = listOf("h1h4", "f6e5", "h4d4"),
                explanation = t("27.Qh4+ Ke5 28.Qxd4+! The queen wins the knight back with check, and the black king, stuck in the centre, has only f5 left.", "27.Dh4+ Re5 28.Dxd4+ ! La dame reprend le cavalier avec échec, et le roi noir, coincé au centre, n'a plus que f5."),
                hint = t("Check from a square that also eyes d4.", "Fais échec d'une case qui vise aussi d4."),
            ),
            Show(
                fen = "4rr2/1ppb4/2q3pB/p3k3/3Q4/1BP5/PP3PP1/2K5 b - - 0 28",
                text = t("Chigorin resigned: 28...Kf5 29.g4# or 29.Qf4#. Steinitz's quiet manoeuvres had prepared it all, and he kept his world title in this match.", "Tchigorine abandonne : 28...Rf5 29.g4# ou 29.Df4#. Les manœuvres tranquilles de Steinitz avaient tout préparé, et il garda son titre dans ce match."),
                arrows = listOf("g2g4"),
                highlights = listOf("f5"),
            ),
        ),
    ),
    // Emanuel Lasker
    Lesson(
        "h02",
        listOf(
            Show(
                fen = "r1b1r1k1/1pp1n1pp/p1pb1p2/8/4PP2/1NN5/PPP3PP/R1B2RK1 w - - 0 12",
                text = t("Lasker–Capablanca, St Petersburg 1914. Lasker had to win, yet chose the quiet Exchange Ruy Lopez. Now 12.f5!? gives up e5 but takes e6 and g6 from Black.", "Lasker–Capablanca, Saint-Pétersbourg 1914. Lasker devait gagner, mais choisit la paisible variante d'échange de l'Espagnole. 12.f5 !? cède e5 mais enlève e6 et g6 aux Noirs."),
                arrows = listOf("f4f5"),
                highlights = listOf("e6"),
            ),
            FindMove(
                fen = "3rr1k1/1b2n1pp/pppp1p2/5P2/3NP3/2N5/PPP3PP/R4RK1 w - - 2 16",
                prompt = t("White to play: find the knight's outpost.", "Aux Blancs : trouve l'avant-poste du cavalier."),
                line = listOf("d4e6"),
                explanation = t("16.Ne6! hits the rook on d8 and settles on e6, guarded by the f5 pawn. No black pawn can ever chase it away.", "16.Ce6 ! attaque la tour d8 et s'installe en e6, protégé par le pion f5. Aucun pion noir ne pourra jamais le chasser."),
                hint = t("Which square did 12.f5 prepare?", "Quelle case 12.f5 a-t-il préparée ?"),
            ),
            FindMove(
                fen = "b5r1/4rk2/1nppNp1p/1p3Pp1/1P2P1PP/2N2KR1/2P5/3R4 w - - 2 31",
                prompt = t("White to play: open a file and take it.", "Aux Blancs : ouvre une colonne et prends-la."),
                line = listOf("h4g5", "h6g5", "g3h3"),
                explanation = t("31.hxg5 hxg5 32.Rh3! The exchange opens the h-file and Lasker's rook takes it first. The other rook follows to h1, aiming at h7 and h8.", "31.hxg5 hxg5 32.Th3 ! L'échange ouvre la colonne h et la tour de Lasker la prend la première. L'autre tour suit en h1, vers h7 et h8."),
                hint = t("Which file can you open on the king's side?", "Quelle colonne peux-tu ouvrir à l'aile roi ?"),
            ),
            Show(
                fen = "4k1r1/1b1r4/1nppNp2/1p3Pp1/1P2P1P1/2N3KR/2P5/7R w - - 6 35",
                text = t("35.e5! Lasker gives a pawn to free e4 for his c3 knight. Black's pieces, stuck on the queenside and the back rank, can't stop the invasion.", "35.e5 ! Lasker donne un pion pour libérer e4 au cavalier c3. Les pièces noires, coincées à l'aile dame et sur la dernière rangée, ne peuvent arrêter l'invasion."),
                arrows = listOf("e4e5", "c3e4"),
            ),
            FindMove(
                fen = "2b1k1r1/3r4/2p2p2/1pNnpPp1/1P2N1P1/6KR/2P5/7R w - - 4 38",
                prompt = t("White to play: win material.", "Aux Blancs : gagne du matériel."),
                line = listOf("c5d7"),
                explanation = t("38.Nxd7! wins the exchange. After 38...Bxd7 39.Rh7 the white rooks invade the 7th and 8th ranks.", "38.Cxd7 ! gagne la qualité. Après 38...Fxd7 39.Th7, les tours blanches envahissent la 7e et la 8e rangée."),
                hint = t("A rook stands within a knight's reach.", "Une tour est à portée de cavalier."),
            ),
            Show(
                fen = "R1bk1r2/7R/2p2p2/1pNnpPp1/1P4P1/6K1/2P5/8 b - - 7 42",
                text = t("42.Nc5 and Capablanca resigned: Nb7+ is coming and more material falls. This win carried Lasker to first place at St Petersburg, ahead of Capablanca.", "42.Cc5 et Capablanca abandonne : Cb7+ arrive et d'autre matériel tombe. Cette victoire porta Lasker à la première place à Saint-Pétersbourg, devant Capablanca."),
                arrows = listOf("c5b7"),
            ),
        ),
    ),
    // José Raúl Capablanca
    Lesson(
        "h03",
        listOf(
            Show(
                fen = "5k2/p1p5/1p3rp1/n2p4/P2P1P2/2PB2P1/6K1/7R w - - 2 30",
                text = t("Capablanca–Tartakower, New York 1924. The queens are off. Capablanca's rook goes to h7, on the 7th rank; then watch his king.", "Capablanca–Tartakower, New York 1924. Les dames sont échangées. La tour de Capablanca va en h7, sur la 7e rangée ; regarde ensuite son roi."),
                arrows = listOf("h1h7"),
                highlights = listOf("c7"),
            ),
            FindMove(
                fen = "5k2/p1p4R/1pr3p1/3p1nP1/P2P1P2/2PB1K2/8/8 w - - 3 34",
                prompt = t("White to play: go for the rook ending.", "Aux Blancs : passe en finale de tours."),
                line = listOf("d3f5", "g6f5", "f3g3"),
                explanation = t("34.Bxf5! gxf5 35.Kg3! Capablanca gives the c3 pawn: his king heads for h4 and g5 to escort the g-pawn, while the rook holds the 7th rank.", "34.Fxf5 ! gxf5 35.Rg3 ! Capablanca lâche le pion c3 : son roi file vers h4 et g5 pour escorter le pion g, et la tour tient la 7e rangée."),
                hint = t("Trade the minor pieces, then activate the king.", "Échange les pièces mineures, puis active le roi."),
            ),
            FindMove(
                fen = "5k2/p1p4R/1p6/3p1pP1/P2P1P2/2r3K1/8/8 w - - 0 36",
                prompt = t("White to play: where does the king go?", "Aux Blancs : où va le roi ?"),
                line = listOf("g3h4"),
                explanation = t("36.Kh4! Forward, not back: the f4 pawn may fall, but the king reaches g5 and f6, next to the g-pawn and the rook on h7.", "36.Rh4 ! En avant, pas en arrière : le pion f4 peut tomber, mais le roi atteint g5 et f6, près du pion g et de la tour h7."),
                hint = t("In the endgame the king is an attacking piece.", "En finale, le roi est une pièce d'attaque."),
            ),
            FindMove(
                fen = "5k2/p1p4R/1p6/3p1pP1/P2P1P1K/5r2/8/8 w - - 2 37",
                prompt = t("White to play: pawn and king forward.", "Aux Blancs : pion et roi en avant."),
                line = listOf("g5g6", "f3f4", "h4g5", "f4e4", "g5f6"),
                explanation = t("37.g6! Rxf4+ 38.Kg5 Re4 39.Kf6! Two pawns down, but the black king is boxed in on the back rank, and Rg7+ and Rxc7 follow.", "37.g6 ! Txf4+ 38.Rg5 Te4 39.Rf6 ! Deux pions de moins, mais le roi noir est enfermé sur la dernière rangée, et Tg7+ puis Txc7 suivent."),
                hint = t("Push the passed pawn and let the king shelter it.", "Pousse le pion passé et que le roi l'abrite."),
            ),
            FindMove(
                fen = "7k/p1R5/1p3KP1/3p4/P2P1r2/8/8/8 w - - 3 44",
                prompt = t("White to play: keep your pawns.", "Aux Blancs : garde tes pions."),
                line = listOf("f6e5"),
                explanation = t("44.Ke5! Only this keeps the d4 pawn: the king guards it and eyes d5. Any other king move allows ...Rxd4, and the win is gone.", "44.Re5 ! Seul ce coup garde le pion d4 : le roi le protège et vise d5. Tout autre coup du roi permet ...Txd4, et le gain s'envole."),
                hint = t("Which pawn is hanging?", "Quel pion est en prise ?"),
            ),
            Show(
                fen = "6k1/2R3P1/1pKP4/8/r7/8/8/8 b - - 0 52",
                text = t("52.d6 and Tartakower resigned: the c7 rook escorts the pawn to d8. Two pawns given for an active king and rook: a model rook ending.", "52.d6 et Tartakower abandonne : la tour c7 escorte le pion jusqu'en d8. Deux pions donnés pour un roi et une tour actifs : une finale de tours modèle."),
                arrows = listOf("d6d8"),
                highlights = listOf("c7"),
            ),
        ),
    ),
    // Alexander Alekhine
    Lesson(
        "h04",
        listOf(
            Show(
                fen = "r1q1r1k1/pp3ppp/2p2n2/2Nn4/2QN2b1/6P1/PP1RPP1P/R5KB b - - 15 20",
                text = t("Réti–Alekhine, Baden-Baden 1925. Réti, the hypermodern, has his fianchetto; Alekhine attacks it at once: ...h5-h4 will open the h-file.", "Réti–Alekhine, Baden-Baden 1925. Réti, l'hypermoderne, a son fianchetto ; Alekhine l'attaque aussitôt : ...h5-h4 ouvrira la colonne h."),
                arrows = listOf("h7h5", "h5h4"),
            ),
            Show(
                fen = "r3r1k1/1pq2pp1/2p2n2/1PNn4/2QN2b1/6P1/3RPP2/2R3KB b - - 0 26",
                text = t("26...Re3!! The rook offers itself to the f2 pawn: 27.fxe3? Qxg3+ leads to mate. Réti played 27.Nf3, and the storm began.", "26...Te3 !! La tour s'offre au pion f2 : 27.fxe3 ? Dxg3+ mène au mat. Réti joua 27.Cf3, et la tempête commença."),
                arrows = listOf("e8e3"),
                highlights = listOf("f2", "g3"),
            ),
            FindMove(
                fen = "r5k1/1pq2pp1/2p2n2/1PNn4/2Q3b1/4rNP1/3RPP2/2R3KB b - - 2 27",
                prompt = t("Black to play: open lines for the attack.", "Aux Noirs : ouvre des lignes pour l'attaque."),
                line = listOf("c6b5"),
                explanation = t("27...cxb5! opens the c-file. Réti took with 28.Qxb5?, and 28...Nc3! hit the queen and e2 at once, with the e3 rook in ambush.", "27...cxb5 ! ouvre la colonne c. Réti prit par 28.Dxb5 ?, et 28...Cc3 ! attaqua la dame et e2 à la fois, la tour e3 en embuscade."),
                hint = t("Which capture opens a file?", "Quelle prise ouvre une colonne ?"),
            ),
            FindMove(
                fen = "r5k1/1Qq2pp1/5n2/2N5/6b1/2n1rNP1/3RPP2/2R3KB b - - 0 29",
                prompt = t("Black to play: win material.", "Aux Noirs : gagne du matériel."),
                line = listOf("c7b7", "c5b7", "c3e2"),
                explanation = t("29...Qxb7 30.Nxb7 Nxe2+! The queens are gone, but the knight lands on e2 with check, and the e3 rook and the other knight join in.", "29...Dxb7 30.Cxb7 Cxe2+ ! Les dames ont disparu, mais le cavalier arrive en e2 avec échec, et la tour e3 et l'autre cavalier s'en mêlent."),
                hint = t("Trade queens, then capture with check.", "Échange les dames, puis prends avec échec."),
            ),
            FindMove(
                fen = "r5k1/1N3pp1/5n2/8/6b1/4rNP1/3RnP1K/2R4B b - - 1 31",
                prompt = t("Black to play: bring in the other knight.", "Aux Noirs : fais entrer l'autre cavalier."),
                line = listOf("f6e4", "c1c4", "e4f2"),
                explanation = t("31...Ne4!! 32.Rc4 Nxf2. Two knights, a rook and a bishop circle the white king; knight checks on g4, e5 and e3 will win material.", "31...Ce4 !! 32.Tc4 Cxf2. Deux cavaliers, une tour et un fou encerclent le roi blanc ; les échecs en g4, e5 et e3 vont gagner du matériel."),
                hint = t("The f6 knight is not attacking yet.", "Le cavalier f6 n'attaque pas encore."),
            ),
            Show(
                fen = "r5k1/1N3pp1/4b3/8/3n4/5BP1/4R2K/8 w - - 1 41",
                text = t("36...Rxf3! and a string of knight checks won the c2 rook; now 40...Nd4 forks e2 and f3. Réti resigned. One of the deepest combinations ever played.", "36...Txf3 ! et une série d'échecs de cavalier gagna la tour c2 ; 40...Cd4 attaque e2 et f3. Réti abandonne. L'une des combinaisons les plus profondes de l'histoire."),
                arrows = listOf("d4e2", "d4f3"),
            ),
        ),
    ),
    // Max Euwe
    Lesson(
        "h05",
        listOf(
            Show(
                fen = "r1q2r1k/p2n2pp/1p1p1b2/2pP1p2/2P1pP2/1QB1N1P1/PP2P2P/R4R1K w - - 4 21",
                text = t("Euwe–Alekhine, Zandvoort 1935, game 26: the Pearl of Zandvoort. Euwe now plays 21.Nxf5!!, a piece for three pawns and a central pawn roller.", "Euwe–Alekhine, Zandvoort 1935, 26e partie : la Perle de Zandvoort. Euwe joue 21.Cxf5 !!, une pièce pour trois pions et un rouleau de pions au centre."),
                arrows = listOf("e3f5"),
                highlights = listOf("c3"),
            ),
            FindMove(
                fen = "r1q2r1k/p2n2pp/1p1p4/2pP1N2/2P1pP2/1Qb3P1/PP2P2P/R4R1K w - - 0 22",
                prompt = t("White to play: go on with the sacrifice.", "Aux Blancs : poursuis le sacrifice."),
                line = listOf("f5d6", "c8b8", "d6e4"),
                explanation = t("22.Nxd6! Qb8 23.Nxe4. Three pawns for the piece: the knight is back in play, it hits c3, and the d- and e-pawns are ready to roll.", "22.Cxd6 ! Db8 23.Cxe4. Trois pions pour la pièce : le cavalier revient en jeu, attaque c3, et les pions d et e sont prêts à avancer."),
                hint = t("Take a pawn that also hits the queen.", "Prends un pion en attaquant la dame."),
            ),
            FindMove(
                fen = "rq3r1k/p2n3p/1p3b2/2pP2p1/2P2P2/1Q4P1/PP1NP2P/R4R1K w - - 0 25",
                prompt = t("White to play: mobilize the pawns.", "Aux Blancs : mobilise les pions."),
                line = listOf("e2e4", "g5f4", "g3f4"),
                explanation = t("25.e4! gxf4 26.gxf4. The e- and f-pawns stand side by side behind d5: a mobile centre that makes up for the piece.", "25.e4 ! gxf4 26.gxf4. Les pions e et f se tiennent côte à côte derrière d5 : un centre mobile qui compense la pièce."),
                hint = t("The pawns are your compensation: advance them.", "Les pions sont ta compensation : avance-les."),
            ),
            Show(
                fen = "rq3r1k/p2n3p/1p6/2pP4/2PbPP2/1Q6/PP1N3P/R4R1K w - - 1 27",
                text = t("Euwe played 27.e5 and 28.e6: the passed pawn rolls on, hits the d7 knight and cuts Black's camp in two.", "Euwe joua 27.e5 et 28.e6 : le pion passé avance, attaque le cavalier d7 et coupe le camp noir en deux."),
                arrows = listOf("e4e5", "e5e6"),
                highlights = listOf("d7"),
            ),
            FindMove(
                fen = "4r2k/p3P3/2N4p/1ppP4/2P5/8/PP1r3P/4R2K w - - 0 43",
                prompt = t("White to play: bring the knight to its best square.", "Aux Blancs : amène le cavalier sur sa meilleure case."),
                line = listOf("c6d8", "h8g7", "d8b7", "g7f6", "e1e6"),
                explanation = t("43.Nd8! Kg7 44.Nb7 Kf6 45.Re6+. The knight heads for d6 via b7, and the check drives the black king away from the e7 pawn.", "43.Cd8 ! Rg7 44.Cb7 Rf6 45.Te6+. Le cavalier va en d6 par b7, et l'échec éloigne le roi noir du pion e7."),
                hint = t("The knight needs a route to d6.", "Le cavalier cherche une route vers d6."),
            ),
            Show(
                fen = "8/p3r3/4R2p/1ppP2k1/2P1N3/8/PP1r3P/7K b - - 1 47",
                text = t("46.Nd6! Rxe7 47.Ne4+: the knight forks the king and the d2 rook, and White wins a rook. Alekhine resigned; Euwe won the match 15½–14½.", "46.Cd6 ! Txe7 47.Ce4+ : le cavalier attaque le roi et la tour d2, et les Blancs gagnent une tour. Alekhine abandonne ; Euwe gagna le match 15½–14½."),
                arrows = listOf("e4d2"),
                highlights = listOf("g5", "d2"),
            ),
        ),
    ),
    // Mikhail Botvinnik
    Lesson(
        "h06",
        listOf(
            Show(
                fen = "r2q1rk1/1pp1bppp/2n5/p2bp3/Q7/P2PBNP1/1P2PPBP/R4RK1 w - - 1 13",
                text = t("Botvinnik–Portisch, Monte Carlo 1968. An English Opening: a Sicilian with colours reversed. Botvinnik's rooks gather on the c-file, aimed at c7.", "Botvinnik–Portisch, Monte-Carlo 1968. Une Anglaise : une Sicilienne aux couleurs inversées. Les tours de Botvinnik se rassemblent sur la colonne c, contre c7."),
                arrows = listOf("f1c1"),
                highlights = listOf("c7"),
            ),
            FindMove(
                fen = "rn1qrbk1/1pp2ppp/8/p2bp3/Q7/P2PBNP1/1PR1PPBP/2R3K1 w - - 7 16",
                prompt = t("White to play: strike on the c-file.", "Aux Blancs : frappe sur la colonne c."),
                line = listOf("c2c7", "d5c6", "c1c6"),
                explanation = t("16.Rxc7! Bc6 17.R1xc6! Portisch hoped ...Bc6 would trap the rook; Botvinnik gives the exchange, and the rook on c7 stays alive.", "16.Txc7 ! Fc6 17.T1xc6 ! Portisch croyait piéger la tour avec ...Fc6 ; Botvinnik rend la qualité, et la tour c7 reste en vie."),
                hint = t("The c7 pawn is weak; don't fear ...Bc6.", "Le pion c7 est faible ; ne crains pas ...Fc6."),
            ),
            FindMove(
                fen = "rn1qrbk1/2R2ppp/2p5/p3p3/Q7/P2PBNP1/1P2PPBP/6K1 w - - 0 18",
                prompt = t("White to play: attack the king.", "Aux Blancs : attaque le roi."),
                line = listOf("c7f7"),
                explanation = t("18.Rxf7! If 18...Kxf7, 19.Qc4+ drags the king out. Portisch played 18...h6: White has two pawns for the exchange and a raging attack.", "18.Txf7 ! Sur 18...Rxf7, 19.Dc4+ sort le roi. Portisch joua 18...h6 : les Blancs ont deux pions pour la qualité et une attaque terrible."),
                hint = t("f7 is defended by the king alone.", "f7 n'est défendu que par le roi."),
            ),
            Show(
                fen = "rnq1rb1k/1R4p1/2p4p/p3p3/2Q5/P2PBNP1/1P2PPBP/6K1 w - - 4 21",
                text = t("21.Nh4!? Botvinnik offers the b7 rook: after 21...Qxb7 the knight jumps to g6 with check. (21.Rf7 was even stronger.)", "21.Ch4 !? Botvinnik offre la tour b7 : après 21...Dxb7, le cavalier saute en g6 avec échec. (21.Tf7 était encore plus fort.)"),
                arrows = listOf("f3h4", "h4g6"),
            ),
            FindMove(
                fen = "rn2rb1k/1q4p1/2p4p/p3p3/2Q4N/P2PB1P1/1P2PPBP/6K1 w - - 0 22",
                prompt = t("White to play: close the net.", "Aux Blancs : resserre le filet."),
                line = listOf("h4g6", "h8h7", "g2e4"),
                explanation = t("22.Ng6+ Kh7 23.Be4! Bishop and knight form a battery: the threat is Ne7+, a discovered check, followed by Qg8#.", "22.Cg6+ Rh7 23.Fe4 ! Le fou et le cavalier forment une batterie : la menace est Ce7+, échec à la découverte, puis Dg8#."),
                hint = t("Check first, then line up a battery.", "D'abord l'échec, puis une batterie."),
            ),
            Show(
                fen = "rn2r3/1q4k1/2pb2BB/p3N3/2Q5/P2P2P1/1P2PP1P/6K1 b - - 0 26",
                text = t("26.Bxh6+ and Portisch resigned: 26...Kxh6 27.Qh4+ Kg7 28.Qh7+ skewers the king and the queen on b7. Two rooks offered, and every white piece joined in.", "26.Fxh6+ et Portisch abandonne : 26...Rxh6 27.Dh4+ Rg7 28.Dh7+ prend le roi et la dame b7 en enfilade. Deux tours offertes, et chaque pièce blanche a participé."),
                arrows = listOf("c4h4"),
                highlights = listOf("b7"),
            ),
        ),
    ),
    // Vasily Smyslov
    Lesson(
        "h07",
        listOf(
            Show(
                fen = "r1b1knr1/pp2np2/4p3/q2pP3/8/P1pQ1N2/2P2PPP/R1B1KB1R w KQq - 0 13",
                text = t("Smyslov–Botvinnik, Moscow 1954, game 9 of a title match. In a wild French, White's queen ate g7 and h7. His h-pawn is now free: watch it.", "Smyslov–Botvinnik, Moscou 1954, 9e partie d'un match pour le titre. Dans une Française folle, la dame blanche a mangé g7 et h7. Son pion h est libre : surveille-le."),
                arrows = listOf("h2h4"),
                highlights = listOf("h2"),
            ),
            FindMove(
                fen = "4knr1/pp1b1p2/4p3/q2pPnB1/2rN3P/P1pQ4/2P2PP1/1R2KB1R w K - 7 17",
                prompt = t("White to play: break into Black's camp.", "Aux Blancs : entre dans le camp noir."),
                line = listOf("d4f5", "e6f5", "b1b7"),
                explanation = t("17.Nxf5! exf5 18.Rxb7: a key defender is gone and the rook lands on the 7th rank, eyeing d7 and b8. Black's king is stuck in the centre.", "17.Cxf5 ! exf5 18.Txb7 : un défenseur clé disparaît et la tour s'installe en 7e rangée, visant d7 et b8. Le roi noir reste coincé au centre."),
                hint = t("Trade a knight first, then use the b-file.", "Échange d'abord un cavalier, puis utilise la colonne b."),
            ),
            Show(
                fen = "4knr1/pR1b1p2/8/q2pPpB1/4r2P/P1pQ4/2P2PP1/4KB1R w K - 1 19",
                text = t("Botvinnik hit back with 18...Re4+. Smyslov gave up his queen: 19.Qxe4! dxe4. His rooks, bishops and h-pawn will do the rest.", "Botvinnik riposta par 18...Te4+. Smyslov donna sa dame : 19.Dxe4 ! dxe4. Ses tours, ses fous et son pion h feront le reste."),
                arrows = listOf("d3e4"),
            ),
            FindMove(
                fen = "4knr1/pR1b1p2/8/q3PpB1/4p2P/P1p5/2P2PP1/4KB1R w K - 0 20",
                prompt = t("White to play: win the queen back.", "Aux Blancs : regagne la dame."),
                line = listOf("b7b8", "d7c8", "f1b5", "a5b5", "b8b5"),
                explanation = t("20.Rb8+ Bc8 21.Bb5+! Qxb5 (21...Nd7 22.Rxc8+ mates) 22.Rxb5. White is now an exchange and a pawn up.", "20.Tb8+ Fc8 21.Fb5+ ! Dxb5 (21...Cd7 22.Txc8+ mate) 22.Txb5. Les Blancs ont maintenant une qualité et un pion de plus."),
                hint = t("Check first: the c8 bishop will be pinned.", "Échec d'abord : le fou c8 sera cloué."),
            ),
            FindMove(
                fen = "2b1k3/p4p2/4nB2/1R2Pp2/4p2P/P1p5/2P2Pr1/4K2R w K - 0 24",
                prompt = t("White to play: find the winning plan.", "Aux Blancs : trouve le plan gagnant."),
                line = listOf("h4h5"),
                explanation = t("24.h5! The f6 bishop guards h8, and Black's pieces are too far away. After 24...Ba6 25.h6 Botvinnik resigned.", "24.h5 ! Le fou f6 garde h8, et les pièces noires sont trop loin. Après 24...Fa6 25.h6, Botvinnik abandonna."),
                hint = t("Remember the h-pawn.", "Pense au pion h."),
            ),
            Show(
                fen = "4k3/p4p2/b3nB1P/1R2Pp2/4p3/P1p5/2P2Pr1/4K2R b K - 0 25",
                text = t("The pawn will queen on h8. The 1954 match ended 12–12 and Botvinnik kept his title, but Smyslov took it in 1957, 12½–9½.", "Le pion va à dame en h8. Le match de 1954 finit 12–12 et Botvinnik garda son titre, mais Smyslov le lui prit en 1957, 12½–9½."),
                arrows = listOf("h6h8"),
            ),
        ),
    ),
    // Mikhail Tal
    Lesson(
        "h08",
        listOf(
            Show(
                fen = "2r3k1/pp4bp/3p2p1/3Ppb1n/1qr5/2N1B1PP/PP2QPBK/R1R5 b - - 1 21",
                text = t("Botvinnik–Tal, Moscow 1960, game 6, a King's Indian. Tal, 23, now threw in 21...Nf4!?, a knight sacrifice no one could fully check at the board.", "Botvinnik–Tal, Moscou 1960, 6e partie, une Est-indienne. Tal, 23 ans, lança alors 21...Cf4 !?, un sacrifice de cavalier que nul ne pouvait vérifier à l'échiquier."),
                arrows = listOf("h5f4"),
            ),
            Show(
                fen = "2r3k1/pp4bp/3p2p1/3P1b2/2r5/1RN4P/P2BpPBK/2R5 b - - 1 26",
                text = t("22.gxf4 exf4 23.Bd2 Qxb2 24.Rab1 f3! hit White's queen: 25.Rxb2 fxe2. Tal has his queen back and a pawn on e2. Next came 26.Rb3 Rd4! 27.Be1.", "22.gxf4 exf4 23.Fd2 Dxb2 24.Tab1 f3 ! attaqua la dame blanche : 25.Txb2 fxe2. Tal a récupéré sa dame, avec un pion en e2. Puis 26.Tb3 Td4 ! 27.Fe1."),
                arrows = listOf("c4d4"),
                highlights = listOf("e2"),
            ),
            FindMove(
                fen = "2r3k1/pp4bp/3p2p1/3P1b2/3r4/1RN4P/P3pPBK/2R1B3 b - - 3 27",
                prompt = t("Black to play: bring your last piece with tempo.", "Aux Noirs : active ta dernière pièce avec gain de temps."),
                line = listOf("g7e5"),
                explanation = t("27...Be5+! wins time with check. After 28.Kg1 Bf4 the bishop hits the c1 rook, and every white piece is tied up.", "27...Fe5+ ! gagne du temps avec échec. Après 28.Rg1 Ff4, le fou attaque la tour c1, et toutes les pièces blanches sont liées."),
                hint = t("The g7 bishop is idle. Give it a diagonal.", "Le fou g7 ne fait rien. Donne-lui une diagonale."),
            ),
            FindMove(
                fen = "2r3k1/pp5p/3p2p1/3P1b2/3r1b2/1R5P/P3NPB1/2R1B1K1 b - - 0 29",
                prompt = t("Black to play: cash in.", "Aux Noirs : encaisse."),
                line = listOf("c8c1", "e2d4", "c1e1"),
                explanation = t("29...Rxc1! 30.Nxd4 Rxe1+: rook for rook, and Tal also takes the e1 bishop with check. He is a pawn up and his bishops rule the board.", "29...Txc1 ! 30.Cxd4 Txe1+ : tour contre tour, et Tal prend aussi le fou e1 avec échec. Il a un pion de plus et ses fous dominent."),
                hint = t("Take on c1, then look at the e1 bishop.", "Prends en c1, puis regarde le fou e1."),
            ),
            FindMove(
                fen = "6k1/R6p/3p1bp1/8/5P2/7P/b3N3/4rBK1 b - - 0 36",
                prompt = t("Black to play: pile up on the e2 knight.", "Aux Noirs : accumule la pression sur le cavalier e2."),
                line = listOf("a2c4"),
                explanation = t("36...Bc4! The e2 knight is hit by bishop and rook, and its guard on f1 is hit too. Botvinnik had to steer into a lost rook endgame.", "36...Fc4 ! Le cavalier e2 est attaqué par le fou et la tour, et son gardien f1 l'est aussi. Botvinnik dut passer dans une finale de tours perdue."),
                hint = t("The f1 bishop is the knight's only guard.", "Le fou f1 est le seul gardien du cavalier."),
            ),
            Show(
                fen = "8/2R4p/6p1/8/3k1P2/2p3KP/8/4r3 w - - 2 47",
                text = t("Tal won the endgame: after 46...Kd4 the c-pawn runs and Botvinnik resigned. Tal took the match 12½–8½ and became the youngest champion yet.", "Tal gagna la finale : après 46...Rd4, le pion c file et Botvinnik abandonna. Tal remporta le match 12½–8½ et devint le plus jeune champion jusque-là."),
                arrows = listOf("c3c1"),
            ),
        ),
    ),
    // Tigran Petrosian
    Lesson(
        "h09",
        listOf(
            Show(
                fen = "2k4r/1bqnbp2/pp2p3/3pP2p/PPp2Brp/2P1PN2/4BPP1/R2Q2RK w - - 4 21",
                text = t("Spassky–Petrosian, Moscow 1966, game 7 of the title match, after six draws. Petrosian castled long and threw his g- and h-pawns at White's king.", "Spassky–Petrossian, Moscou 1966, 7e partie du match pour le titre, après six nulles. Petrossian a roqué long et lancé ses pions g et h sur le roi blanc."),
                highlights = listOf("g4", "h4"),
            ),
            FindMove(
                fen = "2k2br1/1bqn1p2/p3p3/Pp1pP2p/1Pp2Brp/2P1P3/3QBPPN/3R2RK b - - 3 24",
                prompt = t("Black to play: open lines, even at a cost.", "Aux Noirs : ouvre des lignes, quitte à payer."),
                line = listOf("d7e5", "h2g4", "h5g4"),
                explanation = t("24...Nxe5! 25.Nxg4 hxg4: Petrosian gives the exchange for a pawn, a fine knight and a pawn storm that White cannot stop.", "24...Cxe5 ! 25.Cxg4 hxg4 : Petrossian donne la qualité pour un pion, un beau cavalier et un assaut de pions que les Blancs ne peuvent arrêter."),
                hint = t("The e5 pawn is weak. Let the g4 rook go.", "Le pion e5 est faible. Laisse partir la tour g4."),
            ),
            FindMove(
                fen = "2k3r1/1b1n1p2/p2qp3/Pp1p4/1PpRP1pp/2P1Q3/4BPP1/6RK b - - 1 29",
                prompt = t("Black to play: set the centre pawns rolling.", "Aux Noirs : fais rouler les pions du centre."),
                line = listOf("e6e5"),
                explanation = t("29...e5! hits the rook. After 30.Rd2 f5! the e- and f-pawns join the g- and h-pawns against White's king.", "29...e5 ! attaque la tour. Après 30.Td2 f5 !, les pions e et f rejoignent les pions g et h contre le roi blanc."),
                hint = t("Gain a tempo on the d4 rook.", "Gagne un temps sur la tour d4."),
            ),
            FindMove(
                fen = "2k3r1/1b1n4/p2q4/Pp1Ppp2/1Pp3pp/2P1Q3/3RBPP1/6RK b - - 0 31",
                prompt = t("Black to play: Spassky took on d5. Keep the storm going.", "Aux Noirs : Spassky a pris en d5. Poursuis l'assaut."),
                line = listOf("f5f4"),
                explanation = t("31...f4! hits the queen instead of retaking on d5. After 32.Qe4 Nf6! 33.Qf5+ Kb8 the pawns on e5, f4, g4 and h4 hem in White's king.", "31...f4 ! attaque la dame au lieu de reprendre en d5. Après 32.De4 Cf6 ! 33.Df5+ Rb8, les pions e5, f4, g4 et h4 enserrent le roi blanc."),
                hint = t("The e3 queen stands in front of your pawns.", "La dame e3 se tient devant tes pions."),
            ),
            Show(
                fen = "1k5r/8/p2q1n2/Pp1P4/1Pp1pp2/2P2Pp1/3R4/3QRK2 b - - 1 41",
                text = t("34.f3 Bc8 35.Qb1 g3 36.Re1 h3 37.Bf1 Rh8! 38.gxh3 Bxh3 39.Kg1 Bxf1 40.Kxf1 e4 41.Qd1. White's king is bare. Now 41...Ng4! throws the knight in.", "34.f3 Fc8 35.Db1 g3 36.Te1 h3 37.Ff1 Th8 ! 38.gxh3 Fxh3 39.Rg1 Fxf1 40.Rxf1 e4 41.Dd1. Le roi blanc est nu. Alors 41...Cg4 ! lance le cavalier."),
                arrows = listOf("f6g4"),
            ),
            Show(
                fen = "1k5r/8/p2q4/Pp1P4/1Pp1p1P1/2P3p1/6p1/3QRK2 w - - 0 44",
                text = t("42.fxg4 f3! 43.Rg2 fxg2+ and Spassky resigned: the pawns had broken through. Petrosian won the match 12½–11½ and kept his title.", "42.fxg4 f3 ! 43.Tg2 fxg2+ et Spassky abandonna : les pions avaient percé. Petrossian gagna le match 12½–11½ et garda son titre."),
                highlights = listOf("g2", "g3"),
            ),
        ),
    ),
    // Boris Spassky
    Lesson(
        "h10",
        listOf(
            Show(
                fen = "r3kb1r/1p1b1p2/p1nppp2/7p/4PP2/qNN5/P1PQB1PP/R4R1K w kq - 4 14",
                text = t("Spassky–Fischer, Reykjavik 1972, game 11. Fischer's queen took b2 again, the Poisoned Pawn. Spassky found 14.Nb1!, a retreat that attacks her on a3.", "Spassky–Fischer, Reykjavik 1972, 11e partie. La dame de Fischer a encore pris b2, le pion empoisonné. Spassky trouva 14.Cb1 !, un recul qui l'attaque en a3."),
                arrows = listOf("c3b1"),
            ),
            FindMove(
                fen = "r3kb1r/1p1b1p2/p3pp2/3P1n2/1qP2P1p/1N1Q4/P3B1PP/RN3R1K w kq - 0 19",
                prompt = t("White to play: chase Black's best piece.", "Aux Blancs : chasse la meilleure pièce noire."),
                line = listOf("e2g4"),
                explanation = t("19.Bg4! hits the f5 knight. Fischer went 19...Nd6, and Spassky turned to the black queen, still stranded on b4.", "19.Fg4 ! attaque le cavalier f5. Fischer joua 19...Cd6, et Spassky se tourna vers la dame noire, toujours égarée en b4."),
                hint = t("The f5 knight eyes g3 and d4. Kick it.", "Le cavalier f5 vise g3 et d4. Chasse-le."),
            ),
            FindMove(
                fen = "r3kb1r/1p1b1p2/p2np3/3P1p2/1qP2PBp/1N1Q4/P2N2PP/R4R1K w kq - 0 21",
                prompt = t("White to play: hunt the queen.", "Aux Blancs : chasse la dame."),
                line = listOf("a2a3", "b4b6", "c4c5"),
                explanation = t("21.a3! Qb6 22.c5! Spassky ignores his g4 bishop, attacked by the f5 pawn: the queen hunt is worth more.", "21.a3 ! Db6 22.c5 ! Spassky ignore son fou g4, attaqué par le pion f5 : la chasse à la dame vaut plus."),
                hint = t("Pawns can chase a queen.", "Des pions peuvent chasser une dame."),
            ),
            FindMove(
                fen = "r3kb1r/1p1b1p2/p2np3/1qPP1p2/5PBp/PN1Q4/3N2PP/R4R1K w kq - 1 23",
                prompt = t("White to play: trap the queen.", "Aux Blancs : enferme la dame."),
                line = listOf("d3c3", "f5g4", "a3a4", "h4h3", "a4b5"),
                explanation = t("23.Qc3! fxg4 24.a4 h3 25.axb5: the queen had no square left. Spassky gave a bishop and won the queen.", "23.Dc3 ! fxg4 24.a4 h3 25.axb5 : la dame n'avait plus de case. Spassky donna un fou et gagna la dame."),
                hint = t("Take b4 and a5 from her, then push the a-pawn.", "Prends-lui b4 et a5, puis pousse le pion a."),
            ),
            Show(
                fen = "r3kb2/1p1b1p2/p2npQ2/1PPP4/5Pp1/1N5r/3N2KP/R4R2 b q - 2 27",
                text = t("25...hxg2+ 26.Kxg2 Rh3 27.Qf6! Fischer's queen went for a bishop, his king is stuck on e8, and White's queen is already inside.", "25...hxg2+ 26.Rxg2 Th3 27.Df6 ! La dame de Fischer est partie contre un fou, son roi est bloqué en e8, et la dame blanche est déjà entrée."),
                highlights = listOf("f6", "e8"),
            ),
            FindMove(
                fen = "r1b1k3/1p2b3/p1P1pQ2/1P3n2/5Pp1/1N5r/3N2KP/R3R3 w q - 2 31",
                prompt = t("White to play: finish the game.", "Aux Blancs : termine la partie."),
                line = listOf("e1e6"),
                explanation = t("31.Rxe6! and Fischer resigned: 31...Bxe6 32.Qxe6 leaves his king bare. It was Spassky's last win of the match; Fischer took the title.", "31.Txe6 ! et Fischer abandonna : 31...Fxe6 32.Dxe6 laisse son roi nu. Ce fut la dernière victoire de Spassky dans le match ; Fischer prit le titre."),
                hint = t("The e6 pawn is the king's last shield.", "Le pion e6 est le dernier bouclier du roi."),
            ),
        ),
    ),
    // Bobby Fischer
    Lesson(
        "h11",
        listOf(
            Show(
                fen = "r1b1qrk1/1pp1ppbp/6p1/p3P3/n3N3/5N1P/1PP1QPP1/R1B2RK1 w - - 0 15",
                text = t("Spassky–Fischer, Reykjavik 1972, game 13. After losing game 11 with the Sicilian, Fischer chose Alekhine's Defence, and here has won a pawn on a4.", "Spassky–Fischer, Reykjavik 1972, 13e partie. Battu dans la 11e avec la Sicilienne, Fischer choisit la défense Alekhine, et il a ici gagné un pion en a4."),
                highlights = listOf("a4"),
            ),
            FindMove(
                fen = "r3r1k1/1p1n1pb1/2qNp1pp/2pbP3/p4PPB/2QN3P/1PP4K/3RR3 b - - 3 29",
                prompt = t("Black to play: get rid of the d6 knight.", "Aux Noirs : débarrasse-toi du cavalier d6."),
                line = listOf("c6d6", "e5d6", "g7c3"),
                explanation = t("29...Qxd6! 30.exd6 Bxc3 31.bxc3: queens and two minor pieces go. Black stays a pawn up, and White's c- and d-pawns are weak.", "29...Dxd6 ! 30.exd6 Fxc3 31.bxc3 : les dames et deux pièces mineures partent. Les Noirs gardent un pion de plus, et les pions c et d blancs sont faibles."),
                hint = t("Trade on d6: then the c3 queen is loose.", "Échange en d6 : la dame c3 est alors en prise."),
            ),
            FindMove(
                fen = "r6r/3P1k2/4pBp1/1ppb1pP1/5R2/6KP/p1P5/3R4 b - - 2 42",
                prompt = t("Black to play: back up the a-pawn, with tempo.", "Aux Noirs : soutiens le pion a, avec gain de temps."),
                line = listOf("a8a3"),
                explanation = t("42...Ra3+! 43.c3 Rha8: both rooks back the a2 pawn and the a8 rook still covers d8. White's d1 rook must watch a1; Fischer soon took c3 and d7.", "42...Ta3+ ! 43.c3 Tha8 : les deux tours soutiennent le pion a2 et la tour a8 couvre toujours d8. La tour d1 doit surveiller a1 ; Fischer prit bientôt c3 et d7."),
                hint = t("A check gains time. Use the a-file.", "Un échec fait gagner du temps. Utilise la colonne a."),
            ),
            Show(
                fen = "r7/4B1P1/8/1k3p2/1pp5/7p/p2K4/R7 b - - 1 60",
                text = t("Move 60: Fischer's rook and five pawns against rook, bishop and the g7 pawn. 60...Rg8 stopped the g-pawn; now his pawns raced White's pieces.", "Coup 60 : la tour et cinq pions de Fischer contre tour, fou et le pion g7. 60...Tg8 stoppa le pion g ; ses pions firent alors la course aux pièces blanches."),
                arrows = listOf("a8g8"),
            ),
            FindMove(
                fen = "5Br1/6P1/8/8/2p2p2/1p1k4/pK6/3R4 b - - 5 69",
                prompt = t("Black to play: Spassky's last move was a mistake. Punish it.", "Aux Noirs : le dernier coup de Spassky était une erreur. Punis-la."),
                line = listOf("d3e2", "d1c1", "f4f3"),
                explanation = t("69...Ke2! 70.Rc1 f3: the king walks beside its f-pawn, safe from checks. White cannot stop it and the a- and b-pawns at once.", "69...Re2 ! 70.Tc1 f3 : le roi escorte son pion f, à l'abri des échecs. Les Blancs ne peuvent arrêter à la fois lui et les pions a et b."),
                hint = t("Your king should help the f-pawn.", "Ton roi doit aider le pion f."),
            ),
            Show(
                fen = "8/3r4/8/8/3BR3/1p6/pK3p2/5k2 w - - 0 75",
                text = t("74...f2 and Spassky resigned: the pawns on a2, b3 and f2 will cost White his pieces. Fischer led 8–5 and won the title 12½–8½.", "74...f2 et Spassky abandonna : les pions a2, b3 et f2 vont coûter leurs pièces aux Blancs. Fischer menait 8–5 et gagna le titre 12½–8½."),
                highlights = listOf("a2", "b3", "f2"),
            ),
        ),
    ),
    // Anatoly Karpov
    Lesson(
        "h12",
        listOf(
            Show(
                fen = "r2qk2r/2p2pbp/p3b1p1/1pnpn3/3N4/1BP5/PP1NQPPP/R1B2RK1 w kq - 0 13",
                text = t("Karpov–Korchnoi, Baguio 1978, game 8: the first win of a bitter match, after seven draws. An Open Ruy Lopez. Watch the f-pawn: f4 and f5 open the f-file.", "Karpov–Kortchnoï, Baguio 1978, 8e partie : la première victoire d'un match acharné, après sept nulles. Espagnole ouverte. Regarde le pion f : f4 et f5 ouvrent la colonne f."),
                arrows = listOf("f2f4"),
            ),
            FindMove(
                fen = "r2qk2r/2p2pbp/p3b3/1pnp1p2/2nN4/1BP5/PP1NQ1PP/R1B2RK1 w kq - 0 15",
                prompt = t("White to play: use the f-file.", "Aux Blancs : profite de la colonne f."),
                line = listOf("d4f5"),
                explanation = t("15.Nxf5! The knight lands on f5, eyeing g7, d6 and h6, with the f1 rook behind it. Black never managed to castle.", "15.Cxf5 ! Le cavalier arrive en f5, vise g7, d6 et h6, avec la tour f1 derrière lui. Les Noirs ne purent jamais roquer."),
                hint = t("Recapture toward the king.", "Reprends en direction du roi."),
            ),
            FindMove(
                fen = "r2qkbr1/2p2p1p/p3b2B/1p3N2/2p5/2Pn4/PPB1Q1PP/R4RK1 w q - 4 19",
                prompt = t("White to play: bring your last piece in.", "Aux Blancs : fais entrer ta dernière pièce."),
                line = listOf("a1d1"),
                explanation = t("19.Rad1! The rook joins and hits the d3 knight. After 19...Qd5 20.Bxd3 cxd3 21.Rxd3 every white piece works; Black's king is still on e8.", "19.Tad1 ! La tour entre en jeu et vise le cavalier d3. Après 19...Dd5 20.Fxd3 cxd3 21.Txd3, toutes les pièces blanches agissent ; le roi noir est toujours en e8."),
                hint = t("The a1 rook does nothing yet.", "La tour a1 ne fait encore rien."),
            ),
            FindMove(
                fen = "4rkr1/2p2p1p/pq2b3/1p3N2/8/2PR1Q2/PP4PP/5R1K w - - 2 25",
                prompt = t("White to play: attack f7.", "Aux Blancs : attaque f7."),
                line = listOf("f5h6", "g8g7", "d3d7"),
                explanation = t("25.Nh6! Rg7 26.Rd7! The knight, the d7 rook, the queen and the f1 rook all aim at f7. Black's position collapses.", "25.Ch6 ! Tg7 26.Td7 ! Le cavalier, la tour d7, la dame et la tour f1 visent tous f7. La position noire s'effondre."),
                hint = t("The knight can hit f7 from h6.", "Le cavalier peut viser f7 depuis h6."),
            ),
            FindMove(
                fen = "1r3k2/2pR1prp/pq2b2N/1p6/8/2P2Q2/PP4PP/5R1K w - - 6 27",
                prompt = t("White to play: break through.", "Aux Blancs : perce."),
                line = listOf("h6f7"),
                explanation = t("27.Nxf7! Korchnoi answered 27...Bxd7, but 28.Nd8+ is a discovered check from the f3 queen, and Black is lost.", "27.Cxf7 ! Kortchnoï répondit 27...Fxd7, mais 28.Cd8+ est un échec à la découverte de la dame f3, et les Noirs sont perdus."),
                hint = t("f7 is attacked three times.", "f7 est attaqué trois fois."),
            ),
            Show(
                fen = "1r1N1k2/2pb2rp/pq6/1p6/8/2P2Q2/PP4PP/5R1K b - - 1 28",
                text = t("Korchnoi resigned: 28...Ke7 29.Qf8#, and 28...Bf5 29.Qxf5+ loses everything. Karpov kept his title 6–5, with 21 draws.", "Kortchnoï abandonna : 28...Re7 29.Df8#, et 28...Ff5 29.Dxf5+ perd tout. Karpov garda son titre 6–5, avec 21 nulles."),
                arrows = listOf("f3f8"),
            ),
        ),
    ),
    // Garry Kasparov
    Lesson(
        "h13",
        listOf(
            Show(
                fen = "r2qrbk1/1b1n2p1/p2p3p/1ppP1p2/Pn2P3/R4N1P/1P1N1PP1/1BBQR1K1 w - - 0 18",
                text = t("Kasparov–Karpov, Lyon 1990, game 20 of their fifth and last title match. A Zaitsev Ruy Lopez. Watch the a1 rook: Ra3, Rae3, then Rg3 against the black king.", "Kasparov–Karpov, Lyon 1990, 20e partie de leur cinquième et dernier match pour le titre. Espagnole Zaïtsev. Suis la tour a1 : Ta3, Tae3, puis Tg3 contre le roi noir."),
                arrows = listOf("a3e3", "e3g3"),
            ),
            Show(
                fen = "r3qb1k/1b4p1/p2pr2p/3n4/Pnp1N1N1/6RP/1B3PP1/1B1QR1K1 w - - 4 26",
                text = t("26.Nxh6! The g7 pawn is pinned by the b2 bishop, so the knight is taboo. Karpov hit back with 26...c3 27.Nf5 cxb2: Kasparov let his bishop go.", "26.Cxh6 ! Le pion g7 est cloué par le fou b2 : le cavalier est intouchable. Karpov a répliqué 26...c3 27.Cf5 cxb2 : Kasparov a laissé partir son fou."),
                arrows = listOf("g4h6", "b2g7"),
                highlights = listOf("g7"),
            ),
            FindMove(
                fen = "r3qb1k/1b4p1/p2pr3/3n1N2/Pn2N3/6RP/1p3PP1/1B1QR1K1 w - - 0 28",
                prompt = t("White to play: bring the queen into the attack.", "Aux Blancs : fais entrer la dame dans l'attaque."),
                line = listOf("d1g4"),
                explanation = t("28.Qg4! The queen joins the rook against g7; the b2 pawn can wait. After 28...Bc8 29.Qh4+ Rh6 30.Nxh6 gxh6 the black king stood bare.", "28.Dg4 ! La dame rejoint la tour contre g7 ; le pion b2 peut attendre. Après 28...Fc8 29.Dh4+ Th6 30.Cxh6 gxh6, le roi noir était à nu."),
                hint = t("Line up with the g3 rook.", "Aligne-toi avec la tour g3."),
            ),
            Show(
                fen = "r1b1qb1k/8/p2p3p/3n4/Pn2N2Q/6RP/1p3PP1/1B2R1K1 w - - 0 31",
                text = t("31.Kh2!! A quiet king move in the middle of an attack: the king leaves the back rank, so the e1 rook is free to join in. Karpov replied 31...Qe5 32.Ng5 Qf6.", "31.Rh2 !! Un coup de roi tranquille en pleine attaque : le roi quitte la dernière rangée, et la tour e1 peut attaquer. Karpov a joué 31...De5 32.Cg5 Df6."),
                arrows = listOf("g1h2"),
            ),
            FindMove(
                fen = "r1b2b1k/8/p2p1q1p/3n2N1/Pn5Q/6RP/1p3PPK/1B2R3 w - - 4 33",
                prompt = t("White to play: the e1 rook joins the attack.", "Aux Blancs : la tour e1 entre dans l'attaque."),
                line = listOf("e1e8"),
                explanation = t("33.Re8! pins the f8 bishop, so it no longer guards h6. Karpov tried 33...Bf5 and Kasparov struck: 34.Qxh6+!! (34.Nf7+ even mated faster).", "33.Te8 ! cloue le fou f8, qui ne garde plus h6. Karpov a tenté 33...Ff5 et Kasparov a frappé : 34.Dxh6+ !! (34.Cf7+ matait même plus vite)."),
                hint = t("Pin the bishop that guards h6.", "Cloue le fou qui garde h6."),
            ),
            FindMove(
                fen = "r3Rb1k/8/p2p3q/3n1bN1/Pn6/6RP/1p3PPK/1B6 w - - 0 35",
                prompt = t("After 34.Qxh6+!! Qxh6, White to play: win the queen back with interest.", "Après 34.Dxh6+ !! Dxh6, aux Blancs : reprends la dame avec intérêts."),
                line = listOf("g5f7", "h8h7", "b1f5"),
                explanation = t("35.Nf7+ Kh7 36.Bxf5+ Qg6 37.Bxg6+ Kg7 38.Rxa8: White is a rook up. Karpov resigned on move 41, and Kasparov kept his title, 12½–11½.", "35.Cf7+ Rh7 36.Fxf5+ Dg6 37.Fxg6+ Rg7 38.Txa8 : les Blancs ont une tour de plus. Karpov a abandonné au 41e coup ; Kasparov a gardé son titre, 12½–11½."),
                hint = t("A knight fork comes with check.", "Une fourchette de cavalier, avec échec."),
            ),
        ),
    ),
    // Vladimir Kramnik
    Lesson(
        "h14",
        listOf(
            Show(
                fen = "2rq1rk1/pb1nbppp/1p2pn2/6B1/2BP4/1QN2N2/PP3PPP/2R1R1K1 w - - 8 14",
                text = t("Kramnik–Kasparov, London 2000, game 10. Kramnik took the title in this match. White has an isolated d-pawn and active pieces: the c4 bishop and b3 queen aim at e6.", "Kramnik–Kasparov, Londres 2000, 10e partie. Kramnik a pris le titre dans ce match. Les Blancs ont un pion isolé en d4 et des pièces actives : le fou c4 et la dame b3 visent e6."),
                arrows = listOf("b3e6"),
                highlights = listOf("e6"),
            ),
            FindMove(
                fen = "2rq1rk1/pb2bppp/1p2pn2/8/2BP4/1QN2N2/PP3PPP/2R1R1K1 w - - 0 15",
                prompt = t("White to play: strike at e6.", "Aux Blancs : frappe en e6."),
                line = listOf("c4e6", "f7e6", "b3e6", "g8h8", "e6e7"),
                explanation = t("15.Bxe6! fxe6 16.Qxe6+ Kh8 17.Qxe7: White wins back the piece, is a pawn up, and the black king has lost its f7 pawn.", "15.Fxe6 ! fxe6 16.Dxe6+ Rh8 17.Dxe7 : les Blancs regagnent la pièce, ont un pion de plus, et le roi noir a perdu son pion f7."),
                hint = t("After the sacrifice, a check wins back the piece.", "Après le sacrifice, un échec regagne la pièce."),
            ),
            Show(
                fen = "2r2r1k/p3Q1pp/1p3n2/8/3q4/2N2P2/PP3P1P/2R1R1K1 w - - 0 19",
                text = t("17...Bxf3 18.gxf3 Qxd4 won the pawn back. Now 19.Nb5! gives up b2: the knight heads for d6 and f7. Kasparov took it, 19...Qxb2.", "17...Fxf3 18.gxf3 Dxd4 a repris le pion. Puis 19.Cb5 ! offre b2 : le cavalier file vers d6 et f7. Kasparov l'a pris : 19...Dxb2."),
                arrows = listOf("c3b5", "b5d6"),
            ),
            FindMove(
                fen = "2r2r1k/p3Q1pp/1p3n2/1N6/8/5P2/Pq3P1P/2R1R1K1 w - - 0 20",
                prompt = t("White to play: open the way for the knight.", "Aux Blancs : ouvre la voie au cavalier."),
                line = listOf("c1c8", "f8c8", "b5d6"),
                explanation = t("20.Rxc8! Rxc8 21.Nd6: the knight hits the c8 rook and eyes f7, next to the king. Kasparov played 21...Rb8 22.Nf7+ Kg8.", "20.Txc8 ! Txc8 21.Cd6 : le cavalier attaque la tour c8 et vise f7, près du roi. Kasparov a joué 21...Tb8 22.Cf7+ Rg8."),
                hint = t("Trade rooks first, then jump.", "Échange d'abord les tours, puis saute."),
            ),
            FindMove(
                fen = "1r4k1/p3QNpp/1p3n2/8/8/5P2/Pq3P1P/4R1K1 w - - 4 23",
                prompt = t("White to play: tighten the net.", "Aux Blancs : resserre le filet."),
                line = listOf("e7e6"),
                explanation = t("23.Qe6! threatens Nh6+ Kh8 Qg8+! Nxg8 Nf7#, the smothered mate. 23...Rf8 24.Nd8+ Kh8 25.Qe7 followed.", "23.De6 ! menace Ch6+ Rh8 Dg8+ ! Cxg8 Cf7#, le mat à l'étouffée. Suivirent 23...Tf8 24.Cd8+ Rh8 25.De7."),
                hint = t("Think of a smothered mate.", "Pense au mat à l'étouffée."),
            ),
            Show(
                fen = "3N1r1k/p3Q1pp/1p3n2/8/8/5P2/Pq3P1P/4R1K1 b - - 9 25",
                text = t("Kasparov resigned: Qxf8+ Ng8 Nf7# is threatened, and 25...Rxd8 26.Qxd8+ costs the exchange. Kramnik won the match 8½–6½ without losing a game.", "Kasparov a abandonné : Dxf8+ Cg8 Cf7# menace, et 25...Txd8 26.Dxd8+ coûte la qualité. Kramnik a gagné le match 8½–6½ sans perdre une partie."),
                arrows = listOf("e7f8", "d8f7"),
            ),
        ),
    ),
    // Viswanathan Anand
    Lesson(
        "h15",
        listOf(
            Show(
                fen = "rnbq1rk1/ppp1bpp1/4p2p/3p4/2PPn2B/2N1PN2/PP3PPP/R2QKB1R w KQ - 1 8",
                text = t("Topalov–Anand, Sofia 2010, game 12: the last game, at 5½–5½, on Topalov's home soil. Anand chose the Lasker Defence: 7...Ne4 trades pieces to free Black's game.", "Topalov–Anand, Sofia 2010, 12e partie : la dernière, à 5½–5½, chez Topalov. Anand a choisi la défense Lasker : 7...Ce4 échange des pièces pour se libérer."),
                highlights = listOf("e4"),
            ),
            FindMove(
                fen = "b2r2k1/p1r1q1p1/7p/2p1pP2/2N5/R4PP1/PP3RKP/2Q5 b - - 0 31",
                prompt = t("Black to play: open the long diagonal.", "Aux Noirs : ouvre la grande diagonale."),
                line = listOf("e5e4"),
                explanation = t("31...e4! gives a pawn to open the a8–h1 diagonal. Topalov took it, 32.fxe4? Qxe4+, and his king came under fire.", "31...e4 ! donne un pion pour ouvrir la diagonale a8–h1. Topalov l'a pris, 32.fxe4 ? Dxe4+, et son roi s'est retrouvé sous le feu."),
                hint = t("The a8 bishop wants to see the white king.", "Le fou a8 veut voir le roi blanc."),
            ),
            FindMove(
                fen = "b2r2k1/p1r3p1/7p/2p2P2/2N1q3/R5PK/PP3R1P/2Q5 b - - 1 33",
                prompt = t("Black to play: bring the rook into the attack.", "Aux Noirs : fais entrer la tour dans l'attaque."),
                line = listOf("d8d4", "c4e3", "e4e8"),
                explanation = t("33...Rd4! 34.Ne3 Qe8: the rook rules the fourth rank and the queen heads for h5, straight at the king on h3.", "33...Td4 ! 34.Ce3 De8 : la tour tient la quatrième rangée et la dame file vers h5, droit sur le roi en h3."),
                hint = t("The fourth rank leads to the white king.", "La quatrième rangée mène au roi blanc."),
            ),
            FindMove(
                fen = "b3q1k1/p1r3p1/7p/2p2P2/3r2P1/R3N2K/PP3R1P/2Q5 b - - 0 35",
                prompt = t("Black to play: tear open the king's cover.", "Aux Noirs : déchire l'abri du roi."),
                line = listOf("h6h5"),
                explanation = t("35...h5! hits g4. After 36.Kh4 g5+ 37.fxg6 Qxg6 38.Qf1 Rxg4+ the white king was stuck on the edge of the board.", "35...h5 ! attaque g4. Après 36.Rh4 g5+ 37.fxg6 Dxg6 38.Df1 Txg4+, le roi blanc était coincé au bord de l'échiquier."),
                hint = t("Attack the g4 pawn.", "Attaque le pion g4."),
            ),
            FindMove(
                fen = "b4R2/p3r2k/6q1/2p2N1p/6r1/6RK/PP5P/5Q2 b - - 7 42",
                prompt = t("Black to play: a forcing line wins the queen.", "Aux Noirs : une suite forcée gagne la dame."),
                line = listOf("g4g3", "h2g3", "g6g4", "h3h2", "e7e2"),
                explanation = t("42...Rxg3+ 43.hxg3 Qg4+ 44.Kh2 Re2+ 45.Kg1 Rg2+! 46.Qxg2 Bxg2: the a8 bishop has the last word, and the ending is won.", "42...Txg3+ 43.hxg3 Dg4+ 44.Rh2 Te2+ 45.Rg1 Tg2+ ! 46.Dxg2 Fxg2 : le fou a8 a le dernier mot, et la finale est gagnée."),
                hint = t("Only checks; the a8 bishop finishes the job.", "Que des échecs ; le fou a8 conclut."),
            ),
            Show(
                fen = "8/5Nqk/3R4/p6p/P1p5/6PK/8/8 w - - 2 57",
                text = t("56...Qg7 and Topalov resigned. Anand won the match 6½–5½ and kept his title, winning the last game with Black.", "56...Dg7 et Topalov a abandonné. Anand a gagné le match 6½–5½ et gardé son titre, en gagnant la dernière partie avec les Noirs."),
            ),
        ),
    ),
    // Magnus Carlsen
    Lesson(
        "h16",
        listOf(
            Show(
                fen = "rnbqk2r/pp2bppp/3p1n2/4p3/4P3/1N3P2/PPP3PP/RNBQKB1R w KQkq - 2 7",
                text = t("Carlsen–Karjakin, New York 2016, rapid tiebreak game 4. After 6–6 in classical games, Carlsen led 2–1: a draw was enough, but he played to win. 7.c4 grips d5.", "Carlsen–Kariakine, New York 2016, 4e partie rapide de départage. Après 6–6 en lent, Carlsen menait 2–1 : la nulle suffisait, mais il a joué pour gagner. 7.c4 tient d5."),
                arrows = listOf("c2c4"),
            ),
            FindMove(
                fen = "r4bk1/5pp1/1pqp4/1N6/2P1Pp1P/1r3P2/3R1Q1P/3R2K1 w - - 0 35",
                prompt = t("White to play: win material.", "Aux Blancs : gagne du matériel."),
                line = listOf("b5d4", "c6c4", "d4b3"),
                explanation = t("35.Nd4! hits the queen and shuts the b3 rook out. 35...Qxc4 36.Nxb3 Qxb3: Carlsen has won the exchange for a pawn.", "35.Cd4 ! attaque la dame et enferme la tour b3. 35...Dxc4 36.Cxb3 Dxb3 : Carlsen a gagné la qualité contre un pion."),
                hint = t("Hit the queen and cut off the b3 rook.", "Attaque la dame et coupe la tour b3."),
            ),
            Show(
                fen = "6k1/r3bpp1/1p1p4/5R1P/4Pp1q/5P2/3Q2KP/2R5 w - - 15 47",
                text = t("Carlsen's rooks reached f5 and c1, and the h5 pawn cramps Black's king. 47.Qxf4 took a pawn, and Karjakin hit back: 47...Ra2+.", "Les tours de Carlsen sont en f5 et c1, et le pion h5 gêne le roi noir. 47.Dxf4 a pris un pion, et Kariakine a riposté : 47...Ta2+."),
                arrows = listOf("d2f4"),
            ),
            FindMove(
                fen = "6k1/4bpp1/1p1p4/5R1P/4PQ1q/5P2/r5KP/2R5 w - - 1 48",
                prompt = t("White to play: get out of check. Only one move keeps the win.", "Aux Blancs : pare l'échec. Un seul coup garde le gain."),
                line = listOf("g2h1"),
                explanation = t("48.Kh1! Kg1 or Kf1 run into Qf2 and mate, and blocks on c2 or d2 lose too. Then 48...Qf2 49.Rc8+ Kh7, and Carlsen found the finish.", "48.Rh1 ! Rg1 ou Rf1 tombent sur Df2 et mat, et interposer en c2 ou d2 perd aussi. Puis 48...Df2 49.Tc8+ Rh7, et Carlsen a trouvé la fin."),
                hint = t("Blocking with the queen or rook fails.", "Interposer la dame ou la tour échoue."),
            ),
            FindMove(
                fen = "2R5/4bppk/1p1p4/5R1P/4PQ2/5P2/r4q1P/7K w - - 5 50",
                prompt = t("White to play and mate.", "Aux Blancs : mate."),
                line = listOf("f4h6", "h7h6", "c8h8"),
                explanation = t("50.Qh6+!! Kxh6 51.Rh8# (or 50...gxh6 51.Rxf7#). Karjakin resigned at once.", "50.Dh6+ !! Rxh6 51.Th8# (ou 50...gxh6 51.Txf7#). Kariakine a abandonné aussitôt."),
                hint = t("A queen sacrifice opens the h-file.", "Un sacrifice de dame ouvre la colonne h."),
            ),
            Show(
                fen = "2R5/4bppk/1p1p3Q/5R1P/4P3/5P2/r4q1P/7K b - - 6 50",
                text = t("The final position, after 50.Qh6+!!. Carlsen won the tiebreak 3–1 and kept his title on his 26th birthday, with a two-move mate.", "La position finale, après 50.Dh6+ !!. Carlsen a gagné le départage 3–1 et gardé son titre le jour de ses 26 ans, sur un mat en deux coups."),
                arrows = listOf("c8h8"),
            ),
        ),
    ),
    // Ding Liren
    Lesson(
        "h17",
        listOf(
            Show(
                fen = "1r2qrk1/4bppp/2n1bn2/p1ppp3/2N1P3/1PNPB2P/2P2PP1/RB1Q1RK1 w - - 0 19",
                text = t("Nepomniachtchi–Ding, Astana 2023, rapid tiebreak game 4. Classical 7–7, then three rapid draws: this game decides the title. Ding, Black, just played 18...d5.", "Nepomniachtchi–Ding, Astana 2023, 4e partie rapide de départage. 7–7 en lent, puis trois nulles : cette partie décide du titre. Ding, avec les Noirs, a joué 18...d5."),
                highlights = listOf("d5"),
            ),
            FindMove(
                fen = "4rrk1/2b3pp/2nq4/p1p2p2/2P1P3/2P2QPP/R2B1P2/1B2R1K1 b - - 0 30",
                prompt = t("Black to play, a pawn down: find the knight's best route.", "Aux Noirs, avec un pion de moins : trouve la route du cavalier."),
                line = listOf("c6e5"),
                explanation = t("30...Ne5! hits the queen and heads for d3. After 31.Qg2 Nd3 32.Bxd3 Qxd3 Ding's queen was very active and soon won back the pawns.", "30...Ce5 ! attaque la dame et file vers d3. Après 31.Dg2 Cd3 32.Fxd3 Dxd3, la dame de Ding était très active et a vite regagné les pions."),
                hint = t("Hit the queen on the way to d3.", "Attaque la dame en route vers d3."),
            ),
            FindMove(
                fen = "8/6pk/6rp/p4Q2/1bp4P/4B1P1/4qP2/2R3K1 b - - 0 48",
                prompt = t("Black to play: the passed c-pawn needs support.", "Aux Noirs : le pion c passé a besoin de soutien."),
                line = listOf("e2d3"),
                explanation = t("48...Qd3! The queen backs the c-pawn and watches d1 and b1. From now on the pawn is Black's trump: ...c3 comes next.", "48...Dd3 ! La dame soutient le pion c et surveille d1 et b1. Dès lors, le pion est l'atout noir : ...c3 va suivre."),
                hint = t("Centralise the queen next to the pawn.", "Centralise la dame près du pion."),
            ),
            FindMove(
                fen = "8/6pk/5r1p/p7/1bp3QP/3qB1P1/5P2/2R3K1 b - - 4 50",
                prompt = t("Black to play: push your trump.", "Aux Noirs : pousse ton atout."),
                line = listOf("c4c3"),
                explanation = t("50...c3! The pawn is backed by the b4 bishop and the d3 queen, and White's pieces are tied up stopping it.", "50...c3 ! Le pion est soutenu par le fou b4 et la dame d3, et les pièces blanches s'épuisent à le freiner."),
                hint = t("The passed pawn is well supported.", "Le pion passé est bien soutenu."),
            ),
            FindMove(
                fen = "8/2Q3pk/7p/8/1b1B3P/p1p3P1/5P1K/1q6 b - - 1 59",
                prompt = t("Black to play: guard your king, then run with the pawns.", "Aux Noirs : protège ton roi, puis pousse les pions."),
                line = listOf("b1g6", "c7c4", "c3c2"),
                explanation = t("59...Qg6! stops Qxg7#, and after 60.Qc4 c2 the two passed pawns are too much for White.", "59...Dg6 ! empêche Dxg7#, et après 60.Dc4 c2 les deux pions passés sont trop forts pour les Blancs."),
                hint = t("First cover g7.", "Couvre d'abord g7."),
            ),
            Show(
                fen = "8/6pk/8/5q1P/5b2/4B1p1/Q1p5/5K2 w - - 0 69",
                text = t("68...Bxf4 and Nepomniachtchi resigned: his king cannot survive the pawns and the queen. Ding won the tiebreak 2½–1½ and became the 17th world champion.", "68...Fxf4 et Nepomniachtchi a abandonné : son roi ne résiste pas aux pions et à la dame. Ding a gagné le départage 2½–1½ et est devenu le 17e champion du monde."),
            ),
        ),
    ),
    // Gukesh Dommaraju
    Lesson(
        "h18",
        listOf(
            Show(
                fen = "rn2kb1r/pp3p1p/2p2np1/3p4/3P2P1/1PN2N1P/1Pb1PP2/R1B1KB1R w KQkq - 1 11",
                text = t("Gukesh–Ding, Singapore 2024, game 3. Ding won game 1; Gukesh needs a win. After an early queen trade, Ding's bishop went to c2. Watch it: it may get stuck there.", "Gukesh–Ding, Singapour 2024, 3e partie. Ding a gagné la 1re ; Gukesh doit gagner. Après l'échange des dames, le fou noir est allé en c2. Surveille-le : il peut y rester coincé."),
                highlights = listOf("c2"),
            ),
            FindMove(
                fen = "r3kb2/pp1n1pn1/2p3p1/3p2Pr/3P4/1PN2PB1/1PbNP3/R3KBR1 w Qq - 3 19",
                prompt = t("White to play: open the centre.", "Aux Blancs : ouvre le centre."),
                line = listOf("e2e4", "d5e4", "f3e4"),
                explanation = t("19.e4! dxe4 20.fxe4: the centre opens while Black's king is still on e8, and the c2 bishop is cut off from its own camp.", "19.e4 ! dxe4 20.fxe4 : le centre s'ouvre alors que le roi noir est encore en e8, et le fou c2 est coupé de son camp."),
                hint = t("Challenge d5 with a pawn.", "Attaque d5 avec un pion."),
            ),
            FindMove(
                fen = "r3k3/pp1n1pb1/2p3p1/6Pr/3nP3/1PN5/1PbN1B2/2R1KBR1 w q - 2 23",
                prompt = t("White to play: win the c2 bishop.", "Aux Blancs : gagne le fou c2."),
                line = listOf("c3e2", "d4b3", "c1c2", "b3d2", "e1d2"),
                explanation = t("23.Ne2! hits the d4 knight, the bishop's only guard. 23...Nxb3 24.Rxc2 Nxd2 25.Kxd2: White has an extra piece for two pawns.", "23.Ce2 ! attaque le cavalier d4, seul défenseur du fou. 23...Cxb3 24.Txc2 Cxd2 25.Rxd2 : les Blancs ont une pièce de plus contre deux pions."),
                hint = t("Challenge the knight that guards it.", "Attaque le cavalier qui le protège."),
            ),
            Show(
                fen = "4k3/1p1r1pb1/p1p3p1/4n1P1/3NP3/1P6/4KBBr/3R2R1 w - - 5 32",
                text = t("Ding, short of time again, has active rooks, but White's minor pieces rule. 32.Bg3 chased the h2 rook back to h5.", "Ding, de nouveau à court de temps, a des tours actives, mais les pièces mineures blanches dominent. 32.Fg3 a renvoyé la tour h2 en h5."),
                arrows = listOf("f2g3"),
            ),
            FindMove(
                fen = "4k3/1p1r1p2/p1p3p1/6r1/3bP3/1P3KB1/6B1/3R3R w - - 0 36",
                prompt = t("White to play: activate the bishop with tempo.", "Aux Blancs : active le fou avec gain de temps."),
                line = listOf("g2h3"),
                explanation = t("36.Bh3! hits the d7 rook with tempo. 36...f5 37.Bf4 followed, chasing the g5 rook too: the two bishops now control the board.", "36.Fh3 ! attaque la tour d7 avec gain de temps. Suivirent 36...f5 37.Ff4, qui chasse aussi la tour g5 : les deux fous contrôlent l'échiquier."),
                hint = t("Hit the d7 rook.", "Attaque la tour d7."),
            ),
            Show(
                fen = "4k3/1p1r4/p1p3p1/5p1r/3bPB2/1P3K1B/8/3R3R w - - 2 38",
                text = t("Final position: Ding lost on time, and 38.Bxf5! would have won anyway. Gukesh levelled the match at 1½–1½ and went on to win it 7½–6½.", "Position finale : Ding a perdu au temps, et 38.Fxf5 ! gagnait de toute façon. Gukesh a égalisé à 1½–1½, puis a gagné le match 7½–6½."),
                arrows = listOf("h3f5"),
            ),
        ),
    ),
    // Javokhir Sindarov
    Lesson(
        "h19",
        listOf(
            Show(
                fen = "2kr3r/1ppqbpp1/p1npb2p/8/7P/2P1BN2/PPPQ1PP1/1K2RB1R w - - 4 14",
                text = t("Gukesh–Sindarov, Geneva 2026, game 12, on Sindarov's 21st birthday; he led 6–5. A Petrov Defence with both kings castled long. Watch the e-file.", "Gukesh–Sindarov, Genève 2026, 12e partie, le jour des 21 ans de Sindarov ; il menait 6–5. Une défense Petrov, les deux rois au grand roque. Surveille la colonne e."),
                highlights = listOf("e1", "e8"),
            ),
            FindMove(
                fen = "1k4r1/1pp1rp2/p1bpq1p1/7p/2PB1bPP/1PPB1P2/P1K2Q2/6RR b - - 4 29",
                prompt = t("Black to play: take over the e-file.", "Aux Noirs : prends la colonne e."),
                line = listOf("g8e8", "g4h5", "g6h5"),
                explanation = t("29...Rge8! doubles the rooks on the open e-file. 30.gxh5 gxh5: Black's pieces are ready, and the white king has few defenders.", "29...Tge8 ! double les tours sur la colonne e ouverte. 30.gxh5 gxh5 : les pièces noires sont prêtes, et le roi blanc a peu de défenseurs."),
                hint = t("Double the rooks.", "Double les tours."),
            ),
            FindMove(
                fen = "1k2r3/1pp1rpR1/p1bpq3/7p/2PB1b1P/1PPB1P2/P1K2Q2/7R b - - 1 31",
                prompt = t("Black to play: prepare a trap for the d4 bishop.", "Aux Noirs : prépare un piège au fou d4."),
                line = listOf("c6d7"),
                explanation = t("31...Bd7! clears c6 for the pawn: ...c5 will hit the d4 bishop. Gukesh, short of time, replied 32.Qg2.", "31...Fd7 ! libère c6 pour le pion : ...c5 va attaquer le fou d4. Gukesh, pressé par la pendule, a répondu 32.Dg2."),
                hint = t("Clear the c-pawn's path.", "Libère la route du pion c."),
            ),
            FindMove(
                fen = "1k2r3/1ppbrpR1/p2pq3/7p/2PB1b1P/1PPB1P2/P1K3Q1/7R b - - 3 32",
                prompt = t("Black to play: chase the bishop.", "Aux Noirs : chasse le fou."),
                line = listOf("c7c5"),
                explanation = t("32...c5! The bishop must leave d4. After 33.Bf2, Sindarov found a stunning blow on e2.", "32...c5 ! Le fou doit quitter d4. Après 33.Ff2, Sindarov a trouvé un coup foudroyant en e2."),
                hint = t("A pawn move.", "Un coup de pion."),
            ),
            Show(
                fen = "1k2r3/1p1brpR1/p2pq3/2p4p/2P2b1P/1PPB1P2/P1K2BQ1/7R b - - 1 33",
                text = t("33...Qe2+!! 34.Bxe2 Rxe2+ and the rooks sweep the second rank: the f2 bishop and the g2 queen fall. (33...Qf5 also won.)", "33...De2+ !! 34.Fxe2 Txe2+ et les tours balaient la deuxième rangée : le fou f2 puis la dame g2 tombent. (33...Df5 gagnait aussi.)"),
                arrows = listOf("e6e2"),
            ),
            Show(
                fen = "1k2r3/1p1brpR1/p2p4/2p4p/2P2b1P/1PPB1P2/P1K1qBQ1/7R w - - 2 34",
                text = t("Gukesh resigned. Sindarov led 7–5, and a draw in game 13 made him the 19th world champion, 7½–5½: the first from Uzbekistan.", "Gukesh a abandonné. Sindarov menait 7–5, et la nulle de la 13e partie a fait de lui le 19e champion du monde, 7½–5½ : le premier Ouzbek."),
                highlights = listOf("e2"),
            ),
        ),
    ),
)

private fun t(en: String, fr: String) = LocalizedText(en, fr)
