package app.notchess.ui.online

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.notchess.core.Language
import app.notchess.core.Side
import app.notchess.core.online.GameStatus
import app.notchess.core.online.LichessPlayer
import app.notchess.core.online.OnlineGame
import app.notchess.ui.board.ChessBoard
import app.notchess.ui.board.PieceVectors
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.MoveListHint
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import java.util.Locale

/** An online game: board, both players with their clocks, and the actions. No coach, no engine. */
@Composable
fun OnlineGameScreen(viewModel: OnlineViewModel, onBack: () -> Unit, onOpenReviews: () -> Unit) {
    val game = viewModel.game ?: return
    val position = viewModel.position ?: return
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        // The board takes the full width, except on a short screen: the players, the moves
        // and the actions keep their room. What does not fit scrolls.
        val boardSize = min(maxWidth - 32.dp, maxHeight - 380.dp).coerceAtLeast(200.dp)
        val scroll = rememberScrollState()
        val panelShown = game.isOver || viewModel.confirmingResign || game.drawOfferedByOpponent
        LaunchedEffect(panelShown) {
            if (panelShown) {
                withFrameNanos { }
                scroll.animateScrollTo(scroll.maxValue)
            }
        }
        Column(Modifier.fillMaxSize().testTag("online-game")) {
            GameTopBar(game, onBack)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll),
            ) {
                val top = viewModel.orientation.opposite
                PlayerRow(game, top, viewModel.nowMs, Modifier.padding(top = 8.dp, bottom = 8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ChessBoard(
                        position = position,
                        orientation = viewModel.orientation,
                        lastMove = viewModel.lastMove,
                        movableSide = if (viewModel.canMove) game.me else null,
                        onMove = viewModel::play,
                        modifier = Modifier.size(boardSize),
                    )
                }
                PlayerRow(game, top.opposite, viewModel.nowMs, Modifier.padding(top = 8.dp))
                OnlineMoveList(game)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when {
                        game.isOver -> EndPanel(game, viewModel, onBack, onOpenReviews)
                        viewModel.confirmingResign -> ResignPanel(viewModel)
                        game.drawOfferedByOpponent -> DrawOfferPanel(viewModel)
                        else -> StatusLines(game, viewModel)
                    }
                }
            }
            if (game.isOver) {
                Spacer(Modifier.navigationBarsPadding())
            } else {
                ActionBar(game, viewModel)
            }
        }
    }
}

@Composable
private fun GameTopBar(game: OnlineGame, onBack: () -> Unit) {
    val clock = game.full.timeControl
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
        IconBadge(OnlineIcons.Globe, tint = Color.White, background = Arcade.Cobalt)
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
                color = Arcade.CobaltLight,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlayerRow(game: OnlineGame, side: Side, nowMs: Long, modifier: Modifier = Modifier) {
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
            Text(
                listOfNotNull(if (isMe) player.name else null, rating).joinToString(" · ").ifEmpty { " " },
                style = ArcadeType.Caption,
                color = Arcade.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
        running -> Arcade.Ink
        low -> Arcade.RedLight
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

@Composable
private fun OnlineMoveList(game: OnlineGame) {
    if (game.moves.isEmpty()) {
        MoveListHint(
            if (game.me == Side.WHITE) tr("You have White: you move first.", "Tu as les Blancs : à toi d'ouvrir.") else tr("You have Black.", "Tu as les Noirs."),
            minHeight = 40.dp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        return
    }
    val scroll = rememberScrollState()
    val notation = LocalLanguage.current.notation
    LaunchedEffect(game.moves.size) { scroll.animateScrollTo(scroll.maxValue) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .padding(horizontal = 16.dp)
            .horizontalScroll(scroll),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        game.moves.forEachIndexed { i, pm ->
            if (pm.side == Side.WHITE || i == 0) {
                Text(if (pm.side == Side.WHITE) "${pm.moveNumber}." else "${pm.moveNumber}…", style = ArcadeType.BodySmall, color = Arcade.Faint)
            }
            val text = pm.san(notation)
            if (i == game.moves.lastIndex) {
                Text(
                    text,
                    style = ArcadeType.BodySmall.copy(fontWeight = FontWeight.Bold),
                    color = Arcade.Text,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Arcade.Cobalt)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            } else {
                Text(text, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
            }
        }
    }
}

@Composable
private fun StatusLines(game: OnlineGame, viewModel: OnlineViewModel) {
    when {
        viewModel.pendingMove != null -> NoticeLine(tr("Move sent…", "Coup envoyé…"), Arcade.Muted)
        game.isMyTurn -> NoticeLine(tr("Your move", "À toi de jouer"), Arcade.GreenLight)
        else -> NoticeLine(tr("Your opponent is thinking…", "Ton adversaire réfléchit…"), Arcade.Muted)
    }
    if (game.drawOfferedByMe) NoticeLine(tr("Draw offered.", "Nulle proposée."), Arcade.Yellow)
    if (viewModel.opponentGone) NoticeLine(tr("Your opponent left the game.", "Ton adversaire a quitté la partie."), Arcade.Orange)
    viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedLight) }
}

@Composable
private fun ResignPanel(viewModel: OnlineViewModel) {
    Panel(accent = Arcade.Red) {
        Text(tr("Resign this game?", "Abandonner la partie ?"), style = ArcadeType.TitleSmall, color = Arcade.Text)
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
    Panel(accent = Arcade.Yellow) {
        Text(tr("Your opponent offers a draw", "Ton adversaire propose la nulle"), style = ArcadeType.TitleSmall, color = Arcade.Text)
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
        viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedLight) }
    }
}

@Composable
private fun EndPanel(game: OnlineGame, viewModel: OnlineViewModel, onBack: () -> Unit, onOpenReviews: () -> Unit) {
    val score = game.myScore
    val (title, accent) = when (score) {
        1.0 -> tr("Victory", "Victoire") to Arcade.Green
        0.0 -> tr("Defeat", "Défaite") to Arcade.Red
        0.5 -> tr("Draw", "Nulle") to Arcade.Yellow
        else -> tr("Game aborted", "Partie annulée") to Arcade.Line
    }
    Panel(accent = accent) {
        Text(title, style = ArcadeType.Title, color = Arcade.Text)
        endReason(game)?.let { Text(it, style = ArcadeType.BodySmall, color = Arcade.Muted) }
        val playedMoves = game.moves.count { it.side == game.me }
        val analysis = viewModel.analysis
        when {
            viewModel.analysing -> {
                Text(tr("The coach analyses your moves…", "Le coach analyse tes coups…"), style = ArcadeType.BodySmall, color = Arcade.TextSoft)
                ProgressBar(viewModel.analysisProgress)
            }
            analysis != null -> {
                val count = analysis.toReview
                Text(
                    when (count) {
                        0 -> tr("No mistakes. Clean game!", "Aucune erreur. Partie propre !")
                        1 -> tr("1 mistake sent to your reviews.", "1 erreur envoyée en révision.")
                        else -> tr("$count mistakes sent to your reviews.", "$count erreurs envoyées en révision.")
                    },
                    style = ArcadeType.Strong,
                    color = if (count == 0) Arcade.GreenLight else Arcade.CoralLight,
                )
                if (count > 0) ArcadeButton(tr("See my reviews", "Voir mes révisions"), onOpenReviews, icon = AppIcons.Review, modifier = Modifier.fillMaxWidth())
            }
            score != null && playedMoves > 0 ->
                ArcadeButton(tr("Find my mistakes", "Trouver mes erreurs"), viewModel::analyse, icon = AppIcons.Target, modifier = Modifier.fillMaxWidth())
        }
        viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedLight) }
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

@Composable
private fun ActionBar(game: OnlineGame, viewModel: OnlineViewModel) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Arcade.NavBackground)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = Arcade.NavLine)
        Row(Modifier.fillMaxWidth().height(72.dp)) {
            if (game.canAbort) {
                Action(tr("Abort", "Annuler"), AppIcons.Close, true, viewModel::abort, Modifier.weight(1f))
            } else {
                Action(tr("Draw", "Nulle"), OnlineIcons.Draw, !game.drawOfferedByMe, viewModel::offerDraw, Modifier.weight(1f))
            }
            Action(tr("Resign", "Abandon"), AppIcons.Flag, !game.canAbort, viewModel::askResign, Modifier.weight(1f))
            Action(tr("Flip", "Tourner"), AppIcons.Flip, true, viewModel::flip, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Action(label: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = if (enabled) Arcade.Muted else Arcade.Faint.copy(alpha = 0.6f)
    Column(
        modifier
            .fillMaxHeight()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, style = ArcadeType.Label.copy(fontSize = 13.sp), color = color, textAlign = TextAlign.Center)
    }
}
