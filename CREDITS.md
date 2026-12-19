# Crédits

| Élément | Auteur | Licence |
| --- | --- | --- |
| Pièces « cburnett » (`tools/pieces/*.svg`, `PieceVectors.kt`) | Colin M.L. Burnett | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) |
| Police Inter (`app/src/main/res/font/inter_variable.ttf`) | The Inter Project Authors | SIL Open Font License 1.1 (`licenses/OFL-Inter.txt`) |
| Police Unbounded (`app/src/main/res/font/unbounded_variable.ttf`) | The Unbounded Project Authors | SIL Open Font License 1.1 (`licenses/OFL-Unbounded.txt`) |
| Stockfish 19 (`libstockfish.so`, compilé par `tools/build-stockfish.sh`) | The Stockfish developers | [GPL v3](https://github.com/official-stockfish/Stockfish/blob/sf_19/Copying.txt) (copie dans l'APK : `assets/licenses/stockfish-COPYING.txt`) |
| Réseau NNUE `nn-1a298aa575a0.nnue` | The Stockfish developers | GPL v3, comme Stockfish |
| Parties de maîtres de l'explorateur (page Maîtres, demandées à la volée, rien n'est embarqué) | Lichess.org, [explorateur d'ouvertures](https://github.com/lichess-org/lila-openingexplorer) | Lu avec le compte Lichess du joueur, selon les règles de l'API Lichess |
| Puzzles tactiques (`assets/puzzles/puzzles.csv`, sélectionnés par `tools/build-puzzles.sh`) | Lichess.org et ses joueurs | Domaine public, [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) — base <https://database.lichess.org/#puzzles> |

Sources de Stockfish utilisées : <https://github.com/official-stockfish/Stockfish>,
tag `sf_19`, commit `edb0d9db6731067ec50ce619ff372b463bc4dd5d`, compilées sans
modification. Le réseau vient de <https://tests.stockfishchess.org/api/nn/nn-1a298aa575a0.nnue>.

Stockfish est sous GPL v3 : l'app qui l'embarque l'est aussi (voir [LICENSE](LICENSE)),
et son code source complet est dans ce dépôt.
