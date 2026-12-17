package app.chesscoach.ui.game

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.chesscoach.core.Side
import app.chesscoach.core.coach.EngineSettings
import app.chesscoach.core.coach.MoveQuality
import app.chesscoach.core.play.Phase
import app.chesscoach.core.play.SessionState
import app.chesscoach.data.AppServices
import app.chesscoach.ui.board.BoardArrow
import app.chesscoach.ui.board.BoardBadge
import app.chesscoach.ui.board.ChessBoard
import app.chesscoach.ui.board.PieceVectors
import app.chesscoach.ui.board.SquareTint
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.components.RoundIconButton
import app.chesscoach.ui.components.formatNumber
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

/** Partie contre Stockfish avec le coach (maquette « Partie »). */
@Composable
fun GameScreen(
    services: AppServices,
    onBack: () -> Unit,
    viewModel: GameViewModel = viewModel { GameViewModel(services.engines, services.profiles) },
) {
    LaunchedEffect(Unit) { viewModel.ensureGame() }
    val state = viewModel.state ?: return
    val coach = state.coachEnabled

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        // L'échiquier prend toute la largeur, sauf sur un écran bas : il reste toujours
        // la place du panneau du coach (~200 dp) sous les barres et la liste des coups.
        val boardSize = min(maxWidth - 32.dp - (if (coach) 18.dp else 0.dp), maxHeight - 470.dp).coerceAtLeast(200.dp)
        Column(
            Modifier
                .fillMaxSize()
                .testTag("partie")
                .semantics { stateDescription = "${state.phase.name}:${state.moves.size}" },
        ) {
            TopBar(state, viewModel.playerElo, onBack, onToggleCoach = { viewModel.setCoachEnabled(!coach) })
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
                        EndPanel(summary, viewModel.eloChange, viewModel.reviewsThisGame, onNewGame = viewModel::newGame, onBack = onBack)
                    }
                    state.phase == Phase.ENGINE_ERROR -> EngineErrorPanel(state.error, onRetry = viewModel::retryEngine)
                    feedback != null && coach -> CoachPanel(feedback, onRetry = viewModel::retry, onContinue = viewModel::continueGame)
                    else -> StatusPanel(state)
                }
            }
            if (state.phase == Phase.OVER) {
                // Partie finie : les boutons du bilan suffisent, on lui laisse la place.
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
private fun TopBar(state: SessionState, playerElo: Int, onBack: () -> Unit, onToggleCoach: () -> Unit) {
    val opponent = state.config.opponentElo
    val gap = opponent - playerElo
    val subtitle = when (state.phase) {
        Phase.STARTING -> "Se prépare…"
        Phase.OPPONENT_TURN -> "Réfléchit…"
        else -> when {
            EngineSettings.isFullStrength(opponent) -> "Pleine puissance, sans limite"
            gap >= 0 -> "+$gap sur toi · adaptatif"
            else -> "${-gap} sous toi · adaptatif"
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Back, "Retour", onBack)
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
                Text(subtitle, style = ArcadeType.Caption, color = Arcade.CobaltLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val on = state.coachEnabled
        Row(
            Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (on) Arcade.CobaltDeep else Arcade.Surface)
                .clickable(role = Role.Switch, onClick = onToggleCoach)
                .semantics { contentDescription = if (on) "Coach activé" else "Coach désactivé" }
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

/** Barre d'évaluation : la part des Blancs, du côté des Blancs sur l'échiquier. */
@Composable
private fun EvalBar(state: SessionState, orientation: Side, modifier: Modifier) {
    val playerWin = state.evaluation?.winPercent() ?: 50.0
    val whiteWin = if (state.config.playerSide == Side.WHITE) playerWin else 100.0 - playerWin
    val fraction by animateFloatAsState((whiteWin / 100.0).toFloat().coerceIn(0.03f, 0.97f), tween(450), label = "eval")
    Column(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Arcade.Line)
            .semantics { contentDescription = "Évaluation ${state.evaluation?.display() ?: "inconnue"}" },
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
        Text("Toi · ${formatNumber(playerElo)}", style = ArcadeType.Strong, color = Arcade.Text, modifier = Modifier.weight(1f))
        val evaluation = state.evaluation
        if (state.coachEnabled && evaluation != null && state.phase != Phase.OVER) {
            Text(evaluation.display(), style = ArcadeType.Number, color = Arcade.Muted)
        }
    }
}

@Composable
private fun GameMoveList(state: SessionState) {
    val scroll = rememberScrollState()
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
        if (state.moves.isEmpty() && state.phase != Phase.OVER) {
            val text = if (state.config.playerSide == Side.WHITE) "Tu as les Blancs : à toi d'ouvrir." else "Tu as les Noirs : Stockfish ouvre."
            Text(text, style = ArcadeType.BodySmall, color = Arcade.Muted)
        }
        state.moves.forEachIndexed { i, pm ->
            if (pm.side == Side.WHITE || i == 0) {
                Text(
                    if (pm.side == Side.WHITE) "${pm.moveNumber}." else "${pm.moveNumber}…",
                    style = ArcadeType.BodySmall,
                    color = Arcade.Faint,
                )
            }
            val quality = state.judged[i]?.quality
            // Dans la liste, on ne marque que ce qui compte : les erreurs et les coups brillants.
            val marked = quality?.takeIf { it.isError || it == MoveQuality.BRILLIANT }
            val mark = marked?.symbol.orEmpty()
            val last = i == state.moves.lastIndex
            val text = pm.san(app.chesscoach.core.Notation.FRENCH) + mark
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
            Action("Indice", AppIcons.Bulb, state.isPlayerTurn, onHint, Modifier.weight(1f), highlight = if (hintActive) Arcade.Yellow else null)
            Action("Annuler", AppIcons.Undo, state.canUndo, onUndo, Modifier.weight(1f))
            Action("Tourner", AppIcons.Flip, true, onFlip, Modifier.weight(1f))
            Action("Abandon", AppIcons.Flag, playing, onResign, Modifier.weight(1f))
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

// --- Ce que le coach dessine sur l'échiquier ---

private fun arrowsFor(state: SessionState): List<BoardArrow> {
    val arrows = mutableListOf<BoardArrow>()
    val feedback = state.feedback
    if (state.coachEnabled && feedback != null && !feedback.stale && state.phase != Phase.OVER) {
        val j = feedback.judgement
        j.bestMove?.takeIf { it != j.played && feedback.bestSan != null }?.let { arrows += BoardArrow(it.from, it.to, Arcade.Green) }
        if (j.quality.isError) j.refutation?.takeIf { feedback.refutationSan != null }?.let { arrows += BoardArrow(it.from, it.to, Arcade.Orange) }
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
