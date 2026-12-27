package app.notchess.data

import app.notchess.core.course.Lesson
import app.notchess.core.course.Lessons
import app.notchess.core.engine.EngineFactory
import kotlinx.coroutines.MainScope

/** What the UI needs from the phone: Stockfish, the puzzles and the player's saved data. */
class AppServices(
    val engines: EngineFactory,
    val profiles: ProfileRepository,
    val puzzles: PuzzleRepository,
    val settings: SettingsRepository,
    val sounds: SoundPlayer = SoundPlayer.SILENT,
    /** Whether the player wants notifications at all. */
    val notifications: NotificationAccess = NotificationAccess.NONE,
    /** Version shown in "About". */
    val version: String = "dev",
    /** The last finished games, for their reports. */
    val history: GameHistoryRepository = GameHistoryRepository(InMemoryStore()),
    /** What the player did today and on the last days, for the daily plan (persist it with the app's store). */
    val activity: ActivityRepository = ActivityRepository(InMemoryStore()),
    /** The reminders, goals and encouragements shown while the app is closed. */
    val notices: NoticeRepository = NoticeRepository(InMemoryStore(), profiles, activity, history),
    /** The content of lesson stages, by stage id. */
    val lessons: (String) -> Lesson? = Lessons::forStage,
    /** The network (chess.com, Lichess); offline by default. */
    val http: HttpClient = HttpClient.OFFLINE,
    /** Online accounts and games already imported. */
    val accounts: AccountsRepository = AccountsRepository(InMemoryStore()),
    /** Opens the Lichess login page in the browser. */
    val browser: UrlOpener = UrlOpener.NONE,
    val lichess: LichessClient = LichessClient(http, accounts),
    val lichessLogin: LichessLogin = LichessLogin(lichess, accounts, browser, MainScope()),
    val imports: ImportService = ImportService(http, accounts, profiles, engines, userAgent = "Notchess/$version (Android chess coach)", history = history),
    /** The analysis of each finished game, for its report. */
    val reports: ReportAnalysis = ReportAnalysis(engines, history, profiles),
    /** The player's opening repertoire and its training (persist it with the app's store). */
    val repertoire: RepertoireRepository = RepertoireRepository(InMemoryStore()),
    /** The masters database of the opening explorer, through the linked Lichess account. */
    val masters: MastersDatabase = MastersDatabase(http, accounts),
    /** New versions of the app; none are looked for by default. */
    val updates: UpdateRepository = UpdateRepository(InMemoryStore(), HttpClient.OFFLINE, UpdateInstaller.NONE, version, MainScope()),
) {
    init {
        profiles.countPastBossGames(history.games)
    }
}
