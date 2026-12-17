package app.chesscoach.data

import app.chesscoach.core.engine.EngineFactory

/** What the UI needs from the phone: Stockfish, the puzzles and the player's saved data. */
class AppServices(
    val engines: EngineFactory,
    val profiles: ProfileRepository,
    val puzzles: PuzzleRepository,
)
