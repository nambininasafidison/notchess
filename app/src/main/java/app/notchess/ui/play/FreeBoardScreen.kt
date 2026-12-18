package app.notchess.ui.play

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Language
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.data.SoundPlayer
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardOption
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.BrowseActions
import app.notchess.ui.components.OptionsAction
import app.notchess.ui.components.OptionsSheet
import app.notchess.ui.components.Panel
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Full-screen free board: alone or with a friend on the same phone, without limits. */
@Composable
fun FreeBoardScreen(
    onBack: () -> Unit,
    sounds: SoundPlayer = SoundPlayer.SILENT,
    viewModel: FreeBoardViewModel = viewModel { FreeBoardViewModel(sounds) },
) {
    val state = viewModel.state
    val browsing = rememberMoveBrowsing(state.moves.size)
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Arcade.Background)
                .statusBarsPadding(),
        ) {
            TopBar(state.position.sideToMove, state.result != null, onBack)
            BoardArea(reserve = 52.dp) { slot ->
                val shown = browsing.shown
                ChessBoard(
                    position = state.moves.positionAfter(shown) ?: state.position,
                    orientation = state.orientation,
                    lastMove = if (shown == null) state.lastMove else state.moves.moveAt(shown),
                    movableSide = if (shown == null && state.result == null) state.position.sideToMove else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    modifier = Modifier.size(slot.size),
                )
                BrowsableMoveList(
                    moves = state.moves,
                    browsing = browsing,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                state.result?.let { result ->
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                        ResultPanel(result, onRestart = viewModel::restart)
                    }
                }
            }
            BoardActionBar {
                OptionsAction(onClick = { optionsOpen = true })
                BrowseActions(browsing)
            }
        }
        if (optionsOpen) {
            OptionsSheet(
                listOf(
                    BoardOption(tr("Take back", "Reprendre le coup"), {
                        browsing.live()
                        viewModel.undo()
                    }, enabled = state.canUndo),
                    BoardOption(tr("Flip the board", "Tourner l'échiquier"), viewModel::flip),
                    BoardOption(tr("Restart", "Recommencer"), {
                        browsing.live()
                        viewModel.restart()
                    }, enabled = state.canUndo),
                ),
                onDismiss = { optionsOpen = false },
            )
        }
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
        RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
        Column(Modifier.weight(1f)) {
            Text(tr("Free board", "Échiquier libre"), style = ArcadeType.Strong, color = Arcade.Text)
            Text(tr("Alone or with a friend", "Seul ou avec un ami"), style = ArcadeType.Caption, color = Arcade.CobaltLight)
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
                        .background(if (toMove == Side.WHITE) Color.White else Color.Black),
                )
                Text(
                    if (toMove == Side.WHITE) tr("White to move", "Aux Blancs") else tr("Black to move", "Aux Noirs"),
                    style = ArcadeType.Label,
                    color = Arcade.TextSoft,
                )
            }
        }
    }
}

@Composable
private fun ResultPanel(result: GameResult, onRestart: () -> Unit) {
    val (title, detail) = describe(result, LocalLanguage.current)
    Panel {
        Text(title, style = ArcadeType.Title, color = Arcade.Text)
        Text(detail, style = ArcadeType.BodySmall, color = Arcade.Muted)
        ArcadeButton(tr("New game", "Nouvelle partie"), onRestart, icon = AppIcons.Restart, modifier = Modifier.fillMaxWidth(), height = 46.dp)
    }
}

/** Title and detail of a finished game, in [language]. */
private fun describe(result: GameResult, language: Language): Pair<String, String> {
    val t = language::pick
    val winner = when (result.outcome) {
        Outcome.WHITE_WINS -> t("White wins", "Les Blancs gagnent")
        Outcome.BLACK_WINS -> t("Black wins", "Les Noirs gagnent")
        Outcome.DRAW -> t("Draw", "Partie nulle")
    }
    return when (result.reason) {
        EndReason.CHECKMATE -> t("Checkmate", "Échec et mat") to winner
        EndReason.STALEMATE -> t("Stalemate", "Pat") to
            t("Not in check, but no legal move: draw.", "Le roi n'est pas en échec mais ne peut plus bouger : nulle.")
        EndReason.THREEFOLD_REPETITION -> t("Draw by repetition", "Nulle par répétition") to
            t("The same position came up three times.", "La même position est revenue trois fois.")
        EndReason.FIFTY_MOVES -> t("50-move rule", "Règle des 50 coups") to
            t("50 moves without a capture or a pawn move: draw.", "50 coups sans prise ni coup de pion : nulle.")
        EndReason.INSUFFICIENT_MATERIAL -> t("Insufficient material", "Matériel insuffisant") to
            t("Neither side can checkmate: draw.", "Plus personne ne peut mater : nulle.")
        EndReason.RESIGNATION -> t("Resignation", "Abandon") to winner
        EndReason.AGREEMENT -> t("Draw by agreement", "Nulle d'un commun accord") to winner
        EndReason.TIMEOUT -> t("Time's up", "Temps écoulé") to winner
    }
}
