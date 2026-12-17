package app.chesscoach.data

import app.chesscoach.core.engine.EngineFactory

/** Ce dont l'interface a besoin du téléphone : Stockfish et la sauvegarde du joueur. */
class AppServices(
    val engines: EngineFactory,
    val profiles: ProfileRepository,
)
