# Notchess

Un coach d'échecs Android qui te guide pas à pas, sur l'échiquier, jusqu'au
plus haut niveau : un **parcours arcade** (règles, tactiques, ouvertures,
finales, stratégie…), de **vraies parties contre Stockfish** qui s'adapte à ton
niveau et te tire toujours vers le haut, et tes **erreurs transformées en
révisions**. À ton rythme, sans limite.

Kotlin · Jetpack Compose · Material 3 · Android 8.0 (API 26) et plus.

## Ce que fait l'app

- **Parcours arcade** : 20 mondes, 228 étapes, des règles jusqu'au niveau du
  moteur, sur une carte illustrée, en clair ou en sombre : chaque monde a sa
  couleur, son paysage animé et ses îles flottantes, et ta pièce avance d'étape
  en étape à chaque réussite.
  Chaque étape se joue sur l'échiquier, sans longs textes :
  - **leçons** : le coach montre (flèches, cases), puis tu trouves le coup,
    tu ramasses des cibles, ou tu joues la position jusqu'au mat, à la
    promotion ou à la nulle contre Stockfish ;
  - **séries d'entraînement** : des puzzles du thème de l'étape ; seules les
    positions trouvées du premier coup comptent. Les puzzles suivent ton
    niveau quand il dépasse celui du monde (jusqu'à 300 points au-dessus) ;
  - **contrôle du monde** : 10 positions sur ses thèmes, sans indice, réussi
    avec 7 trouvées du premier coup ;
  - **partie** contre Stockfish un peu sous le boss (à ton niveau si tu es plus
    fort), une victoire suffit ;
  - **révisions** : tes propres erreurs, rejouées ;
  - **boss** à la fin de chaque monde : un match contre Stockfish, **4 victoires
    sur 5** en alternant les couleurs. Les parties peuvent être espacées ; à la
    deuxième partie perdue ou nulle, le match repart de zéro. Le boss suivant
    peut être défié en avance : sa victoire ouvre le monde aussitôt.
  - Les 20 mondes suivent une seule courbe : des marches d'environ 200 points
    au début, où l'on progresse vite, puis de plus en plus petites (environ 100
    vers le sommet). Les boss, des niveaux mesurés, vont du débutant (640 au
    monde 1) jusqu'à **Stockfish à pleine puissance** au monde 20 : finir le
    parcours, c'est battre le moteur en match. Les séries de puzzles suivent la
    même courbe.
- **Histoire** : les 19 champions du monde, de Steinitz à Sindarov, dans
  l'ordre. Pour chacun, une de ses parties rejouée sur l'échiquier : tu trouves
  les coups décisifs, et une phrase dit ce qu'il a apporté aux échecs.
- **Plan du jour** : une étape, des révisions, des puzzles et une partie
  classée, dosés selon tes 14 derniers jours.
- **Test de placement** au premier lancement : 8 puzzles pour fixer ton niveau
  de départ (ou choisis-le toi-même). Le Parcours commence au monde de ce
  niveau ; tant que l'Elo est provisoire, il peut redescendre au monde de l'Elo
  calculé, jamais monter.
- **Parties contre Stockfish 19**, embarqué dans l'app (hors ligne).
  L'adversaire joue un peu au-dessus de ton Elo (+60), d'environ 350 jusqu'à
  Stockfish à pleine puissance (environ 3350), ou à la force que tu choisis.
  Toutes les cadences (bullet, blitz, rapide, classique) ou sans pendule, ta
  couleur au choix. Indice en deux temps (la pièce, puis le coup), annuler,
  tourner, abandonner, coups anticipés (un ou plusieurs), et ◀ ▶ pour revoir
  les coups. À côté de chaque joueur, ses pièces d'avance et son avantage
  (+1, +3, +9…).
- **Échiquier libre** : seul ou avec un ami sur le même téléphone, avec ou sans
  pendule, nulle d'un commun accord et abandon de chaque camp.
- **Un Elo mesuré, pas inventé** : chaque niveau de l'adversaire a été mesuré
  sur plus de 2 000 parties contre les niveaux calibrés de Stockfish (UCI_Elo
  1320 à 2700, son échelle CCRL blitz), avec `tools/calibrate_elo.py`. Ton Elo
  (Glicko-2) bouge selon la force mesurée de l'adversaire. C'est l'échelle des
  moteurs : elle ne se convertit pas exactement en Elo FIDE ou chess.com.
- **Analyse de fin de partie** : toute la partie est analysée en une passe
  après le dernier coup (deux lignes avant chacun de tes coups, et chaque erreur
  ou coup brillant revérifié plus profond : pas de fausse alerte).
- **Rythme adaptatif** : l'adversaire suit ta progression, sans réglage à
  faire. Tu progresses vite : dès la 2e victoire classée d'affilée, chaque
  victoire relève l'adversaire de +100, sans plafond, et l'Elo monte plus vite.
  Tu progresses lentement : l'adversaire reste au-dessus de toi (jamais moins de
  +30) pour te tirer vers le haut, mais les parties restent gagnables.
- **Bilan de partie**, pour toutes les parties (Stockfish, Parcours, échiquier
  libre, Lichess, parties importées) : la précision des deux camps, leur
  **classement de la partie** (le niveau auquel chacun a joué cette partie, sur
  l'échelle de ton Elo, d'après la précision, les erreurs, le jeu de
  l'adversaire et le résultat), leurs **statistiques avancées** (ouverture,
  tactique, stratégie, finale), la courbe d'évaluation, l'ouverture, chaque
  coup jugé (du coup brillant !! à la gaffe ??) avec le mot du coach et le
  meilleur coup. Lecture automatique, coup par coup et d'un moment fort à
  l'autre. Un autre coup joué sur l'échiquier ouvre une **variante** que
  Stockfish évalue. Chaque erreur devient une **révision** (répétition espacée :
  elle revient de plus en plus tard tant que tu la réussis).
- **Refaire mes erreurs** : les moments critiques de tes parties, rejoués avec
  les derniers coups qui y mènent, trois essais (un coup aussi bon que le
  meilleur compte, Stockfish le vérifie), indice, solution, et sur l'échiquier
  pourquoi ton coup était une erreur et la bonne suite. Depuis les Révisions ou
  le bilan d'une partie.
- **Explorateur** (bouton Analyse du bilan) : les trois meilleures suites de
  Stockfish, les parties de maîtres passées par la position (explorateur
  d'ouvertures de Lichess, avec ton compte Lichess relié : pourcentage de gains
  des Blancs, de nulles et des Noirs, pour chaque coup) et les mêmes
  statistiques d'après tes propres parties.
- **Répertoire d'ouvertures** : tes lignes avec les Blancs et les Noirs,
  construites sur l'échiquier de l'explorateur ou proposées d'après ce que tu
  joues le plus, puis entraînées en répétition espacée (l'app joue
  l'adversaire, tu trouves tes coups). Le bilan dit où la partie a quitté ton
  répertoire.
- **Historique** de toutes tes parties, filtré par provenance ; l'analyse se
  fait à l'ouverture du bilan (celle des parties récentes est gardée).
- **Tactiques** : des puzzles Lichess (licence CC0) un cran au-dessus de ton
  classement de puzzles : classés, par thème, survie et contre la montre.
  ◀ ▶ pour revoir les coups déjà joués.
- **Import de tes parties** chess.com et Lichess : Stockfish les analyse sur le
  téléphone et tes erreurs partent en révision.
- **Jeu en ligne sur Lichess** (connexion OAuth sur lichess.org), dans les
  règles de l'API Lichess : parties rapides et classiques contre les joueurs
  de Lichess, blitz en défi à un ami ou contre l'IA de Lichess ; le bullet et le
  blitz en appariement libre s'ouvrent sur Lichess, puis reviennent dans tes
  parties. Nulle et reprise de coup proposées ou répondues, victoire réclamée
  quand l'adversaire est parti. Coach éteint pendant la partie (fair-play),
  bilan à la fin.
- **Notifications illustrées**, chacune avec son interrupteur : rappel quotidien à
  l'heure choisie, série de jours, révisions, défis et encouragements, bilan de la
  semaine, nouvelles versions. Jamais plus de deux rappels par jour.
- Sons, coordonnées de l'échiquier, **anglais ou français** (anglais par défaut)
  dans les Réglages.
- Une partie est **classée** seulement si tu n'as pris aucune aide. Tout est
  enregistré sur le téléphone ; la partie en cours se reprend après fermeture.
- **Clair ou sombre dans toute l'app**, au choix ou selon le téléphone : une
  scène animée propre à chaque écran, un décor vivant derrière tous, et chaque
  fin de partie mise en scène. Tout est dessiné par l'app, sans image à
  télécharger.

## Installer l'app

Chaque version a deux fichiers :

| Fichier | Pour qui |
|---|---|
| `notchess.apk` | **La première installation** : l'app complète. |
| `notchess-from-<version>.patch` | **Ceux qui ont déjà l'app** : seulement ce qui a changé. L'app le télécharge elle-même, il n'y a rien à ouvrir. |

La première fois, sur le téléphone : télécharger
[`notchess.apk`](../../releases/latest/download/notchess.apk), l'ouvrir, autoriser
l'installation.

Ensuite, l'app s'occupe du reste. Une fois par jour, même fermée, elle regarde si une
nouvelle version est sortie, prévient par une notification (une seule par version) et
la propose à l'ouverture, sans jamais interrompre une partie. Elle ne
télécharge que ce qui a changé (quelques Mo le plus souvent), vérifie l'empreinte du
fichier, puis Android demande de confirmer. La progression est conservée.

Depuis une version antérieure à la 2.3.0, l'installation se fait une dernière fois à
la main, par-dessus l'app existante.

### Publier une version

1. Changer `versionName` dans `app/build.gradle.kts`.
2. Écrire `release-notes/<version>.md`, avec les nouveautés que l'app affiche dans les
   deux commentaires `<!-- app:en` et `<!-- app:fr` (4 lignes au plus chacun).
3. Fusionner dans `main` : la CI construit, teste sur émulateur (dont la mise à jour
   depuis l'app publiée), signe avec la [clé privée](docs/SIGNATURE.md) et publie les
   deux fichiers. Celui de la mise à jour part de la version écrite dans son nom ou de
   toute version plus récente, tant que Stockfish et son réseau n'ont pas changé.

Chaque push sur `main` remplace aussi la préversion
[**latest**](../../releases/tag/latest), et chaque branche a son APK de test dans
l'onglet **Actions** (artefact `notchess-apk`).

## Développer

Prérequis : JDK 17 et le SDK Android avec le NDK (Android Studio suffit).

```sh
tools/build-stockfish.sh         # Stockfish 19 pour Android + son réseau NNUE (une fois)
tools/build-stockfish.sh --host  # Stockfish pour cet ordinateur, pour les tests de :core
tools/build-puzzles.sh           # pack de puzzles depuis la base Lichess (zstd et python3 requis)
./gradlew :core:test             # tests du moteur d'échecs, du coach et des puzzles
./gradlew :app:assembleGithubDebug   # APK dans app/build/outputs/apk/github/debug/
./gradlew :app:connectedGithubDebugAndroidTest  # sur un émulateur : vrai Stockfish, partie au doigt
```

Le script télécharge les sources officielles de Stockfish à un commit fixé et
vérifie l'empreinte SHA-256 du réseau. Sans lui, l'app se construit quand même
mais l'écran de partie affiche « Stockfish n'est pas inclus dans cette version ».
De même, sans `tools/build-puzzles.sh`, l'onglet Tactiques indique que les
puzzles ne sont pas inclus. La CI fait tout cela à chaque push, puis joue une
partie et résout des puzzles sur un émulateur Android 14 et joint les captures
(artefact `emulateur`).

| Dossier | Contenu |
| --- | --- |
| `core/` | Kotlin pur, sans Android : règles, coach, parcours. Testé en local. |
| `app/` | L'app Android (Compose). |
| `tools/` | Compilation de Stockfish, signature et publication des versions, calibration de l'Elo (`calibrate_elo.py`) et du classement de la partie (`calibrate_game_rating.py`), pièces SVG et script qui génère `PieceVectors.kt`. |

Pour régénérer les pièces : `python3 tools/pieces2kt.py tools/pieces app/src/main/java/app/notchess/ui/board/PieceVectors.kt`.

## Avancement

Terminé :

1. **Base** : règles, échiquier, design, CI.
2. **Parties contre Stockfish** : moteur embarqué, adversaire adaptatif, coach
   coup par coup.
3. **Bilan de partie** et **révisions espacées**.
4. **Leçons interactives**, séries, contrôles, boss et contenu des 20 mondes.
5. **Tactiques** Lichess, placement, plan du jour.
6. **Import** chess.com / Lichess et **jeu en ligne** via Lichess.
7. **Toutes les cadences**, coups anticipés, bilan des deux camps avec
   classement de la partie, statistiques avancées et variantes, historique
   des parties.
8. **Refaire mes erreurs**, explorateur (Stockfish, maîtres, mes parties) et
   répertoire d'ouvertures avec entraînement.
9. **Mises à jour depuis l'app**, APK optimisé et signé avec une clé privée.

À venir :

10. **Play Store** : fiche, captures et procédure de publication dans
   [docs/PLAY_STORE.md](docs/PLAY_STORE.md).

## Licence

Notchess est un logiciel libre sous **GNU GPL v3** (voir [LICENSE](LICENSE)) :
tu peux l'utiliser, l'étudier, le modifier et le redistribuer, à condition de
garder la même licence et de fournir le code source. C'est aussi la licence de
Stockfish, embarqué dans l'app.

## Crédits

Voir [CREDITS.md](CREDITS.md).
