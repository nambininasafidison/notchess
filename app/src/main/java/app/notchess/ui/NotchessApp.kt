package app.notchess.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.LocalizedText
import app.notchess.core.Side
import app.notchess.core.coach.TaskKind
import app.notchess.core.course.Curriculum
import app.notchess.core.course.History
import app.notchess.core.course.Stage
import app.notchess.core.course.StageKind
import app.notchess.core.notice.NoticeTarget
import app.notchess.data.AppServices
import app.notchess.ui.analysis.AnalysisRequest
import app.notchess.ui.analysis.AnalysisScreen
import app.notchess.ui.art.Backdrop
import app.notchess.ui.art.Scene
import app.notchess.ui.art.TabIcon
import app.notchess.ui.art.TabPicture
import app.notchess.ui.board.LocalBoardCoordinates
import app.notchess.ui.coach.CoachScreen
import app.notchess.ui.game.GameScreen
import app.notchess.ui.game.StageGame
import app.notchess.ui.history.HistoryScreen
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.localized
import app.notchess.ui.importing.ImportScreen
import app.notchess.ui.journey.JourneyScreen
import app.notchess.ui.journey.JourneyWalk
import app.notchess.ui.lesson.DrillScreen
import app.notchess.ui.lesson.LessonScreen
import app.notchess.ui.onboarding.OnboardingScreen
import app.notchess.ui.online.AccountsSection
import app.notchess.ui.online.OnlineScreen
import app.notchess.ui.play.FreeBoardScreen
import app.notchess.ui.play.PlayScreen
import app.notchess.ui.puzzles.PuzzleScreen
import app.notchess.ui.puzzles.TacticsHome
import app.notchess.ui.repertoire.OpeningsPage
import app.notchess.ui.repertoire.RepertoireTrainingScreen
import app.notchess.ui.report.GameReportScreen
import app.notchess.ui.report.GamesScreen
import app.notchess.ui.reviews.DrillStage
import app.notchess.ui.reviews.ReviewDrillScreen
import app.notchess.ui.reviews.ReviewDrillViewModel
import app.notchess.ui.reviews.ReviewsScreen
import app.notchess.ui.settings.AboutScreen
import app.notchess.ui.settings.NotificationsSection
import app.notchess.ui.settings.NotificationsSheet
import app.notchess.ui.settings.SettingsScreen
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.WorldColors
import app.notchess.ui.update.UpdateBanner
import app.notchess.ui.update.UpdateSheet
import app.notchess.ui.update.UpdatesSection
import kotlinx.coroutines.delay

internal enum class Tab(val label: LocalizedText, val icon: TabIcon) {
    JOURNEY(LocalizedText("Journey", "Parcours"), TabIcon.JOURNEY),
    PLAY(LocalizedText("Play", "Jouer"), TabIcon.PLAY),
    TACTICS(LocalizedText("Tactics", "Tactiques"), TabIcon.TACTICS),
    REVIEWS(LocalizedText("Reviews", "Révisions"), TabIcon.REVIEWS),
    COACH(LocalizedText("Coach", "Coach"), TabIcon.COACH),
}

/** The key of the report's saved state ([Overlay.REPORT]). */
private const val REPORT_STATE = "report"

/** The key of the tabs' saved state: a tab is found as it was left, after a full-screen view. */
private const val TABS_STATE = "tabs"

/** Lets the player see the tabs again before the notifications are proposed. */
private const val PROPOSAL_DELAY_MS = 1_500L

/** Full-screen view shown on top of the tabs. */
enum class Overlay {
    NONE, FREE_BOARD, GAME, SETTINGS, ABOUT,

    /** The report of a finished game. */
    REPORT,

    /** Every game kept, from all the places they were played. */
    GAMES,

    /** A journey stage: a lesson, a practice set or a review. */
    STAGE,

    /** A journey game: a world's game stage or its boss. */
    STAGE_GAME,

    /** Importing games from chess.com or Lichess. */
    IMPORT,

    /** A game against a human on Lichess. */
    ONLINE,

    /** Puzzles one after the other, from the Tactics tab. */
    PUZZLES,

    /** The due reviews, from the Reviews tab; a game's mistakes, from its report. */
    REVIEW_DRILL,

    /** The analysis board with the opening explorer; also builds the repertoire. */
    ANALYSIS,

    /** The training of the opening repertoire. */
    REPERTOIRE_TRAINING,

    /** The world champions, from the journey. */
    HISTORY,

    /** A History chapter, on the board. */
    CHAPTER,
}

/** The screens a notification does not take the player out of. */
private val InProgress = setOf(
    Overlay.FREE_BOARD, Overlay.GAME, Overlay.STAGE, Overlay.STAGE_GAME, Overlay.IMPORT, Overlay.ONLINE,
    Overlay.PUZZLES, Overlay.REVIEW_DRILL, Overlay.REPERTOIRE_TRAINING, Overlay.CHAPTER,
)

/** The world whose colours the page behind a screen takes: its scene's, or its stage's. */
private fun backdropOf(overlay: Overlay, tab: Tab, stageId: String?): Int = when (overlay) {
    Overlay.NONE -> when (tab) {
        Tab.JOURNEY, Tab.PLAY -> Scene.PLAY
        Tab.TACTICS -> Scene.TACTICS
        Tab.REVIEWS -> Scene.REVIEWS
        Tab.COACH -> Scene.COACH
    }.world
    Overlay.STAGE, Overlay.STAGE_GAME -> stageId?.let(Curriculum::stage)?.let { Curriculum.worldOf(it).number } ?: Scene.PLAY.world
    Overlay.FREE_BOARD, Overlay.GAME, Overlay.ABOUT -> Scene.PLAY.world
    Overlay.SETTINGS -> Scene.SETTINGS.world
    Overlay.REPORT, Overlay.GAMES -> Scene.GAMES.world
    Overlay.IMPORT -> Scene.IMPORT.world
    Overlay.ONLINE -> Scene.ONLINE.world
    Overlay.PUZZLES -> Scene.TACTICS.world
    Overlay.REVIEW_DRILL -> Scene.REVIEWS.world
    Overlay.ANALYSIS, Overlay.REPERTOIRE_TRAINING -> Scene.OPENINGS.world
    Overlay.HISTORY, Overlay.CHAPTER -> Scene.HISTORY.world
}

/** App root: four tabs, with the free board or the game full screen on top. */
@Composable
fun NotchessApp(services: AppServices) {
    val settings = services.settings
    val profile = services.profiles.profile
    // Players from before the welcome screen existed go straight to their journey.
    val firstLaunch = !settings.onboarded && profile.gamesPlayed == 0 && profile.progress.completed.isEmpty()
    CompositionLocalProvider(
        LocalLanguage provides settings.language,
        LocalBoardCoordinates provides settings.showCoordinates,
    ) {
        PlatformSystemBars(light = Arcade.isLight)
        if (firstLaunch) {
            Backdrop(world = 1)
            OnboardingScreen(settings, services.puzzles, services.sounds) { placement ->
                services.profiles.applyPlacement(placement.gameElo)
                services.puzzles.applyPlacement(placement.puzzleRating)
                settings.completeOnboarding()
            }
        } else {
            AppContent(services)
        }
    }
}

@Composable
private fun AppContent(services: AppServices) {
    var tab by rememberSaveable { mutableStateOf(Tab.JOURNEY) }
    var overlay by rememberSaveable { mutableStateOf(Overlay.NONE) }
    // The finished game whose report is open (its id in the history).
    var reportId by rememberSaveable { mutableStateOf<Long?>(null) }
    // The report opened from the list of games goes back to it.
    var reportFromGames by rememberSaveable { mutableStateOf(false) }
    val openReport = { id: Long -> reportId = id; reportFromGames = false; overlay = Overlay.REPORT }
    // The stage being played, and whether its boss was challenged before its world opened
    // (fixed at launch: winning changes the progress, not the challenge).
    var stageId by rememberSaveable { mutableStateOf<String?>(null) }
    var bossEarly by rememberSaveable { mutableStateOf(false) }
    // The opponent of a journey game, fixed at launch (the rating moves after each game).
    var stageGameElo by rememberSaveable { mutableStateOf(0) }
    // The History chapter being read.
    var chapterId by rememberSaveable { mutableStateOf<String?>(null) }
    // The import opened from the settings goes back to them.
    var importFromSettings by rememberSaveable { mutableStateOf(false) }
    // The analysis board's line (see [AnalysisRequest.encode]) and the screen it goes back to.
    var analysisRequest by rememberSaveable { mutableStateOf<String?>(null) }
    var analysisFrom by rememberSaveable { mutableStateOf(Overlay.NONE) }
    // The screen the mistakes' drill goes back to (a report, or the Reviews tab).
    var drillFrom by rememberSaveable { mutableStateOf(Overlay.NONE) }
    // The repertoire's training: one side or both (null), every line or the due ones.
    var trainingSide by rememberSaveable { mutableStateOf<Side?>(null) }
    var trainingAll by rememberSaveable { mutableStateOf(false) }
    val settings = services.settings
    val profiles = services.profiles
    val profile = profiles.profile
    // One drill for the Reviews tab and the reports, with Stockfish to judge other moves and show lines.
    val drill: ReviewDrillViewModel = viewModel { ReviewDrillViewModel(profiles, services.sounds, services.engines) }
    // The tabs are found as they were left; the report keeps where its review was while an
    // analysis or a drill opened from it is shown.
    val savedScreens = rememberSaveableStateHolder()
    LaunchedEffect(overlay) {
        if (overlay != Overlay.REPORT && overlay != Overlay.ANALYSIS && overlay != Overlay.REVIEW_DRILL) savedScreens.removeState(REPORT_STATE)
    }
    val openAnalysis = { request: AnalysisRequest, from: Overlay ->
        analysisRequest = request.encode()
        analysisFrom = from
        overlay = Overlay.ANALYSIS
    }

    LaunchedEffect(profile, services.puzzles.solvedToday, services.puzzles.rating) {
        services.activity.sync(profile, services.puzzles.solvedToday, services.puzzles.rating)
    }

    fun startStage(stage: Stage) {
        stageId = stage.id
        if (stage.kind == StageKind.BOSS || stage.kind == StageKind.GAME) {
            bossEarly = stage.kind == StageKind.BOSS && !profile.progress.isOpen(Curriculum.worldOf(stage))
            stageGameElo = Curriculum.opponentFor(stage, profile.rating.nextOpponent)
            overlay = Overlay.STAGE_GAME
        } else {
            overlay = Overlay.STAGE
        }
    }

    val journeyWalk = remember { JourneyWalk() }

    // New versions are looked for and brought up from the tabs and the settings; a file that
    // finishes downloading during a game waits for the player to come back.
    val updates = services.updates
    LaunchedEffect(overlay == Overlay.NONE) { if (overlay == Overlay.NONE) updates.refresh() }
    PlatformResumeEffect { if (overlay == Overlay.NONE) updates.refresh() }
    LaunchedEffect(updates.stage) { updates.settle(here = overlay == Overlay.NONE || overlay == Overlay.SETTINGS) }

    PlatformBackHandler(enabled = overlay != Overlay.NONE) {
        overlay = when {
            overlay == Overlay.ABOUT || (overlay == Overlay.IMPORT && importFromSettings) -> Overlay.SETTINGS
            overlay == Overlay.CHAPTER -> Overlay.HISTORY
            overlay == Overlay.REPORT && reportFromGames -> Overlay.GAMES
            overlay == Overlay.ANALYSIS -> analysisFrom
            else -> Overlay.NONE
        }
    }
    PlatformBackHandler(enabled = overlay == Overlay.NONE && tab != Tab.JOURNEY) { tab = Tab.JOURNEY }
    PlatformBackHandler(enabled = overlay == Overlay.NONE && updates.prompt) { updates.later() }

    // Notifications are proposed once, to a player who has started, back on the tabs.
    var proposingNotifications by remember { mutableStateOf(false) }
    val hasStarted = profile.gamesPlayed > 0 || profile.progress.completed.isNotEmpty()
    val canPropose = overlay == Overlay.NONE && !updates.prompt && hasStarted &&
        !settings.notificationsProposed && services.notifications.isAvailable
    LaunchedEffect(canPropose) {
        proposingNotifications = false
        if (!canPropose || services.notifications.isAllowed) return@LaunchedEffect
        delay(PROPOSAL_DELAY_MS)
        proposingNotifications = true
    }
    // A tapped notification opens its screen, but never takes the player out of what they are doing.
    val notices = services.notices
    LaunchedEffect(notices.request) {
        val target = notices.request ?: return@LaunchedEffect
        if (overlay !in InProgress) {
            overlay = if (target == NoticeTarget.HISTORY) Overlay.HISTORY else Overlay.NONE
            tab = when (target) {
                NoticeTarget.JOURNEY, NoticeTarget.HISTORY -> Tab.JOURNEY
                NoticeTarget.PLAY -> Tab.PLAY
                NoticeTarget.TACTICS -> Tab.TACTICS
                NoticeTarget.REVIEWS -> Tab.REVIEWS
                NoticeTarget.COACH -> Tab.COACH
            }
        }
        notices.opened()
    }
    PlatformBackHandler(enabled = proposingNotifications) { settings.markNotificationsProposed() }

    Box(Modifier.fillMaxSize()) {
        // The journey draws its own page, over this one.
        Backdrop(world = backdropOf(overlay, tab, stageId))
        AnimatedContent(
            targetState = overlay,
            transitionSpec = {
                // The screens let the page show through: one leaves before the next comes in.
                val enter = fadeIn(tween(220, delayMillis = 70))
                val exit = fadeOut(tween(90))
                if (targetState != Overlay.NONE) {
                    (slideInHorizontally(tween(320)) { it / 6 } + enter) togetherWith exit
                } else {
                    enter togetherWith (slideOutHorizontally(tween(160)) { it / 6 } + exit)
                }
            },
            label = "screen",
        ) { shown ->
            when (shown) {
                Overlay.FREE_BOARD -> FreeBoardScreen(services, onBack = { overlay = Overlay.NONE }, onOpenReport = openReport)
                Overlay.GAME -> GameScreen(services, onBack = { overlay = Overlay.NONE }, onOpenReport = openReport)
                Overlay.REPORT -> savedScreens.SaveableStateProvider(REPORT_STATE) {
                    val id = reportId
                    GameReportScreen(
                        id?.let(services.history::get),
                        onBack = { overlay = if (reportFromGames) Overlay.GAMES else Overlay.NONE },
                        analysisProgress = id?.let { services.reports.progress[it] },
                        analysisFailed = id != null && id in services.reports.failed,
                        onAnalyse = { id?.let(services.reports::analyse) },
                        engines = services.engines,
                        onRetryMistakes = { record ->
                            drill.replayGame(record)
                            if (drill.stage != DrillStage.IDLE) {
                                drillFrom = Overlay.REPORT
                                overlay = Overlay.REVIEW_DRILL
                            }
                        },
                        onOpenAnalysis = { request -> openAnalysis(request, Overlay.REPORT) },
                        repertoire = services.repertoire.repertoire,
                    )
                }
                Overlay.ANALYSIS -> {
                    val request = AnalysisRequest.decode(analysisRequest)
                    if (request == null) {
                        LaunchedEffect(Unit) { overlay = analysisFrom }
                    } else {
                        AnalysisScreen(services, request, onBack = { overlay = analysisFrom })
                    }
                }
                Overlay.REPERTOIRE_TRAINING -> RepertoireTrainingScreen(
                    services.repertoire,
                    side = trainingSide,
                    all = trainingAll,
                    sounds = services.sounds,
                    onClose = { overlay = Overlay.NONE },
                )
                Overlay.GAMES -> GamesScreen(
                    services.history.games,
                    onBack = { overlay = Overlay.NONE },
                    onOpen = { id ->
                        reportId = id
                        reportFromGames = true
                        overlay = Overlay.REPORT
                    },
                )
                Overlay.SETTINGS -> SettingsScreen(
                    settings,
                    onBack = { overlay = Overlay.NONE },
                    onOpenAbout = { overlay = Overlay.ABOUT },
                    notifications = { NotificationsSection(services.notices, services.notifications, updates) },
                    accounts = {
                        AccountsSection(services.accounts, services.lichessLogin) {
                            importFromSettings = true
                            overlay = Overlay.IMPORT
                        }
                    },
                    updates = { if (updates.isEnabled) UpdatesSection(updates, services.version) },
                )
                Overlay.ABOUT -> AboutScreen(services.version, onBack = { overlay = Overlay.SETTINGS }, updates = updates.isEnabled)
                Overlay.STAGE -> {
                    val stage = stageId?.let(Curriculum::stage)
                    when {
                        stage == null -> LaunchedEffect(Unit) { overlay = Overlay.NONE }
                        stage.kind == StageKind.LESSON || services.lessons(stage.id) != null ->
                            LessonScreen(services, stage, onClose = { overlay = Overlay.NONE })
                        else -> DrillScreen(services, stage, onClose = { overlay = Overlay.NONE })
                    }
                }
                Overlay.STAGE_GAME -> {
                    val stage = stageId?.let(Curriculum::stage)
                    if (stage == null || stageGameElo == 0) {
                        LaunchedEffect(Unit) { overlay = Overlay.NONE }
                    } else {
                        val world = Curriculum.worldOf(stage)
                        GameScreen(
                            services,
                            onBack = { overlay = Overlay.NONE },
                            onOpenReport = openReport,
                            stageGame = StageGame(stage.id, world.number, stageGameElo, stage.kind, early = bossEarly),
                        )
                    }
                }
                Overlay.IMPORT -> ImportScreen(
                    services,
                    onBack = { overlay = if (importFromSettings) Overlay.SETTINGS else Overlay.NONE },
                    onOpenReviews = {
                        tab = Tab.REVIEWS
                        overlay = Overlay.NONE
                    },
                )
                Overlay.ONLINE -> OnlineScreen(
                    services,
                    onBack = { overlay = Overlay.NONE },
                    onOpenReport = openReport,
                )
                Overlay.PUZZLES -> PuzzleScreen(services.puzzles, profiles, services.sounds, onBack = { overlay = Overlay.NONE })
                Overlay.REVIEW_DRILL -> ReviewDrillScreen(profiles, services.sounds, onClose = { overlay = drillFrom }, viewModel = drill)
                Overlay.HISTORY -> HistoryScreen(
                    profile,
                    onBack = { overlay = Overlay.NONE },
                    onOpen = { champion ->
                        chapterId = champion.id
                        overlay = Overlay.CHAPTER
                    },
                )
                Overlay.CHAPTER -> {
                    val champion = chapterId?.let(History::champion)
                    if (champion == null) {
                        LaunchedEffect(Unit) { overlay = Overlay.HISTORY }
                    } else {
                        LessonScreen(services, champion.stage, onClose = { overlay = Overlay.HISTORY })
                    }
                }
                Overlay.NONE -> savedScreens.SaveableStateProvider(TABS_STATE) { Column(Modifier.fillMaxSize()) {
                    // A tab comes in softly, rising a touch.
                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            (fadeIn(tween(240, delayMillis = 60)) + slideInVertically(tween(320)) { it / 28 }) togetherWith
                                fadeOut(tween(90))
                        },
                        label = "tab",
                    ) { shown ->
                        when (shown) {
                            Tab.JOURNEY -> JourneyScreen(
                                profile = profile,
                                plan = services.activity.plan(),
                                onStartStage = ::startStage,
                                onTask = { kind ->
                                    when (kind) {
                                        TaskKind.STAGE -> profile.progress.currentStage?.let(::startStage)
                                        TaskKind.REVIEWS -> tab = Tab.REVIEWS
                                        TaskKind.PUZZLES -> overlay = Overlay.PUZZLES
                                        TaskKind.GAME -> tab = Tab.PLAY
                                    }
                                },
                                onOpenHistory = { overlay = Overlay.HISTORY },
                                canResume = { profiles.savedStageGame(it.id) != null },
                                walk = journeyWalk,
                            )
                            Tab.PLAY -> PlayScreen(
                                profile = profile,
                                savedGame = profiles.savedGame,
                                nextSide = profiles.nextSide(),
                                setup = services.settings.gameSetup,
                                onSetup = services.settings::updateGameSetup,
                                onPlay = { overlay = Overlay.GAME },
                                freeBoardClock = services.settings.freeBoardClock,
                                onFreeBoardClock = services.settings::selectFreeBoardClock,
                                onOpenFreeBoard = { overlay = Overlay.FREE_BOARD },
                                onPlayOnline = { overlay = Overlay.ONLINE },
                            )
                            Tab.TACTICS -> TacticsHome(services.puzzles, profiles, services.sounds, onStart = { overlay = Overlay.PUZZLES })
                            Tab.REVIEWS -> ReviewsScreen(
                                profiles,
                                services.sounds,
                                onPlay = { tab = Tab.PLAY },
                                onOpenDrill = {
                                    drillFrom = Overlay.NONE
                                    overlay = Overlay.REVIEW_DRILL
                                },
                                viewModel = drill,
                                openings = {
                                    OpeningsPage(
                                        services.repertoire,
                                        services.history.games,
                                        onEdit = { side, moves ->
                                            openAnalysis(AnalysisRequest(null, moves.map { it.uci }, orientation = side, repertoireSide = side), Overlay.NONE)
                                        },
                                        onTrain = { side, all ->
                                            trainingSide = side
                                            trainingAll = all
                                            overlay = Overlay.REPERTOIRE_TRAINING
                                        },
                                    )
                                },
                            )
                            Tab.COACH -> CoachScreen(
                                profile,
                                onOpenJourney = { tab = Tab.JOURNEY },
                                onOpenSettings = { overlay = Overlay.SETTINGS },
                                days = remember(services.history.games, services.activity.day) { services.notices.days() },
                                recentGames = services.history.games,
                                onOpenGame = openReport,
                                onShowAllGames = { overlay = Overlay.GAMES },
                                onImportGames = {
                                    importFromSettings = false
                                    overlay = Overlay.IMPORT
                                },
                            )
                        }
                    }
                    UpdateBanner(updates)
                    BottomNav(selected = tab, onSelect = { tab = it })
                } }
            }
        }
        // Over the tabs only: a game or a lesson is never interrupted.
        UpdateSheet(updates, shown = overlay == Overlay.NONE && updates.prompt)
        NotificationsSheet(proposingNotifications && canPropose, settings, services.notices, services.notifications, updates)
    }
}

/**
 * The tabs along the bottom: a small picture each, grouped in the middle, right on the
 * screen; the current one larger, on a soft pill of its colour, and it moves when chosen.
 * Each tab still says its name to screen readers.
 */
@Composable
private fun BottomNav(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (tab in Tab.entries) {
            val active = tab == selected
            val label = tab.label.localized()
            val tint = Arcade.palette.tint(WorldColors.of(tab.icon.world))
            val pill by animateColorAsState(if (active) tint else tint.copy(alpha = 0f), label = "tab")
            val scale by animateFloatAsState(if (active) 1f else 0.84f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "size")
            val touches = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(width = 62.dp, height = 48.dp)
                    .selectable(selected = active, interactionSource = touches, indication = null, role = Role.Tab) { onSelect(tab) }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                // The touch shows on the pill, behind the picture, whose colours stay clean.
                Box(Modifier.matchParentSize().clip(CircleShape).background(pill).indication(touches, LocalIndication.current))
                TabPicture(
                    tab.icon,
                    Modifier.size(36.dp).graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                    active = active,
                )
            }
        }
    }
}
