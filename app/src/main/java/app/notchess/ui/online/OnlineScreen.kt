package app.notchess.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.online.LichessPlay
import app.notchess.core.online.OnlineOpponent
import app.notchess.core.online.PlayWay
import app.notchess.core.online.Speed
import app.notchess.core.online.TimeControl
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.data.AppServices
import app.notchess.data.LichessLogin
import app.notchess.ui.PlatformResumeEffect
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.Scene
import app.notchess.ui.art.globeEmblem
import app.notchess.ui.art.rendezvous
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.LoadingEmblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.PanelPicture
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.SectionLabel
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.report.GameRow
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * "Play online on Lichess": links the account if needed, then the lobby (time control,
 * opponent, rated or casual), the search for an opponent or the challenge, and the game.
 * What Lichess keeps to itself opens on Lichess; those games come back to the history.
 */
@Composable
fun OnlineScreen(
    services: AppServices,
    onBack: () -> Unit,
    /** Opens the report of a finished game (its id in the history). */
    onOpenReport: (Long) -> Unit = {},
    viewModel: OnlineViewModel = viewModel {
        OnlineViewModel(services.lichess, services.accounts, services.sounds, history = services.history, browser = services.browser)
    },
) {
    val linked = services.accounts.isLichessLinked
    DisposableEffect(linked) {
        if (linked) viewModel.onShown()
        onDispose { viewModel.onHidden() }
    }
    PlatformResumeEffect(viewModel::onResumed)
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
            .testTag("online")
            .semantics { stateDescription = state },
    ) {
        when {
            game != null && stage == OnlineViewModel.Stage.PLAYING -> OnlineGameScreen(viewModel, onBack, onOpenReport)
            !linked -> LinkPage(services.lichessLogin, viewModel, onBack)
            stage == OnlineViewModel.Stage.SEEKING -> WaitingPage(
                caption = tr("Looking for an opponent…", "Recherche d'un adversaire…"),
                detail = "${viewModel.timeControl.label} · ${ratedLabel(viewModel.rated)}",
                onCancel = viewModel::cancelSeek,
                username = services.accounts.lichessUsername,
                onBack = onBack,
            )
            stage == OnlineViewModel.Stage.CHALLENGING -> WaitingPage(
                caption = tr("Waiting for ${viewModel.friend}…", "En attente de ${viewModel.friend}…"),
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
            else -> LobbyPage(
                viewModel,
                services.accounts.lichessUsername,
                recent = services.history.games.filter { it.kind == GameKind.ONLINE }.take(RECENT_SHOWN),
                onOpenReport = onOpenReport,
                onBack = onBack,
            )
        }
    }
}

/** The pages around the online games, [subtitle] saying whose account plays. */
@Composable
private fun OnlinePage(subtitle: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    ScenePage(Scene.ONLINE, title = tr("Play online", "Jouer en ligne"), subtitle = subtitle, onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) { content() }
    }
}

@Composable
private fun LinkPage(login: LichessLogin, viewModel: OnlineViewModel, onBack: () -> Unit) {
    OnlinePage("Lichess", onBack) {
        Panel {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Emblem(Scene.ONLINE.world, size = 48.dp) { globeEmblem() }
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
            NoticeLine(tr("Finish in your browser…", "Termine dans ton navigateur…"), Arcade.CobaltInk, icon = ActionIcon.GLOBE)
            ButtonPair(
                { QuietButton(tr("Cancel", "Annuler"), login::cancel, modifier = Modifier.fillMaxWidth()) },
                { QuietButton(tr("Open again", "Rouvrir"), login::start, modifier = Modifier.fillMaxWidth()) },
            )
        }
        LichessLogin.Step.IDLE -> {
            (login.error?.localized() ?: extraMessage)?.let { NoticeLine(it, Arcade.RedInk, icon = ActionIcon.WARNING) }
            ArcadeButton(tr("Link Lichess", "Relier Lichess"), login::start, icon = ActionIcon.GLOBE, modifier = Modifier.fillMaxWidth())
        }
    }
}

private const val RECENT_SHOWN = 3

@Composable
private fun LobbyPage(
    viewModel: OnlineViewModel,
    username: String?,
    recent: List<GameRecord>,
    onOpenReport: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val way = viewModel.way
    OnlinePage(lichessLine(username), onBack) {
        if (viewModel.broughtBack > 0) {
            val n = viewModel.broughtBack
            NoticeLine(
                tr(
                    if (n == 1) "1 game from Lichess added to your games." else "$n games from Lichess added to your games.",
                    if (n == 1) "1 partie de Lichess ajoutée à tes parties." else "$n parties de Lichess ajoutées à tes parties.",
                ),
                Arcade.GreenInk,
                icon = ActionIcon.IMPORT,
            )
        }
        Panel(Modifier.testTag("time-controls")) {
            SectionLabel(ActionIcon.RAPID, tr("Time control", "Cadence"))
            for ((speed, choices) in TimeControl.PRESETS) {
                SpeedLabel(speed)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (choice in choices) {
                        ChoiceTile(
                            title = choice.label,
                            selected = choice == viewModel.timeControl,
                            onClick = { viewModel.selectTimeControl(choice) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Keeps the tiles of a shorter row the same width.
                    repeat(4 - choices.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
        Panel {
            SectionLabel(ActionIcon.SWORDS, tr("Opponent", "Adversaire"))
            // One full-width row each: the names never get cut, even on a small phone.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (option in OnlineOpponent.entries) {
                    ChoiceTile(
                        title = when (option) {
                            OnlineOpponent.ANYONE -> tr("Anyone", "Au hasard")
                            OnlineOpponent.FRIEND -> tr("A friend", "Un ami")
                            OnlineOpponent.AI -> tr("Lichess AI", "IA Lichess")
                        },
                        detail = when (option) {
                            OnlineOpponent.ANYONE -> tr("A player found by Lichess", "Un joueur trouvé par Lichess")
                            OnlineOpponent.FRIEND -> tr("A challenge by their Lichess username", "Un défi par son nom Lichess")
                            OnlineOpponent.AI -> tr("Stockfish on Lichess, levels 1 to 8", "Stockfish sur Lichess, niveaux 1 à 8")
                        },
                        icon = when (option) {
                            OnlineOpponent.ANYONE -> ActionIcon.GLOBE
                            OnlineOpponent.FRIEND -> ActionIcon.FRIEND
                            OnlineOpponent.AI -> ActionIcon.ENGINE
                        },
                        selected = option == viewModel.opponent,
                        onClick = { viewModel.selectOpponent(option) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            when (viewModel.opponent) {
                OnlineOpponent.FRIEND -> UsernameField(
                    value = viewModel.friend,
                    onValueChange = viewModel::editFriend,
                    placeholder = tr("Your friend's Lichess username", "Nom Lichess de ton ami"),
                    onDone = viewModel::start,
                )
                OnlineOpponent.AI -> AiLevel(viewModel.aiLevel, viewModel::selectAiLevel)
                OnlineOpponent.ANYONE -> Unit
            }
            if (viewModel.opponent != OnlineOpponent.AI) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceTile(ratedLabel(true), viewModel.rated, { viewModel.selectRated(true) }, Modifier.weight(1f))
                    ChoiceTile(ratedLabel(false), !viewModel.rated, { viewModel.selectRated(false) }, Modifier.weight(1f))
                }
            }
            if (way == PlayWay.ON_LICHESS) {
                Text(
                    tr(
                        "By Lichess's rules, this game is played on Lichess itself. Once it's over, it comes back to your games here, ready for its report.",
                        "Selon les règles de Lichess, cette partie se joue sur Lichess même. Une fois finie, elle revient dans tes parties ici, prête pour son bilan.",
                    ),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    modifier = Modifier.testTag("on-lichess-note"),
                )
            }
            viewModel.message?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
            ArcadeButton(
                when (way) {
                    PlayWay.SEEK -> tr("Find an opponent", "Trouver un adversaire")
                    PlayWay.CHALLENGE -> tr("Send the challenge", "Envoyer le défi")
                    PlayWay.AI -> tr("Play the Lichess AI", "Jouer contre l'IA Lichess")
                    PlayWay.ON_LICHESS -> tr("Play on Lichess", "Jouer sur Lichess")
                },
                viewModel::start,
                icon = if (way == PlayWay.ON_LICHESS) ActionIcon.GLOBE else ActionIcon.PLAY,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (recent.isNotEmpty()) {
            val now = remember(recent) { System.currentTimeMillis() }
            Panel {
                SectionLabel(ActionIcon.REPORT, tr("Your last online games", "Tes dernières parties en ligne"))
                for (game in recent) GameRow(game, now, onOpenReport)
            }
        }
    }
}

/** The Lichess AI's level, 1 to 8. */
@Composable
private fun AiLevel(level: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Arcade.Surface2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LevelButton(ActionIcon.LESS, tr("Weaker", "Moins fort"), enabled = level > LichessPlay.AI_LEVELS.first) { onSelect(level - 1) }
        Text(
            tr("Level $level", "Niveau $level"),
            style = ArcadeType.Strong,
            color = Arcade.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).testTag("ai-level"),
        )
        LevelButton(ActionIcon.MORE, tr("Stronger", "Plus fort"), enabled = level < LichessPlay.AI_LEVELS.last) { onSelect(level + 1) }
    }
}

@Composable
private fun LevelButton(icon: ActionIcon, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        ActionPicture(icon, Modifier.size(22.dp), enabled = enabled)
    }
}

@Composable
private fun WaitingPage(caption: String, detail: String?, onCancel: (() -> Unit)?, username: String?, onBack: () -> Unit) {
    OnlinePage(lichessLine(username), onBack) {
        Panel {
            PanelPicture(Scene.ONLINE.world, 168.dp, { rendezvous() })
            Text(caption, style = ArcadeType.Title, color = Arcade.Text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (detail != null) {
                Text(detail, style = ArcadeType.Body, color = Arcade.TextSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (onCancel != null) QuietButton(tr("Cancel", "Annuler"), onCancel, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun lichessLine(username: String?): String = username?.let { "Lichess · $it" } ?: "Lichess"

@Composable
fun ratedLabel(rated: Boolean): String = if (rated) tr("Rated", "Classée") else tr("Casual", "Amicale")

/** The picture of a speed; without a clock, the endless band. */
fun speedIcon(speed: Speed?): ActionIcon = when (speed) {
    Speed.BULLET -> ActionIcon.BULLET
    Speed.BLITZ -> ActionIcon.BLITZ
    Speed.RAPID -> ActionIcon.RAPID
    Speed.CLASSICAL -> ActionIcon.CLASSICAL
    null -> ActionIcon.NO_CLOCK
}

/** A speed, over its time controls. */
@Composable
fun SpeedLabel(speed: Speed, color: Color = Arcade.Muted) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        ActionPicture(speedIcon(speed), Modifier.size(20.dp))
        Text(speedLabel(speed), style = ArcadeType.Caption, color = color)
    }
}

@Composable
fun speedLabel(speed: Speed): String = when (speed) {
    Speed.BULLET -> "Bullet"
    Speed.BLITZ -> "Blitz"
    Speed.RAPID -> tr("Rapid", "Rapide")
    Speed.CLASSICAL -> tr("Classical", "Classique")
}
