# Notchess

Un coach d'échecs Android qui te guide pas à pas, sur l'échiquier, jusqu'au
plus haut niveau : un **parcours arcade** (règles, tactiques, ouvertures,
finales, stratégie…), de **vraies parties contre Stockfish** qui s'adapte à ton
niveau et te tire toujours vers le haut, et tes **erreurs transformées en
révisions**. À ton rythme, sans limite.

Kotlin · Jetpack Compose · Material 3 · Android 8.0 (API 26) et plus.

## Ce que fait l'app

- **Parcours arcade** : 10 mondes, 108 étapes, des règles jusqu'à la maîtrise.
  Chaque étape se joue sur l'échiquier, pas de blabla :
  - **leçons** : le coach montre (flèches, cases), puis tu trouves le coup,
    tu ramasses des cibles, ou tu joues la position jusqu'au mat, à la
    promotion ou à la nulle contre Stockfish ;
  - **séries d'entraînement** : des puzzles du thème de l'étape, à ton niveau ;
  - **révisions** : tes propres erreurs, rejouées ;
  - **boss** à la fin de chaque monde : une partie contre Stockfish. Tu vas
    vite ? Défie le boss suivant en avance et le monde s'ouvre tout de suite.
- **Plan du jour** : une étape, des révisions, des puzzles et une partie
  classée, dosés selon tes 14 derniers jours.
- **Test de placement** au premier lancement : 8 puzzles pour fixer ton niveau
  de départ (ou choisis-le toi-même).
- **Parties contre Stockfish 19**, embarqué dans l'app (hors ligne).
  L'adversaire joue un peu au-dessus de ton Elo (+60), de ~200 jusqu'à 3190,
  puis à pleine puissance, sans limite. Tu joues librement : pendant la partie,
  seul Stockfish réfléchit à son propre coup, personne ne juge les tiens.
  Indice en deux temps (la pièce, puis le coup), annuler, tourner, abandonner,
  et ◀ ▶ pour revoir les coups déjà joués (jamais ceux à venir).
- **Analyse en une fois, à la fin** : le coach analyse toute la partie d'un coup
  (deux lignes avant chacun de tes coups, et chaque erreur ou coup brillant
  revérifié plus profond : pas de fausse alerte). Le bilan s'ouvre aussitôt et
  se remplit quand l'analyse est prête.
- **Stratégie invisible du coach** : rien ne s'affiche, mais le rythme suit le
  tien. Tu progresses vite : dès la 2e victoire classée d'affilée, chaque
  victoire relève l'adversaire de +100, sans plafond, et l'Elo monte plus vite.
  Tu progresses lentement : l'adversaire reste au-dessus de toi (jamais moins de
  +30) pour te tirer vers le haut, mais les parties restent gagnables.
- **Bilan de partie** : la courbe d'évaluation, ta précision, chaque coup jugé
  (du coup brillant !! à la gaffe ??) avec le mot du coach et le meilleur coup.
  Lecture automatique, coup par coup (◀ ▶, premier, dernier) et d'un moment fort
  à l'autre. Chaque erreur devient une **révision** (répétition espacée : elle
  revient de plus en plus tard tant que tu la réussis).
- **Tactiques** : des puzzles Lichess (licence CC0) un cran au-dessus de ton
  classement de puzzles, par thème. ◀ ▶ pour revoir les coups déjà joués.
- **Import de tes parties** chess.com et Lichess : Stockfish les analyse sur le
  téléphone et tes erreurs partent en révision.
- **Jeu en ligne sur Lichess** (connexion OAuth sur lichess.org) : parties
  amicales ou classées contre des humains, coach éteint pendant la partie
  (fair-play), puis « Trouver mes erreurs » à la fin.
- Sons, rappel quotidien, coordonnées de l'échiquier, **anglais ou français**
  (anglais par défaut) dans les Réglages.
- Une partie est **classée** seulement si tu n'as pris aucune aide. Tout est
  enregistré sur le téléphone ; la partie en cours se reprend après fermeture.

## Installer l'app

Chaque push sur `main` construit l'APK et le publie dans la release
[**latest**](../../releases/tag/latest). Sur le téléphone : télécharger
`notchess.apk`, l'ouvrir, autoriser l'installation. Les versions suivantes
s'installent par-dessus (même clé de signature).

Chaque branche a aussi son APK dans l'onglet **Actions** (artefact
`notchess-apk`).

## Développer

Prérequis : JDK 17 et le SDK Android avec le NDK (Android Studio suffit).

```sh
tools/build-stockfish.sh         # Stockfish 19 pour Android + son réseau NNUE (une fois)
tools/build-stockfish.sh --host  # Stockfish pour cet ordinateur, pour les tests de :core
tools/build-puzzles.sh           # pack de puzzles depuis la base Lichess (zstd et python3 requis)
./gradlew :core:test             # tests du moteur d'échecs, du coach et des puzzles
./gradlew :app:assembleDebug     # APK dans app/build/outputs/apk/debug/
./gradlew :app:connectedDebugAndroidTest  # sur un émulateur : vrai Stockfish, partie au doigt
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
| `tools/` | Compilation de Stockfish, pièces SVG et script qui génère `PieceVectors.kt`. |

Pour régénérer les pièces : `python3 tools/pieces2kt.py tools/pieces app/src/main/java/app/notchess/ui/board/PieceVectors.kt`.

## Feuille de route

1. **Base** : règles, échiquier, design, CI. ✅
2. **Parties contre Stockfish** : moteur embarqué, adversaire adaptatif, coach
   coup par coup. ✅
3. **Bilan de partie** et **révisions espacées**. ✅
4. **Leçons interactives**, séries, boss et contenu des 10 mondes. ✅
5. **Tactiques** Lichess, placement, plan du jour. ✅
6. **Import** chess.com / Lichess et **jeu en ligne** via Lichess. ✅
7. **Play Store** : fiche, captures et règles prêtes dans
   [docs/PLAY_STORE.md](docs/PLAY_STORE.md) ; la publication demande ton propre
   compte développeur Google.

## Licence

Notchess est un logiciel libre sous **GNU GPL v3** (voir [LICENSE](LICENSE)) :
tu peux l'utiliser, l'étudier, le modifier et le redistribuer, à condition de
garder la même licence et de fournir le code source. C'est aussi la licence de
Stockfish, embarqué dans l'app.

## Crédits

Voir [CREDITS.md](CREDITS.md).
