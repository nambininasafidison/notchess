package app.notchess.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.Side
import app.notchess.core.coach.EngineSettings
import app.notchess.core.coach.MoveQuality
import app.notchess.core.play.Phase
import app.notchess.core.play.SessionState
import app.notchess.data.AppServices
import app.notchess.ui.board.BoardArrow
import app.notchess.ui.board.BoardBadge
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.PieceVectors
import app.notchess.ui.board.SquareTint
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.MoveListHint
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Game against Stockfish with the coach (game screen mockup). */
@Composable
fun GameScreen(
    services: AppServices,
    onBack: () -> Unit,
    /** Opens the report of the finished game (its id in the history). */
    onOpenReport: ((Long) -> Unit)? = null,
    /** A world's boss to challenge instead of the adaptive opponent. */
    boss: BossChallenge? = null,
    viewModel: GameViewModel = viewModel {
        GameViewModel(services.engines, services.profiles, services.sounds, history = services.history, boss = boss)
    },
) {
    LaunchedEffect(boss) { viewModel.ensureGame(boss) }
    val state = viewModel.state ?: return
    val coach = state.coachEnabled

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        // The board takes the full width, except on a short screen: there is always room
        // left for the coach panel (~200 dp) below the bars and the move list.
        val boardSize = min(maxWidth - 32.dp - (if (coach) 18.dp else 0.dp), maxHeight - 470.dp).coerceAtLeast(200.dp)
        Column(
            Modifier
                .fillMaxSize()
                .testTag("game")
                .semantics { stateDescription = "${state.phase.name}:${state.moves.size}" },
        ) {
            TopBar(state, viewModel.playerElo, viewModel.boss, onBack, onToggleCoach = { viewModel.setCoachEnabled(!coach) })
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                if (coach) {
                    EvalBar(state, viewModel.orientation, Modifier.width(12.dp).height(boardSize))
                }
                ChessBoard(
                    position = state.position,
                    orientation = viewModel.orientation,
                    lastMove = state.lastMove,
                    arrows = arrowsFor(state),
                    badges = badgesFor(state),
                    tints = tintsFor(state),
                    movableSide = if (state.isPlayerTurn) state.config.playerSide else null,
                    onMove = viewModel::play,
                    modifier = Modifier.size(boardSize),
                )
            }
            PlayerRow(state, viewModel.playerElo)
            GameMoveList(state)
            if (state.phase == Phase.STARTING) {
                // The engine is starting (the first time, its network is unpacked too).
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingEmblem(tr("Stockfish is warming up…", "Stockfish se prépare…"), size = 72.dp)
                }
            } else {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val feedback = state.feedback
                    when {
                        viewModel.confirmingResign && state.phase != Phase.OVER ->
                            ResignPanel(onResign = viewModel::resign, onCancel = viewModel::cancelResign)
                        state.phase == Phase.OVER -> state.summary?.let { summary ->
                            val reportId = viewModel.reportId
                            viewModel.boss?.let { BossResult(it, viewModel.bossBeaten) }
                            EndPanel(
                                summary, viewModel.eloChange, viewModel.reviewsThisGame, onNewGame = viewModel::newGame, onBack = onBack,
                                onReport = if (onOpenReport != null && reportId != null) ({ onOpenReport(reportId) }) else null,
                            )
                        }
                        state.phase == Phase.ENGINE_ERROR -> EngineErrorPanel(state.error?.localized(), onRetry = viewModel::retryEngine)
                        feedback != null && coach -> CoachPanel(feedback, onRetry = viewModel::retry, onContinue = viewModel::continueGame)
                        else -> StatusPanel(state)
                    }
                }
            }
            if (state.phase == Phase.OVER) {
                // Game over: the summary buttons are enough, so leave it the room.
                Spacer(Modifier.navigationBarsPadding())
            } else {
                ActionBar(
                    state = state,
                    hintActive = state.hint != null,
                    onHint = viewModel::hint,
                    onUndo = viewModel::undo,
                    onFlip = viewModel::flip,
                    onResign = viewModel::askResign,
                )
            }
        }
    }
}

@Composable
private fun TopBar(state: SessionState, playerElo: Int, boss: BossChallenge?, onBack: () -> Unit, onToggleCoach: () -> Unit) {
    val opponent = state.config.opponentElo
    val gap = opponent - playerElo
    val subtitle = when (state.phase) {
        Phase.STARTING -> tr("Warming up…", "Se prépare…")
        Phase.OPPONENT_TURN -> tr("Thinking…", "Réfléchit…")
        else -> when {
            boss != null -> tr("Boss of world ${boss.world}", "Boss du monde ${boss.world}")
            EngineSettings.isFullStrength(opponent) -> tr("Full strength, no limits", "Pleine puissance, sans limite")
            gap >= 0 -> tr("+$gap above you · adaptive", "+$gap sur toi · adaptatif")
            else -> tr("${-gap} below you · adaptive", "${-gap} sous toi · adaptatif")
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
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
                val strength = if (EngineSettings.isFullStrength(opponent)) "max" else formatNumber(opponent)
                Text("Stockfish · $strength", style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = ArcadeType.Caption, color = Arcade.CobaltLight)
            }
        }
        val on = state.coachEnabled
        val coachDescription = if (on) tr("Coach on", "Coach activé") else tr("Coach off", "Coach désactivé")
        Row(
            Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (on) Arcade.CobaltDeep else Arcade.Surface)
                .clickable(role = Role.Switch, onClick = onToggleCoach)
                .semantics { contentDescription = coachDescription }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (on) Arcade.GreenLight else Arcade.Faint),
            )
            Text("Coach", style = ArcadeType.Label.copy(fontWeight = FontWeight.Bold), color = if (on) Color(0xFFC7D0FF) else Arcade.Muted)
        }
    }
}

/** Evaluation bar: White's share, on White's side of the board. */
@Composable
private fun EvalBar(state: SessionState, orientation: Side, modifier: Modifier) {
    val playerWin = state.evaluation?.winPercent() ?: 50.0
    val whiteWin = if (state.config.playerSide == Side.WHITE) playerWin else 100.0 - playerWin
    val fraction by animateFloatAsState((whiteWin / 100.0).toFloat().coerceIn(0.03f, 0.97f), tween(450), label = "eval")
    val score = state.evaluation?.display(LocalLanguage.current)
    val description = if (score != null) tr("Evaluation $score", "Évaluation $score") else tr("Evaluation unknown", "Évaluation inconnue")
    Column(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Arcade.Line)
            .semantics { contentDescription = description },
    ) {
        if (orientation == Side.WHITE) {
            Spacer(Modifier.weight(1f - fraction).fillMaxWidth())
            Box(Modifier.weight(fraction).fillMaxWidth().background(Arcade.Text))
        } else {
            Box(Modifier.weight(fraction).fillMaxWidth().background(Arcade.Text))
            Spacer(Modifier.weight(1f - fraction).fillMaxWidth())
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
        val evaluation = state.evaluation
        if (state.coachEnabled && evaluation != null && state.phase != Phase.OVER) {
            Text(evaluation.display(LocalLanguage.current), style = ArcadeType.Number, color = Arcade.Muted)
        }
    }
}

@Composable
private fun GameMoveList(state: SessionState) {
    if (state.moves.isEmpty()) {
        val text = when {
            state.phase == Phase.OVER -> ""
            state.config.playerSide == Side.WHITE -> tr("You have White: you move first.", "Tu as les Blancs : à toi d'ouvrir.")
            else -> tr("You have Black: Stockfish moves first.", "Tu as les Noirs : Stockfish ouvre.")
        }
        MoveListHint(text, minHeight = 40.dp, modifier = Modifier.padding(horizontal = 16.dp))
        return
    }
    val scroll = rememberScrollState()
    val notation = LocalLanguage.current.notation
    LaunchedEffect(state.moves.size) { scroll.animateScrollTo(scroll.maxValue) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(horizontal = 16.dp)
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        state.moves.forEachIndexed { i, pm ->
            if (pm.side == Side.WHITE || i == 0) {
                Text(
                    if (pm.side == Side.WHITE) "${pm.moveNumber}." else "${pm.moveNumber}…",
                    style = ArcadeType.BodySmall,
                    color = Arcade.Faint,
                )
            }
            val quality = state.judged[i]?.quality
            // In the list, only what matters is marked: mistakes and brilliant moves.
            val marked = quality?.takeIf { it.isError || it == MoveQuality.BRILLIANT }
            val mark = marked?.symbol.orEmpty()
            val last = i == state.moves.lastIndex
            val text = pm.san(notation) + mark
            if (last) {
                val chip = marked?.let { QualityStyle.of(it) }
                Text(
                    text,
                    style = ArcadeType.BodySmall.copy(fontWeight = FontWeight.Bold),
                    color = chip?.ink ?: Arcade.Text,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chip?.color ?: Arcade.Cobalt)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            } else {
                Text(
                    text,
                    style = ArcadeType.BodySmall.copy(fontWeight = if (mark.isNotEmpty()) FontWeight.Bold else FontWeight.Normal),
                    color = marked?.let { QualityStyle.of(it).text } ?: Arcade.TextSoft,
                )
            }
        }
    }
}

@Composable
private fun ActionBar(
    state: SessionState,
    hintActive: Boolean,
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onFlip: () -> Unit,
    onResign: () -> Unit,
) {
    val playing = state.phase != Phase.OVER && state.phase != Phase.STARTING && state.phase != Phase.ENGINE_ERROR
    Column(
        Modifier
            .fillMaxWidth()
            .background(Arcade.NavBackground)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = Arcade.NavLine)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            Action(tr("Hint", "Indice"), AppIcons.Bulb, state.isPlayerTurn, onHint, Modifier.weight(1f), highlight = if (hintActive) Arcade.Yellow else null)
            Action(tr("Undo", "Annuler"), AppIcons.Undo, state.canUndo, onUndo, Modifier.weight(1f))
            Action(tr("Flip", "Tourner"), AppIcons.Flip, true, onFlip, Modifier.weight(1f))
            Action(tr("Resign", "Abandon"), AppIcons.Flag, playing, onResign, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Action(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit, modifier: Modifier, highlight: Color? = null) {
    val color = when {
        !enabled -> Arcade.Faint.copy(alpha = 0.6f)
        highlight != null -> highlight
        else -> Arcade.Muted
    }
    Column(
        modifier
            .fillMaxHeight()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, style = ArcadeType.Label.copy(fontSize = 13.sp), color = color)
    }
}

// --- What the coach draws on the board ---

private fun arrowsFor(state: SessionState): List<BoardArrow> {
    val arrows = mutableListOf<BoardArrow>()
    val feedback = state.feedback
    if (state.coachEnabled && feedback != null && !feedback.stale && state.phase != Phase.OVER) {
        val j = feedback.judgement
        feedback.bestMove?.takeIf { it != j.played }?.let { arrows += BoardArrow(it.from, it.to, Arcade.Green) }
        if (j.quality.isError) feedback.refutation?.let { arrows += BoardArrow(it.from, it.to, Arcade.Orange) }
    }
    state.hint?.move?.let { arrows += BoardArrow(it.from, it.to, Arcade.Blue) }
    return arrows
}

private fun badgesFor(state: SessionState): List<BoardBadge> {
    val feedback = state.feedback ?: return emptyList()
    if (!state.coachEnabled || feedback.stale) return emptyList()
    val style = QualityStyle.of(feedback.quality)
    return listOf(BoardBadge(feedback.judgement.played.to, feedback.quality.symbol, style.color, style.ink))
}

private fun tintsFor(state: SessionState): List<SquareTint> {
    val hint = state.hint ?: return emptyList()
    return listOf(SquareTint(hint.from, Arcade.Blue, 0.55f))
}
