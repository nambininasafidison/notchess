package app.notchess.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.online.Speed
import app.notchess.core.online.TimeControl
import app.notchess.data.AppServices
import app.notchess.data.LichessLogin
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * "Play online on Lichess": links the account if needed, then the lobby (time control,
 * rated or casual), the search for an opponent, and the game.
 */
@Composable
fun OnlineScreen(
    services: AppServices,
    onBack: () -> Unit,
    onOpenReviews: () -> Unit,
    viewModel: OnlineViewModel = viewModel { OnlineViewModel(services.lichess, services.accounts, services.imports, services.sounds) },
) {
    val linked = services.accounts.isLichessLinked
    DisposableEffect(linked) {
        if (linked) viewModel.onShown()
        onDispose { viewModel.onHidden() }
    }
    val stage = viewModel.stage
    val game = viewModel.game
    val state = when {
        game != null && stage == OnlineViewModel.Stage.PLAYING -> if (game.isOver) {
            "OVER:${game.state.status.key}:${game.myScore ?: "-"}"
        } else {
            val turn = when {
                viewModel.pendingMove != null -> "PENDING"
                game.isMyTurn -> "MY_TURN"
                else -> "THEIR_TURN"
            }
            "PLAYING:${game.state.moves.size}:$turn"
        }
        !linked -> "NOT_LINKED"
        else -> stage.name
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .testTag("online")
            .semantics { stateDescription = state },
    ) {
        when {
            game != null && stage == OnlineViewModel.Stage.PLAYING -> OnlineGameScreen(viewModel, onBack, onOpenReviews)
            !linked -> LinkPage(services.lichessLogin, viewModel, onBack)
            stage == OnlineViewModel.Stage.SEEKING -> WaitingPage(
                caption = tr("Looking for an opponent…", "Recherche d'un adversaire…"),
                detail = "${viewModel.timeControl.label} · ${ratedLabel(viewModel.rated)}",
                onCancel = viewModel::cancelSeek,
                username = services.accounts.lichessUsername,
                onBack = onBack,
            )
            stage == OnlineViewModel.Stage.CONNECTING -> WaitingPage(
                caption = tr("Game found!", "Partie trouvée !"),
                detail = viewModel.message?.localized(),
                onCancel = null,
                username = services.accounts.lichessUsername,
                onBack = onBack,
            )
            else -> LobbyPage(viewModel, services.accounts.lichessUsername, onBack)
        }
    }
}

@Composable
private fun PageColumn(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun PageHeader(subtitle: String?, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
        Column(Modifier.weight(1f)) {
            Text(tr("Play online", "Jouer en ligne"), style = ArcadeType.Headline, color = Arcade.Text)
            if (subtitle != null) {
                Text(subtitle, style = ArcadeType.Caption, color = Arcade.CobaltLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LinkPage(login: LichessLogin, viewModel: OnlineViewModel, onBack: () -> Unit) {
    PageColumn {
        PageHeader("Lichess", onBack)
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(OnlineIcons.Globe)
                Text(tr("Link your Lichess account", "Relie ton compte Lichess"), style = ArcadeType.TitleSmall, color = Arcade.Text, modifier = Modifier.weight(1f))
            }
            Text(
                tr(
                    "You sign in on lichess.org. Notchess never sees your password.",
                    "Tu te connectes sur lichess.org. Notchess ne voit jamais ton mot de passe.",
                ),
                style = ArcadeType.BodySmall,
                color = Arcade.Muted,
            )
            LinkControls(login, viewModel.message?.localized())
        }
    }
}

/** Link button, or where the link is at; shared with the settings. */
@Composable
fun LinkControls(login: LichessLogin, extraMessage: String? = null) {
    when (login.step) {
        LichessLogin.Step.LINKING -> LoadingEmblem(tr("Linking…", "Liaison…"), Modifier.fillMaxWidth(), size = 56.dp)
        LichessLogin.Step.BROWSER -> {
            NoticeLine(tr("Finish in your browser…", "Termine dans ton navigateur…"), Arcade.CobaltLight)
            ButtonPair(
                { QuietButton(tr("Cancel", "Annuler"), login::cancel, modifier = Modifier.fillMaxWidth()) },
                { QuietButton(tr("Open again", "Rouvrir"), login::start, modifier = Modifier.fillMaxWidth()) },
            )
        }
        LichessLogin.Step.IDLE -> {
            (login.error?.localized() ?: extraMessage)?.let { NoticeLine(it, Arcade.RedLight) }
            ArcadeButton(tr("Link Lichess", "Relier Lichess"), login::start, icon = OnlineIcons.Globe, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun LobbyPage(viewModel: OnlineViewModel, username: String?, onBack: () -> Unit) {
    PageColumn {
        PageHeader(lichessLine(username), onBack)
        Panel {
            Text(tr("Time control", "Cadence"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            for (row in TimeControl.BOARD_CHOICES.chunked(3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (choice in row) {
                        ChoiceTile(
                            title = choice.label,
                            detail = speedLabel(choice.speed),
                            selected = choice == viewModel.timeControl,
                            onClick = { viewModel.selectTimeControl(choice) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Keeps the tiles of a shorter row the same width.
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            Text(tr("Game", "Partie"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceTile(ratedLabel(true), viewModel.rated, { viewModel.selectRated(true) }, Modifier.weight(1f))
                ChoiceTile(ratedLabel(false), !viewModel.rated, { viewModel.selectRated(false) }, Modifier.weight(1f))
            }
            viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedLight) }
            ArcadeButton(tr("Find an opponent", "Trouver un adversaire"), viewModel::seek, icon = AppIcons.Play, modifier = Modifier.fillMaxWidth())
        }
        Text(
            tr("Fair play: no coach and no engine during the game.", "Fair-play : ni coach ni moteur pendant la partie."),
            style = ArcadeType.Caption,
            color = Arcade.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WaitingPage(caption: String, detail: String?, onCancel: (() -> Unit)?, username: String?, onBack: () -> Unit) {
    PageColumn {
        PageHeader(lichessLine(username), onBack)
        Panel {
            LoadingEmblem(caption, Modifier.fillMaxWidth().padding(vertical = 16.dp), size = 96.dp)
            if (detail != null) {
                Text(detail, style = ArcadeType.TitleSmall, color = Arcade.Text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (onCancel != null) QuietButton(tr("Cancel", "Annuler"), onCancel, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun lichessLine(username: String?): String = username?.let { "Lichess · $it" } ?: "Lichess"

@Composable
fun ratedLabel(rated: Boolean): String = if (rated) tr("Rated", "Classée") else tr("Casual", "Amicale")

@Composable
fun speedLabel(speed: Speed): String = when (speed) {
    Speed.BULLET -> "Bullet"
    Speed.BLITZ -> "Blitz"
    Speed.RAPID -> tr("Rapid", "Rapide")
    Speed.CLASSICAL -> tr("Classical", "Classique")
}
