package app.notchess.data

import app.notchess.core.engine.EngineFactory
import kotlinx.coroutines.MainScope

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
    /** The network (chess.com, Lichess); offline by default. */
    val http: HttpClient = HttpClient.OFFLINE,
    /** Online accounts and games already imported. */
    val accounts: AccountsRepository = AccountsRepository(InMemoryStore()),
    /** Opens the Lichess login page in the browser. */
    val browser: UrlOpener = UrlOpener.NONE,
    val lichess: LichessClient = LichessClient(http, accounts),
    val lichessLogin: LichessLogin = LichessLogin(lichess, accounts, browser, MainScope()),
    val imports: ImportService = ImportService(http, accounts, profiles, engines, userAgent = "Notchess/$version (Android chess coach)"),
)
