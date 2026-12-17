package app.notchess.data

import app.notchess.core.engine.EngineFactory

/** What the UI needs from the phone: Stockfish, the puzzles and the player's saved data. */
class AppServices(
    val engines: EngineFactory,
    val profiles: ProfileRepository,
    val puzzles: PuzzleRepository,
    val settings: SettingsRepository,
    val sounds: SoundPlayer = SoundPlayer.SILENT,
    val reminders: Reminders = Reminders.NONE,
    /** Version shown in "About". */
    val version: String = "dev",
    /** The last finished games, for their reports. */
    val history: GameHistoryRepository = GameHistoryRepository(InMemoryStore()),
)
