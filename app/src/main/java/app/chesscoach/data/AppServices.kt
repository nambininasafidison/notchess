package app.chesscoach.data

import app.chesscoach.core.engine.EngineFactory

/** What the UI needs from the phone: Stockfish and the player's saved data. */
class AppServices(
    val engines: EngineFactory,
    val profiles: ProfileRepository,
)
