package app.notchess.ui.online

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.notchess.core.Language
import app.notchess.core.Material
import app.notchess.core.Side
import app.notchess.core.online.GameStatus
import app.notchess.core.online.LichessPlayer
import app.notchess.core.online.OnlineGame
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.Scene
import app.notchess.ui.art.globeEmblem
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.PieceVectors
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.BoardAction
import app.notchess.ui.components.BoardActionBar
import app.notchess.ui.components.BoardArea
import app.notchess.ui.components.BoardOption
import app.notchess.ui.components.BoardOverlay
import app.notchess.ui.components.BrowsableMoveList
import app.notchess.ui.components.BrowseActions
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.EndingHeader
import app.notchess.ui.components.GameEnding
import app.notchess.ui.components.MaterialLine
import app.notchess.ui.components.MomentHeader
import app.notchess.ui.components.OptionsAction
import app.notchess.ui.components.OptionsSheet
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.appear
import app.notchess.ui.components.confetti
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.moveAt
import app.notchess.ui.components.positionAfter
import app.notchess.ui.components.rememberMoveBrowsing
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import java.util.Locale

/** An online game: board, both players with their clocks, and the actions. No coach, no engine. */
@Composable
fun OnlineGameScreen(viewModel: OnlineViewModel, onBack: () -> Unit, onOpenReport: (Long) -> Unit) {
    val game = viewModel.game ?: return
    val position = viewModel.position ?: return
    val browsing = rememberMoveBrowsing(game.moves.size)
    var optionsOpen by rememberSaveable { mutableStateOf(false) }
    // The end card shows once; closed, the board stays, with a new game at hand.
    var endClosed by rememberSaveable(game.full.id, game.isOver) { mutableStateOf(false) }
    // No way back out of a game being played: Back offers the options (resign…) instead.
    PlatformBackHandler(enabled = !game.isOver) { optionsOpen = true }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("online-game"),
        ) {
            GameTopBar(game, onBack.takeIf { game.isOver })
            // The players, the moves and a status line keep their room around the board.
            BoardArea(reserve = 196.dp) { slot ->
                val top = viewModel.orientation.opposite
                val shown = browsing.shown
                val shownPosition = game.moves.positionAfter(shown) ?: position
                val material = remember(shownPosition) { Material.of(shownPosition) }
                PlayerRow(game, top, viewModel.nowMs, material, Modifier.padding(top = 8.dp, bottom = 8.dp))
                ChessBoard(
                    position = shownPosition,
                    orientation = viewModel.orientation,
                    lastMove = if (shown == null) viewModel.lastMove else game.moves.moveAt(shown),
                    movableSide = if (shown == null && viewModel.canMove) game.me else null,
                    cornerRadius = slot.corner,
                    onMove = viewModel::play,
                    modifier = Modifier.size(slot.size),
                )
                PlayerRow(game, top.opposite, viewModel.nowMs, material, Modifier.padding(top = 8.dp))
                BrowsableMoveList(
                    moves = game.moves,
                    browsing = browsing,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                // One line of status, always the same height: the board never moves for it.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (!game.isOver) StatusLine(game, viewModel)
                }
            }
            BoardActionBar {
                OptionsAction(onClick = { optionsOpen = true })
                if (game.isOver && endClosed) {
                    viewModel.reportId?.let { id ->
                        BoardAction(tr("Game report", "Bilan de la partie"), ActionIcon.REPORT, onClick = { onOpenReport(id) })
                    }
                    BoardAction(tr("New game", "Nouvelle partie"), ActionIcon.RESTART, onClick = viewModel::newGame)
                }
                BrowseActions(browsing)
            }
        }
        when {
            game.isOver && !endClosed -> BoardOverlay(onDismiss = { endClosed = true }, modifier = Modifier.testTag("end"), closable = true) {
                EndPanel(game, viewModel, onBack, onOpenReport)
            }
            game.isOver -> Unit
            viewModel.confirmingResign -> BoardOverlay(onDismiss = viewModel::cancelResign) { ResignPanel(viewModel) }
            // An offer is answered: a tap beside the card does not decline it.
            viewModel.opponentOffersDraw -> BoardOverlay(onDismiss = null, modifier = Modifier.testTag("draw-offer")) { DrawOfferPanel(viewModel) }
            viewModel.opponentAsksTakeback -> BoardOverlay(onDismiss = null, modifier = Modifier.testTag("takeback-request")) { TakebackPanel(viewModel) }
            viewModel.canClaim && !viewModel.claimPostponed ->
                BoardOverlay(onDismiss = viewModel::postponeClaim, modifier = Modifier.testTag("claim")) { ClaimPanel(viewModel) }
        }
        if (optionsOpen) {
            val playing = !game.isOver
            OptionsSheet(
                listOfNotNull(
                    if (game.canAbort) {
                        BoardOption(tr("Abort the game", "Annuler la partie"), ActionIcon.ABORT, viewModel::abort, enabled = playing)
                    } else {
                        BoardOption(tr("Offer a draw", "Proposer la nulle"), ActionIcon.AGREE, viewModel::offerDraw, enabled = viewModel.canOfferDraw)
                    },
                    when {
                        game.canAbort -> null
                        game.takebackAskedByMe -> BoardOption(tr("Cancel the takeback request", "Annuler la demande de reprise"), ActionIcon.CLOSE, viewModel::cancelTakeback)
                        else -> BoardOption(tr("Ask for a takeback", "Demander une reprise"), ActionIcon.UNDO, viewModel::askTakeback, enabled = game.canAskTakeback)
                    },
                    if (viewModel.canClaim) BoardOption(tr("Claim victory", "Réclamer la victoire"), ActionIcon.VICTORY, { viewModel.claim(victory = true) }) else null,
                    if (viewModel.canClaim) BoardOption(tr("Claim a draw", "Réclamer la nulle"), ActionIcon.AGREE, { viewModel.claim(victory = false) }) else null,
                    BoardOption(tr("Flip the board", "Tourner l'échiquier"), ActionIcon.FLIP, viewModel::flip),
                    BoardOption(tr("Resign", "Abandonner"), ActionIcon.RESIGN, viewModel::askResign, enabled = playing && !game.canAbort, danger = true),
                ),
                onDismiss = { optionsOpen = false },
            )
        }
    }
}

@Composable
private fun GameTopBar(game: OnlineGame, onBack: (() -> Unit)?) {
    val clock = game.full.timeControl
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) RoundIconButton(ActionIcon.PREVIOUS, tr("Back", "Retour"), onBack)
        Emblem(Scene.ONLINE.world, size = 44.dp) { globeEmblem() }
        Column(Modifier.weight(1f)) {
            Text(
                "Lichess" + (clock?.let { " · ${it.label}" } ?: ""),
                style = ArcadeType.Strong,
                color = Arcade.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val speed = clock?.speed?.let { speedLabel(it) }
            Text(
                listOfNotNull(speed, ratedLabel(game.full.rated)).joinToString(" · "),
                style = ArcadeType.Caption,
                color = Arcade.CobaltInk,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlayerRow(game: OnlineGame, side: Side, nowMs: Long, material: Material, modifier: Modifier = Modifier) {
    val isMe = side == game.me
    val player: LichessPlayer = if (isMe) game.player else game.opponent
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isMe) Arcade.Coral else Arcade.Cobalt),
            contentAlignment = Alignment.Center,
        ) {
            if (isMe) {
                Image(if (side == Side.WHITE) PieceVectors.WhitePawn else PieceVectors.BlackPawn, contentDescription = null, modifier = Modifier.size(26.dp))
            } else {
                Text(player.name.take(1).uppercase(), style = ArcadeType.Strong, color = Color.White)
            }
        }
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                player.title?.let {
                    Text(
                        it,
                        style = ArcadeType.Label.copy(fontWeight = FontWeight.Bold),
                        color = Arcade.OnYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Arcade.Yellow)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Text(
                    if (isMe) tr("You", "Toi") else player.name,
                    style = ArcadeType.Strong,
                    color = Arcade.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val rating = player.rating?.let { formatNumber(it) + if (player.provisional) "?" else "" }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    listOfNotNull(if (isMe) player.name else null, rating).joinToString(" · ").ifEmpty { " " },
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                MaterialLine(material, side)
            }
        }
        game.remainingMs(side, nowMs)?.let { ClockBox(it, running = game.runningClock == side) }
    }
}

@Composable
private fun ClockBox(ms: Long, running: Boolean) {
    val low = ms < 20_000
    val background = when {
        running && low -> Arcade.Red
        running -> Arcade.Text
        else -> Arcade.Surface2
    }
    val ink = when {
        running && low -> Color.White
        running -> Arcade.Background
        low -> Arcade.RedInk
        else -> Arcade.TextSoft
    }
    val text = formatClock(ms, LocalLanguage.current)
    Box(
        Modifier
            .widthIn(min = 92.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .semantics { contentDescription = text }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(text, style = ArcadeType.Number.copy(fontSize = 20.sp, lineHeight = 24.sp), color = ink, maxLines = 1)
    }
}

/** "9:58", "1:02:03", and tenths under ten seconds ("0:07.4", "0:07,4" in French). */
fun formatClock(ms: Long, language: Language): String {
    val clamped = ms.coerceAtLeast(0)
    val totalSeconds = clamped / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        clamped < 10_000 -> {
            val tenths = (clamped / 100) % 10
            String.format(Locale.ROOT, "%d:%02d", minutes, seconds) + (if (language == Language.FRENCH) "," else ".") + tenths
        }
        else -> String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/** The one thing to know now, most urgent first: a problem, the opponent gone, a draw offered, whose move. */
@Composable
private fun StatusLine(game: OnlineGame, viewModel: OnlineViewModel) {
    val message = viewModel.message
    when {
        message != null -> NoticeLine(message.localized(), Arcade.RedInk, maxLines = 1, icon = ActionIcon.WARNING)
        viewModel.opponentGone -> NoticeLine(tr("Your opponent left the game.", "Ton adversaire a quitté la partie."), Arcade.OrangeInk, maxLines = 1, icon = ActionIcon.WARNING)
        viewModel.drawOffers.byMe -> NoticeLine(tr("Draw offered.", "Nulle proposée."), Arcade.YellowInk, maxLines = 1, icon = ActionIcon.AGREE)
        game.takebackAskedByMe -> NoticeLine(tr("Takeback requested.", "Reprise demandée."), Arcade.YellowInk, maxLines = 1, icon = ActionIcon.UNDO)
        viewModel.pendingMove != null -> NoticeLine(tr("Move sent…", "Coup envoyé…"), Arcade.Muted, maxLines = 1)
        game.isMyTurn -> NoticeLine(tr("Your move", "À toi de jouer"), Arcade.GreenInk, maxLines = 1)
        else -> NoticeLine(tr("Your opponent is thinking…", "Ton adversaire réfléchit…"), Arcade.Muted, maxLines = 1)
    }
}

@Composable
private fun ResignPanel(viewModel: OnlineViewModel) {
    Panel {
        MomentHeader(ActionIcon.RESIGN, tr("Resign this game?", "Abandonner la partie ?"), tr("It will count as a loss.", "Elle comptera comme une défaite."))
        ButtonPair(
            {
                ArcadeButton(
                    tr("Yes, resign", "Oui, abandonner"),
                    viewModel::resign,
                    color = Arcade.Red,
                    shadow = Arcade.CoralShadow,
                    contentColor = Color.White,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            { QuietButton(tr("Keep playing", "Continuer"), viewModel::cancelResign, modifier = Modifier.fillMaxWidth()) },
        )
    }
}

@Composable
private fun DrawOfferPanel(viewModel: OnlineViewModel) {
    Panel {
        MomentHeader(ActionIcon.AGREE, tr("Your opponent offers a draw", "Ton adversaire propose la nulle"))
        ButtonPair(
            {
                ArcadeButton(
                    tr("Accept", "Accepter"),
                    viewModel::offerDraw,
                    color = Arcade.Yellow,
                    shadow = Color(0xFFB08A10),
                    contentColor = Arcade.OnYellow,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            { QuietButton(tr("Decline", "Refuser"), viewModel::declineDraw, modifier = Modifier.fillMaxWidth()) },
        )
        viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
    }
}

@Composable
private fun TakebackPanel(viewModel: OnlineViewModel) {
    Panel {
        MomentHeader(ActionIcon.UNDO, tr("Your opponent asks for a takeback", "Ton adversaire demande une reprise"))
        ButtonPair(
            {
                ArcadeButton(
                    tr("Accept", "Accepter"),
                    { viewModel.answerTakeback(accept = true) },
                    color = Arcade.Yellow,
                    shadow = Color(0xFFB08A10),
                    contentColor = Arcade.OnYellow,
                    height = 46.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            { QuietButton(tr("Decline", "Refuser"), { viewModel.answerTakeback(accept = false) }, modifier = Modifier.fillMaxWidth()) },
        )
        viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
    }
}

/** The opponent left long enough ago: the win or a draw can be claimed, or the player waits. */
@Composable
private fun ClaimPanel(viewModel: OnlineViewModel) {
    Panel {
        MomentHeader(ActionIcon.VICTORY, tr("Your opponent left the game", "Ton adversaire a quitté la partie"))
        ArcadeButton(
            tr("Claim victory", "Réclamer la victoire"),
            { viewModel.claim(victory = true) },
            height = 46.dp,
            modifier = Modifier.fillMaxWidth(),
        )
        ButtonPair(
            { QuietButton(tr("Claim a draw", "Réclamer la nulle"), { viewModel.claim(victory = false) }, modifier = Modifier.fillMaxWidth()) },
            { QuietButton(tr("Wait", "Attendre"), viewModel::postponeClaim, modifier = Modifier.fillMaxWidth()) },
        )
        viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
    }
}

@Composable
private fun EndPanel(game: OnlineGame, viewModel: OnlineViewModel, onBack: () -> Unit, onOpenReport: (Long) -> Unit) {
    val score = game.myScore
    val (title, color) = when (score) {
        1.0 -> tr("Victory", "Victoire") to Arcade.GreenInk
        0.0 -> tr("Defeat", "Défaite") to Arcade.RedInk
        0.5 -> tr("Draw", "Nulle") to Arcade.YellowInk
        else -> tr("Game aborted", "Partie annulée") to Arcade.Text
    }
    Panel(Modifier.appear().confetti(score == 1.0, seed = 13)) {
        if (score != null) {
            EndingHeader(GameEnding.of(score), title, color, endReason(game))
        } else {
            MomentHeader(ActionIcon.ABORT, title, endReason(game))
        }
        // The report analyses the game with the engine: both sides' moves, the mistakes to review.
        viewModel.reportId?.let { id ->
            ArcadeButton(tr("Game report", "Bilan de la partie"), { onOpenReport(id) }, icon = ActionIcon.REPORT, modifier = Modifier.fillMaxWidth())
        }
        viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
        ButtonPair(
            { QuietButton(tr("New game", "Nouvelle partie"), viewModel::newGame, modifier = Modifier.fillMaxWidth()) },
            { QuietButton(tr("Back", "Retour"), onBack, modifier = Modifier.fillMaxWidth()) },
        )
    }
}

@Composable
private fun endReason(game: OnlineGame): String? {
    val won = game.state.winner == game.me
    return when (game.state.status) {
        GameStatus.MATE -> tr("Checkmate.", "Échec et mat.")
        GameStatus.RESIGN -> if (won) tr("Your opponent resigned.", "Ton adversaire a abandonné.") else tr("You resigned.", "Tu as abandonné.")
        GameStatus.STALEMATE -> tr("Stalemate.", "Pat.")
        GameStatus.TIMEOUT -> if (won) tr("Your opponent left.", "Ton adversaire est parti.") else tr("You left the game.", "Tu as quitté la partie.")
        GameStatus.OUT_OF_TIME -> when {
            game.state.winner == null -> tr("Out of time.", "Temps écoulé.")
            won -> tr("Your opponent ran out of time.", "Ton adversaire a perdu au temps.")
            else -> tr("You ran out of time.", "Tu as perdu au temps.")
        }
        GameStatus.ABORTED -> tr("Nobody wins or loses.", "Personne ne gagne ni ne perd.")
        GameStatus.NO_START -> tr("The game didn't start.", "La partie n'a pas commencé.")
        GameStatus.INSUFFICIENT_MATERIAL_CLAIM -> tr("Not enough material to mate.", "Pas assez de matériel pour mater.")
        GameStatus.CHEAT -> tr("Cheating detected.", "Triche détectée.")
        GameStatus.DRAW -> null
        else -> tr("Game over.", "Partie terminée.")
    }
}
