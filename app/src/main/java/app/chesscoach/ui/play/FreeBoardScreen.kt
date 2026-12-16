package app.chesscoach.ui.play

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.chesscoach.core.EndReason
import app.chesscoach.core.GameResult
import app.chesscoach.core.Notation
import app.chesscoach.core.Outcome
import app.chesscoach.core.PlayedMove
import app.chesscoach.core.Side
import app.chesscoach.ui.board.ChessBoard
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.components.ArcadeButton
import app.chesscoach.ui.components.Panel
import app.chesscoach.ui.components.QuietButton
import app.chesscoach.ui.components.RoundIconButton
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

/** Échiquier libre en plein écran : on joue les deux camps, sans limite. */
@Composable
fun FreeBoardScreen(onBack: () -> Unit, viewModel: FreeBoardViewModel = viewModel { FreeBoardViewModel() }) {
    val state = viewModel.state
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding(),
    ) {
        TopBar(state.position.sideToMove, state.result != null, onBack)
        ChessBoard(
            position = state.position,
            orientation = state.orientation,
            lastMove = state.lastMove,
            movableSide = if (state.result == null) state.position.sideToMove else null,
            onMove = viewModel::play,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MoveList(state.moves)
            state.result?.let { result ->
                ResultPanel(result, onRestart = viewModel::restart, onUndo = viewModel::undo)
            }
        }
        ActionBar(
            canUndo = state.canUndo,
            onUndo = viewModel::undo,
            onFlip = viewModel::flip,
            onRestart = viewModel::restart,
        )
    }
}

@Composable
private fun TopBar(toMove: Side, over: Boolean, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Back, "Retour", onBack)
        Column(Modifier.weight(1f)) {
            Text("Échiquier libre", style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1)
            Text("Tu joues les deux camps", style = ArcadeType.Caption, color = Arcade.CobaltLight, maxLines = 1)
        }
        if (!over) {
            Row(
                Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Arcade.Surface)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (toMove == Side.WHITE) Color.White else Color.Black)
                        .border(1.5.dp, Arcade.Muted, CircleShape),
                )
                Text(
                    if (toMove == Side.WHITE) "Aux Blancs" else "Aux Noirs",
                    style = ArcadeType.Label,
                    color = Arcade.TextSoft,
                )
            }
        }
    }
}

/** Liste des coups en notation française, le dernier mis en avant. */
@Composable
private fun MoveList(moves: List<PlayedMove>) {
    val scroll = rememberScrollState()
    LaunchedEffect(moves.size) { scroll.animateScrollTo(scroll.maxValue) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (moves.isEmpty()) {
            Text("Touche une pièce, puis sa case d'arrivée. Ou fais-la glisser.", style = ArcadeType.BodySmall, color = Arcade.Muted)
        }
        moves.forEachIndexed { i, pm ->
            if (pm.side == Side.WHITE || i == 0) {
                Text(
                    if (pm.side == Side.WHITE) "${pm.moveNumber}." else "${pm.moveNumber}…",
                    style = ArcadeType.BodySmall,
                    color = Arcade.Faint,
                )
            }
            val last = i == moves.lastIndex
            Text(
                pm.san(Notation.FRENCH),
                style = ArcadeType.BodySmall.copy(fontWeight = if (last) FontWeight.Bold else FontWeight.Normal),
                color = if (last) Arcade.Text else Arcade.TextSoft,
                modifier = if (last) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Arcade.Cobalt)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun ResultPanel(result: GameResult, onRestart: () -> Unit, onUndo: () -> Unit) {
    val (title, detail) = describe(result)
    Panel(accent = if (result.outcome == Outcome.DRAW) Arcade.CobaltLight else Arcade.Coral) {
        Text(title, style = ArcadeType.Title, color = Arcade.Text)
        Text(detail, style = ArcadeType.BodySmall, color = Arcade.Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArcadeButton("Nouvelle partie", onRestart, icon = AppIcons.Restart, modifier = Modifier.weight(1.3f), height = 46.dp)
            QuietButton("Annuler", onUndo, modifier = Modifier.weight(1f), height = 46.dp)
        }
    }
}

private fun describe(result: GameResult): Pair<String, String> {
    val winner = when (result.outcome) {
        Outcome.WHITE_WINS -> "Les Blancs gagnent"
        Outcome.BLACK_WINS -> "Les Noirs gagnent"
        Outcome.DRAW -> "Partie nulle"
    }
    return when (result.reason) {
        EndReason.CHECKMATE -> "Échec et mat" to winner
        EndReason.STALEMATE -> "Pat" to "Le roi n'est pas en échec mais ne peut plus bouger : nulle."
        EndReason.THREEFOLD_REPETITION -> "Nulle par répétition" to "La même position est revenue trois fois."
        EndReason.FIFTY_MOVES -> "Règle des 50 coups" to "50 coups sans prise ni coup de pion : nulle."
        EndReason.INSUFFICIENT_MATERIAL -> "Matériel insuffisant" to "Plus personne ne peut mater : nulle."
        EndReason.RESIGNATION -> "Abandon" to winner
        EndReason.AGREEMENT -> "Nulle d'un commun accord" to winner
        EndReason.TIMEOUT -> "Temps écoulé" to winner
    }
}

@Composable
private fun ActionBar(canUndo: Boolean, onUndo: () -> Unit, onFlip: () -> Unit, onRestart: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Arcade.NavBackground)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = Arcade.NavLine)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            Action("Annuler", AppIcons.Undo, canUndo, onUndo, Modifier.weight(1f))
            Action("Tourner", AppIcons.Flip, true, onFlip, Modifier.weight(1f))
            Action("Recommencer", AppIcons.Restart, canUndo, onRestart, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Action(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = if (enabled) Arcade.Muted else Arcade.Faint.copy(alpha = 0.6f)
    Column(
        modifier
            .fillMaxSize()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, style = ArcadeType.Label, color = color)
    }
}
