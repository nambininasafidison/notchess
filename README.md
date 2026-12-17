# Chess Coach

Un coach d'échecs Android qui te guide pas à pas, sur l'échiquier, jusqu'au
plus haut niveau : un **parcours arcade** (règles, tactiques, ouvertures,
finales, stratégie…), de **vraies parties contre Stockfish** qui s'adapte à ton
niveau et te tire toujours vers le haut, et tes **erreurs transformées en
révisions**. À ton rythme, sans limite.

Kotlin · Jetpack Compose · Material 3 · Android 8.0 (API 26) et plus.

## Ce qui marche aujourd'hui (étapes 1 et 2)

- Moteur de règles complet et testé : coups légaux, roque, prise en passant,
  promotion, échec et mat, pat, répétition, 50 coups, matériel insuffisant,
  FEN, notation algébrique **française** (C, F, T, D, R) et anglaise, PGN.
  Validé par perft jusqu'à ~5 millions de positions par test.
- Logique du coach : chances de gain, classement des coups (meilleur,
  excellent, bon, imprécision, erreur, gaffe), précision, Elo, réglages de
  Stockfish selon le niveau, lecture du protocole UCI.
- L'app : design « Arcade nocturne », parcours de 10 mondes (108 étapes), échiquier
  jouable au toucher ou en glissant (animations, promotion, flèches, pastilles),
  échiquier libre, écrans Jouer, Révisions et Coach.
- **Parties contre Stockfish 19**, embarqué dans l'app (hors ligne). L'adversaire
  joue un peu au-dessus de ton Elo (+60), de ~200 jusqu'à 3190, puis à pleine
  puissance, sans limite. Après chaque coup, le coach montre sur l'échiquier la
  qualité du coup (du coup brillant !!, un sacrifice que Stockfish approuve, à la
  gaffe ??), le meilleur coup (flèche verte) et la menace adverse (flèche orange). Sur une imprécision, une erreur ou une gaffe,
  il s'arrête : « Rejouer le coup » ou « Continuer ». Indice en deux temps (la
  pièce, puis le coup), annuler, tourner l'échiquier, abandonner.
- **Précision du coach** : Stockfish à pleine force analyse la position pendant
  que tu réfléchis (jusqu'à 30 s, aussi profond que possible). Avant d'annoncer
  une erreur ou un coup brillant, il recompte plus profond (profondeur 22) :
  pas de fausse alerte sur une analyse trop rapide.
- **Stratégie invisible du coach** : rien ne s'affiche, mais le rythme suit le
  tien. Tu progresses vite : dès la 2e victoire classée d'affilée, chaque victoire
  relève l'adversaire de +100, sans plafond, et l'Elo monte plus vite ; tu
  rattrapes ton vrai niveau en quelques dizaines de parties au lieu de centaines.
  Tu progresses lentement ou tu bloques : l'adversaire reste au-dessus de toi
  (jamais moins de +30), pour te tirer vers le haut, mais sans mur : les parties
  restent gagnables.
- **Tactiques** : des puzzles Lichess (licence CC0) choisis un cran au-dessus de
  ton classement de puzzles, par thème (fourchette, clouage, enfilade, mat du
  couloir…). Un coup faux : réessayer ou voir la solution, et la position part
  en révision.
- Une partie est **classée** seulement si tu n'as pris aucune aide : elle seule
  fait bouger ton Elo. Tes erreurs vont dans **Révisions**. La partie en cours
  est sauvegardée et se reprend après fermeture de l'app.

## Installer l'app

Chaque push sur `main` construit l'APK et le publie dans la release
[**latest**](../../releases/tag/latest). Sur le téléphone : télécharger
`chess-coach.apk`, l'ouvrir, autoriser l'installation. Les versions suivantes
s'installent par-dessus (même clé de signature).

Chaque branche a aussi son APK dans l'onglet **Actions** (artefact
`chess-coach-apk`).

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

Pour régénérer les pièces : `python3 tools/pieces2kt.py tools/pieces app/src/main/java/app/chesscoach/ui/board/PieceVectors.kt`.

## Feuille de route

1. **Base** : règles, échiquier, design, CI. ✅
2. **Parties contre Stockfish** : moteur embarqué, adversaire adaptatif, le
   coach commente chaque coup sur l'échiquier (flèches, meilleur coup, menace). ✅
3. **Revue de partie** et **révisions** : chaque erreur devient une carte à
   rejouer (répétition espacée), sauvegarde sur le téléphone.
4. **Leçons interactives** : le moteur de leçons et le contenu des mondes 1 à 3.
5. **Tactiques** (base de problèmes Lichess), **finales**, **ouvertures**
   (répertoire personnel).
6. Import de tes parties chess.com / Lichess, plan du jour, jeu en ligne via
   Lichess (coach désactivé pendant les parties contre des humains).

## Licence

Chess Coach est un logiciel libre sous **GNU GPL v3** (voir [LICENSE](LICENSE)) :
tu peux l'utiliser, l'étudier, le modifier et le redistribuer, à condition de
garder la même licence et de fournir le code source. C'est aussi la licence de
Stockfish, embarqué dans l'app.

## Crédits

Voir [CREDITS.md](CREDITS.md).
