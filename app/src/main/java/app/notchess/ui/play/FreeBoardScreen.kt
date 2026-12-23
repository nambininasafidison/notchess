package app.notchess.ui.play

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.EndReason
import app.notchess.core.GameResult
import app.notchess.core.Language
import app.notchess.core.Material
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.data.AppServices
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardOption
import app.notchess.ui.components.BoardOverlay
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.BrowseActions
import app.notchess.ui.components.EndingHeader
import app.notchess.ui.components.GameEnding
import app.notchess.ui.components.OptionsAction
import app.notchess.ui.components.OptionsSheet
import app.notchess.ui.components.PLAYER_STRIP_HEIGHT
import app.notchess.ui.components.Panel
import app.notchess.ui.components.PlayerStrip
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.online.speedLabel
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * Full-screen free board: alone or with a friend on the same phone, with or without a
 * clock. The side at the bottom of the board and the other each have their strip, as on
 * the chess sites. Once the game is over it is in the history, where its report waits.
 */
@Composable
fun FreeBoardScreen(
    services: AppServices,
    onBack: () -> Unit,
    /** Opens the report of the finished game (its id in the history). */
    onOpenReport: ((Long) -> Unit)? = null,
    viewModel: FreeBoardViewModel = viewModel {
        FreeBoardViewModel(
            services.sounds,
            history = services.history,
            clockControl = { services.settings.freeBoardClock },
            now = services.profiles::now,
        )
    },
) {
    val state = viewModel.state
    val browsing = rememberMoveBrowsing(state.moves.size)
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    var endClosed by rememberSaveable(state.reportId, state.isOver) { mutableStateOf(false) }
    val running = state.moves.isNotEmpty() && !state.isOver
    // A game under way: Back asks first (the options), as in a game against Stockfish.
    PlatformBackHandler(enabled = running) { optionsOpen = true }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("free-board"),
        ) {
            TopBar(state, onBack.takeIf { !running })
            BoardArea(reserve = PLAYER_STRIP_HEIGHT * 2 + 44.dp) { slot ->
                val bottom = state.orientation
                val toMove = state.position.sideToMove
                val shown = browsing.shown
                val shownPosition = state.moves.positionAfter(shown) ?: state.position
                val material = remember(shownPosition) { Material.of(shownPosition) }
                SideStrip(bottom.opposite, state, toMove, material)
                ChessBoard(
                    position = shownPosition,
                    orientation = state.orientation,
                    lastMove = if (shown == null) state.lastMove else state.moves.moveAt(shown),
                    movableSide = if (shown == null && !state.isOver) toMove else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    modifier = Modifier.size(slot.size),
                )
                SideStrip(bottom, state, toMove, material)
                BrowsableMoveList(
                    moves = state.moves,
                    browsing = browsing,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            BoardActionBar {
                OptionsAction(onClick = { optionsOpen = true })
                val reportId = state.reportId
                if (state.isOver && endClosed) {
                    if (onOpenReport != null && reportId != null) {
                        BoardAction(tr("Game report", "Bilan de la partie"), ActionIcon.REPORT, onClick = { onOpenReport(reportId) })
                    }
                    BoardAction(tr("New game", "Nouvelle partie"), ActionIcon.RESTART, onClick = {
                        browsing.live()
                        viewModel.restart()
                    })
                }
                BrowseActions(browsing)
            }
        }
        val result = state.result
        if (result != null && !endClosed) {
            val reportId = state.reportId
            BoardOverlay(onDismiss = { endClosed = true }, modifier = Modifier.testTag("end"), closable = true) {
                ResultPanel(
                    result,
                    onRestart = {
                        browsing.live()
                        viewModel.restart()
                    },
                    onReport = if (onOpenReport != null && reportId != null) ({ onOpenReport(reportId) }) else null,
                )
            }
        }
        if (optionsOpen) {
            val playing = !state.isOver
            OptionsSheet(
                listOfNotNull(
                    BoardOption(tr("Take back", "Reprendre le coup"), ActionIcon.UNDO, {
                        browsing.live()
                        viewModel.undo()
                    }, enabled = state.canUndo).takeIf { state.clock == null },
                    BoardOption(tr("Flip the board", "Tourner l'échiquier"), ActionIcon.FLIP, viewModel::flip),
                    BoardOption(tr("Draw by agreement", "Nulle d'un commun accord"), ActionIcon.AGREE, viewModel::agreeDraw, enabled = playing && state.moves.isNotEmpty()),
                    BoardOption(tr("White resigns", "Les Blancs abandonnent"), ActionIcon.RESIGN, { viewModel.resign(Side.WHITE) }, enabled = playing, danger = true),
                    BoardOption(tr("Black resigns", "Les Noirs abandonnent"), ActionIcon.RESIGN, { viewModel.resign(Side.BLACK) }, enabled = playing, danger = true),
                    BoardOption(tr("Restart", "Recommencer"), ActionIcon.RESTART, {
                        browsing.live()
                        viewModel.restart()
                    }, enabled = state.moves.isNotEmpty()),
                ),
                onDismiss = { optionsOpen = false },
            )
        }
    }
}

/** One side of the free board: "White" or "Black", its clock, lit on its turn. */
@Composable
private fun SideStrip(side: Side, state: FreeBoardState, toMove: Side, material: Material) {
    PlayerStrip(
        name = if (side == Side.WHITE) tr("White", "Blancs") else tr("Black", "Noirs"),
        side = side,
        status = tr("To move", "Au trait"),
        clock = state.clock,
        active = !state.isOver && toMove == side,
        material = material,
    )
}

@Composable
private fun TopBar(state: FreeBoardState, onBack: (() -> Unit)?) {
    val clock = state.clock?.control?.let { "${speedLabel(it.speed)} ${it.label}" }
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
            Text(tr("Free board", "Échiquier libre"), style = ArcadeType.Strong, color = Arcade.Text)
            Text(
                clock ?: tr("No clock", "Sans pendule"),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
            )
        }
    }
}

@Composable
private fun ResultPanel(result: GameResult, onRestart: () -> Unit, onReport: (() -> Unit)?) {
    val (title, detail) = describe(result, LocalLanguage.current)
    Panel {
        val ending = if (result.outcome == Outcome.DRAW) GameEnding.DRAW else GameEnding.WIN
        EndingHeader(ending, title, Arcade.Text, detail)
        ArcadeButton(tr("New game", "Nouvelle partie"), onRestart, icon = ActionIcon.RESTART, modifier = Modifier.fillMaxWidth(), height = 46.dp)
        if (onReport != null) {
            QuietButton(tr("Game report", "Bilan de la partie"), onClick = onReport, icon = ActionIcon.REPORT, modifier = Modifier.fillMaxWidth(), height = 46.dp)
        }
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
