package app.notchess.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Material
import app.notchess.core.coach.EngineSettings
import app.notchess.core.course.BossMatch
import app.notchess.core.course.Curriculum
import app.notchess.core.play.Phase
import app.notchess.core.play.PremoveMode
import app.notchess.core.play.Premoves
import app.notchess.core.play.SessionState
import app.notchess.data.AppServices
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.interlude
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardOption
import app.notchess.ui.components.BoardOverlay
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.BrowseActions
import app.notchess.ui.components.OptionsAction
import app.notchess.ui.components.OptionsSheet
import app.notchess.ui.components.PLAYER_STRIP_HEIGHT
import app.notchess.ui.components.Panel
import app.notchess.ui.components.PanelPicture
import app.notchess.ui.components.PlayerStrip
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.tr
import app.notchess.ui.online.speedLabel
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * Game against Stockfish; the coach analyses the whole game once it is over. Stockfish's
 * strip is above the board and the player's below, each with its clock when the game has
 * one, as on the chess sites. The board never moves: the end of the game, the resign
 * confirmation and an engine failure come as a card over the screen.
 */
@Composable
fun GameScreen(
    services: AppServices,
    onBack: () -> Unit,
    /** Opens the report of the finished game (its id in the history). */
    onOpenReport: ((Long) -> Unit)? = null,
    /** A journey stage's game (a world's game or boss) instead of the adaptive opponent. */
    stageGame: StageGame? = null,
    viewModel: GameViewModel = viewModel {
        GameViewModel(
            services.engines,
            services.profiles,
            services.sounds,
            history = services.history,
            reports = services.reports,
            stageGame = stageGame,
            settings = services.settings,
        )
    },
) {
    LaunchedEffect(stageGame) { viewModel.ensureGame(stageGame) }
    val state = viewModel.state ?: return
    val browsing = rememberMoveBrowsing(state.moves.size)

    val over = state.phase == Phase.OVER
    val resigning = viewModel.confirmingResign && !over
    val playing = !over && state.phase != Phase.STARTING && state.phase != Phase.ENGINE_ERROR
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    // The end card shows once per game; closed, the board stays with the report at hand.
    var endClosed by rememberSaveable(state.config, over) { mutableStateOf(false) }
    // No way back out of a game being played, as on chess sites: Back offers the options
    // (resign…) instead, and the back button shows once the game is over.
    PlatformBackHandler(enabled = playing) { optionsOpen = true }
    val playerSide = state.config.playerSide
    val premoving = viewModel.premoveMode != PremoveMode.OFF && state.phase == Phase.OPPONENT_TURN
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("game")
                .semantics { stateDescription = "${state.phase.name}:${state.moves.size}" + hintState(state) + premoveState(viewModel.premoves) },
        ) {
            TopBar(state, viewModel.stageGame, viewModel.match, viewModel.outcome?.match, onBack.takeIf { !playing })
            BoardArea(reserve = PLAYER_STRIP_HEIGHT * 2 + 44.dp) { slot ->
                val opponent = state.config.opponentElo
                // Looking back at an earlier position: nothing to play there, no hint drawn.
                val shown = browsing.shown
                val live = shown == null
                val shownPosition = if (live) state.position else state.moves.positionAfter(shown) ?: state.position
                val material = remember(shownPosition) { Material.of(shownPosition) }
                PlayerStrip(
                    name = "Stockfish",
                    side = playerSide.opposite,
                    rating = if (EngineSettings.isFullStrength(opponent)) tr("full strength", "pleine puissance") else formatNumber(opponent),
                    status = tr("Thinking…", "Réfléchit…"),
                    clock = state.clock,
                    active = state.phase == Phase.OPPONENT_TURN,
                    material = material,
                )
                ChessBoard(
                    position = if (live) Premoves.virtual(state.position, playerSide, viewModel.premoves) else state.moves.positionAfter(shown) ?: state.position,
                    orientation = viewModel.orientation,
                    lastMove = if (live) state.lastMove else state.moves.moveAt(shown),
                    arrows = if (live) arrowsFor(state) else emptyList(),
                    tints = if (live) tintsFor(state) else emptyList(),
                    movableSide = if (live && (state.isPlayerTurn || premoving)) playerSide else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    premoves = if (live) viewModel.premoves else emptyList(),
                    onPremove = if (live && premoving) viewModel::premove else null,
                    onCancelPremoves = viewModel::cancelPremoves,
                    modifier = Modifier.size(slot.size),
                )
                PlayerStrip(
                    name = tr("You", "Toi"),
                    side = playerSide,
                    rating = formatNumber(viewModel.playerElo),
                    status = tr("Your move", "À toi de jouer"),
                    clock = state.clock,
                    active = state.isPlayerTurn,
                    material = material,
                )
                BrowsableMoveList(
                    moves = state.moves,
                    browsing = browsing,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            BoardActionBar {
                OptionsAction(onClick = { optionsOpen = true })
                val reportId = viewModel.reportId
                if (over && endClosed) {
                    if (onOpenReport != null && reportId != null) {
                        BoardAction(tr("Game report", "Bilan de la partie"), ActionIcon.REPORT, onClick = { onOpenReport(reportId) })
                    }
                    BoardAction(tr("New game", "Nouvelle partie"), ActionIcon.RESTART, onClick = viewModel::newGame)
                } else {
                    BoardAction(
                        tr("Hint", "Indice"),
                        ActionIcon.HINT,
                        onClick = {
                            browsing.live()
                            viewModel.hint()
                        },
                        enabled = state.isPlayerTurn,
                        lit = state.hint != null || state.hintPending,
                    )
                }
                BrowseActions(browsing)
            }
        }
        when {
            // The engine is starting (the first time, its network is unpacked too).
            state.phase == Phase.STARTING -> BoardOverlay(onDismiss = null) {
                Panel {
                    PanelPicture(1, 128.dp, { interlude(cx) })
                    Text(
                        tr("Getting the game ready…", "Préparation de la partie…"),
                        style = ArcadeType.TitleSmall,
                        color = Arcade.Text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            resigning -> BoardOverlay(onDismiss = viewModel::cancelResign) {
                ResignPanel(onResign = viewModel::resign, onCancel = viewModel::cancelResign)
            }
            state.phase == Phase.ENGINE_ERROR -> BoardOverlay(onDismiss = null) {
                EngineErrorPanel(onRetry = viewModel::retryEngine)
            }
            over && !endClosed -> state.summary?.let { summary ->
                val reportId = viewModel.reportId
                val outcome = viewModel.outcome
                BoardOverlay(onDismiss = { endClosed = true }, modifier = Modifier.testTag("end"), closable = true) {
                    viewModel.stageGame?.let { game -> outcome?.let { StageGameResult(game, it) } }
                    EndPanel(
                        summary = summary,
                        eloChange = viewModel.eloChange,
                        report = viewModel.report,
                        analysisProgress = viewModel.analysisProgress,
                        analysisFailed = viewModel.analysisFailed,
                        onRetryAnalysis = viewModel::retryAnalysis,
                        onNewGame = viewModel::newGame,
                        newGameLabel = outcome?.match?.takeUnless { it.isWon }?.let { bossNext(it) },
                        onBack = onBack,
                        onReport = if (onOpenReport != null && reportId != null) ({ onOpenReport(reportId) }) else null,
                    )
                }
            }
        }
        if (optionsOpen) {
            OptionsSheet(
                listOf(
                    BoardOption(tr("Take back", "Reprendre le coup"), ActionIcon.UNDO, {
                        browsing.live()
                        viewModel.undo()
                    }, enabled = state.canUndo && !over && state.config.timeControl == null),
                    BoardOption(tr("Flip the board", "Tourner l'échiquier"), ActionIcon.FLIP, viewModel::flip),
                    if (state.canAbort) {
                        BoardOption(tr("Abort the game", "Annuler la partie"), ActionIcon.ABORT, { if (viewModel.abort()) onBack() })
                    } else {
                        BoardOption(tr("Resign", "Abandonner"), ActionIcon.RESIGN, viewModel::askResign, enabled = playing, danger = true)
                    },
                ),
                onDismiss = { optionsOpen = false },
            )
        }
    }
}

@Composable
private fun TopBar(state: SessionState, stageGame: StageGame?, match: BossMatch?, after: BossMatch?, onBack: (() -> Unit)?) {
    val title = when {
        stageGame?.isBoss == true -> tr("Boss of world ${stageGame.world}", "Boss du monde ${stageGame.world}")
        stageGame != null -> tr("World ${stageGame.world} game", "Partie du monde ${stageGame.world}")
        else -> tr("Against Stockfish", "Contre Stockfish")
    }
    val kind = when {
        match != null -> {
            val game = tr("Game ${match.nextGame} of ${Curriculum.BOSS_GAMES}", "Partie ${match.nextGame} sur ${Curriculum.BOSS_GAMES}")
            "$game · ${bossTally(after ?: match)}"
        }
        stageGame != null -> null
        state.aids > 0 -> tr("Unrated game", "Partie non classée")
        else -> tr("Rated game", "Partie classée")
    }
    val clock = state.config.timeControl?.let { "${speedLabel(it.speed)} ${it.label}" }
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) RoundIconButton(ActionIcon.PREVIOUS, tr("Back", "Retour"), onBack)
        Column(Modifier.weight(1f)) {
            Text(title, style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(kind, clock).joinToString(" · "),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The queued moves, for tests: ":premoves=e2e4,g1f3". */
private fun premoveState(premoves: List<app.notchess.core.Move>): String =
    if (premoves.isEmpty()) "" else ":premoves=" + premoves.joinToString(",") { it.uci }

/** The hint, for tests and accessibility services: it is only drawn on the board. */
private fun hintState(state: SessionState): String = when {
    state.hintPending -> ":hint=pending"
    state.hint?.move != null -> ":hint=move"
    state.hint != null -> ":hint=piece"
    else -> ""
}

// --- What the hint draws on the board ---

private fun arrowsFor(state: SessionState): List<BoardArrow> =
    listOfNotNull(state.hint?.move?.let { BoardArrow(it.from, it.to, Arcade.Blue) })

private fun tintsFor(state: SessionState): List<SquareTint> {
    val hint = state.hint ?: return emptyList()
    return listOf(SquareTint(hint.from, Arcade.Blue, 0.55f))
}
