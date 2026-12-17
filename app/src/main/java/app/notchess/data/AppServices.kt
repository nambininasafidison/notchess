package app.notchess.data

import app.notchess.core.course.Lesson
import app.notchess.core.course.Lessons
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
    /** What the player did today and on the last days, for the daily plan (persist it with the app's store). */
    val activity: ActivityRepository = ActivityRepository(InMemoryStore()),
    /** The content of lesson stages, by stage id. */
    val lessons: (String) -> Lesson? = Lessons::forStage,
)
