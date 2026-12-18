package app.notchess.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Side
import app.notchess.core.coach.EngineSettings
import app.notchess.core.course.Curriculum
import app.notchess.core.play.Phase
import app.notchess.core.play.SessionState
import app.notchess.data.AppServices
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.PieceVectors
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardOption
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.BrowseActions
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.OptionsAction
import app.notchess.ui.components.OptionsSheet
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Game against Stockfish; the coach analyses the whole game once it is over. */
@Composable
fun GameScreen(
    services: AppServices,
    onBack: () -> Unit,
    /** Opens the report of the finished game (its id in the history). */
    onOpenReport: ((Long) -> Unit)? = null,
    /** A journey stage's game (a world's game or boss) instead of the adaptive opponent. */
    stageGame: StageGame? = null,
    viewModel: GameViewModel = viewModel {
        GameViewModel(services.engines, services.profiles, services.sounds, history = services.history, reports = services.reports, stageGame = stageGame)
    },
) {
    LaunchedEffect(stageGame) { viewModel.ensureGame(stageGame) }
    val state = viewModel.state ?: return
    val browsing = rememberMoveBrowsing(state.moves.size)

    val scroll = rememberScrollState()
    val over = state.phase == Phase.OVER
    val resigning = viewModel.confirmingResign && !over
    val playing = !over && state.phase != Phase.STARTING && state.phase != Phase.ENGINE_ERROR
    LaunchedEffect(over, resigning) {
        // Game over, or resigning: the panel comes into view under the board.
        if (over || resigning) {
            withFrameNanos { }
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    // No way back out of a game being played, as on chess sites: Back offers the options
    // (resign…) instead, and the back button shows once the game is over.
    PlatformBackHandler(enabled = playing) { optionsOpen = true }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Arcade.Background)
                .statusBarsPadding()
                .testTag("game")
                .semantics { stateDescription = "${state.phase.name}:${state.moves.size}" + hintState(state) },
        ) {
            TopBar(state, viewModel.stageGame, viewModel.matchGame, onBack.takeIf { !playing })
            BoardArea(reserve = 148.dp, scroll = scroll) { slot ->
                // Looking back at an earlier position: nothing to play there, no hint drawn.
                val shown = browsing.shown
                ChessBoard(
                    position = state.moves.positionAfter(shown) ?: state.position,
                    orientation = viewModel.orientation,
                    lastMove = if (shown == null) state.lastMove else state.moves.moveAt(shown),
                    arrows = if (shown == null) arrowsFor(state) else emptyList(),
                    tints = if (shown == null) tintsFor(state) else emptyList(),
                    movableSide = if (shown == null && state.isPlayerTurn) state.config.playerSide else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    modifier = Modifier.size(slot.size),
                )
                PlayerRow(state, viewModel.playerElo)
                BrowsableMoveList(
                    moves = state.moves,
                    browsing = browsing,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        // The engine is starting (the first time, its network is unpacked too).
                        state.phase == Phase.STARTING -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            LoadingEmblem(tr("Getting the game ready…", "Préparation de la partie…"), size = 72.dp)
                        }
                        viewModel.confirmingResign && !over ->
                            ResignPanel(onResign = viewModel::resign, onCancel = viewModel::cancelResign)
                        over -> state.summary?.let { summary ->
                            val reportId = viewModel.reportId
                            val outcome = viewModel.outcome
                            viewModel.stageGame?.let { game -> outcome?.let { StageGameResult(game, it) } }
                            EndPanel(
                                summary = summary,
                                eloChange = viewModel.eloChange,
                                report = viewModel.report,
                                analysisProgress = viewModel.analysisProgress,
                                analysisFailed = viewModel.analysisFailed,
                                onRetryAnalysis = viewModel::retryAnalysis,
                                onNewGame = viewModel::newGame,
                                newGameLabel = if (outcome?.match?.isOver == false) tr("Next game", "Partie suivante") else null,
                                onBack = onBack,
                                onReport = if (onOpenReport != null && reportId != null) ({ onOpenReport(reportId) }) else null,
                            )
                        }
                        state.phase == Phase.ENGINE_ERROR -> EngineErrorPanel(onRetry = viewModel::retryEngine)
                        else -> StatusPanel(state)
                    }
                }
            }
            BoardActionBar {
                OptionsAction(onClick = { optionsOpen = true })
                BoardAction(
                    tr("Hint", "Indice"),
                    AppIcons.Bulb,
                    onClick = {
                        browsing.live()
                        viewModel.hint()
                    },
                    enabled = state.isPlayerTurn,
                    highlight = if (state.hint != null || state.hintPending) Arcade.Yellow else null,
                )
                BrowseActions(browsing)
            }
        }
        if (optionsOpen) {
            OptionsSheet(
                listOf(
                    BoardOption(tr("Take back", "Reprendre le coup"), {
                        browsing.live()
                        viewModel.undo()
                    }, enabled = state.canUndo && !over),
                    BoardOption(tr("Flip the board", "Tourner l'échiquier"), viewModel::flip),
                    BoardOption(tr("Resign", "Abandonner"), viewModel::askResign, enabled = playing, danger = true),
                ),
                onDismiss = { optionsOpen = false },
            )
        }
    }
}

@Composable
private fun TopBar(state: SessionState, stageGame: StageGame?, matchGame: Int, onBack: (() -> Unit)?) {
    val opponent = state.config.opponentElo
    val subtitle = when (state.phase) {
        Phase.STARTING -> tr("Getting ready…", "Se prépare…")
        Phase.OPPONENT_TURN -> tr("Thinking…", "Réfléchit…")
        else -> when {
            stageGame?.isBoss == true -> tr(
                "Boss of world ${stageGame.world} · game $matchGame of ${Curriculum.BOSS_GAMES}",
                "Boss du monde ${stageGame.world} · partie $matchGame sur ${Curriculum.BOSS_GAMES}",
            )
            stageGame != null -> tr("World ${stageGame.world} game", "Partie du monde ${stageGame.world}")
            state.aids > 0 -> tr("Unrated game", "Partie non classée")
            else -> tr("Rated game", "Partie classée")
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Arcade.Cobalt),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Engine, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column {
                val strength = if (EngineSettings.isFullStrength(opponent)) tr("full strength", "pleine puissance") else formatNumber(opponent)
                Text("Stockfish · $strength", style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = ArcadeType.Caption, color = Arcade.CobaltLight)
            }
        }
    }
}

@Composable
private fun PlayerRow(state: SessionState, playerElo: Int) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Arcade.Coral),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                if (state.config.playerSide == Side.WHITE) PieceVectors.WhitePawn else PieceVectors.BlackPawn,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(tr("You · ${formatNumber(playerElo)}", "Toi · ${formatNumber(playerElo)}"), style = ArcadeType.Strong, color = Arcade.Text, modifier = Modifier.weight(1f))
    }
}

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
