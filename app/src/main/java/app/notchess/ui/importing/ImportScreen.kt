package app.notchess.ui.importing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.notchess.core.online.GameSource
import app.notchess.data.AppServices
import app.notchess.data.ImportSummary
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.Scene
import app.notchess.ui.art.inspection
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.MomentHeader
import app.notchess.ui.components.Panel
import app.notchess.ui.components.PanelPicture
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.SectionLabel
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.localized
import app.notchess.ui.i18n.tr
import app.notchess.ui.online.ButtonPair
import app.notchess.ui.online.ChoiceTile
import app.notchess.ui.online.NoticeLine
import app.notchess.ui.online.UsernameField
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Import of the player's games from chess.com or Lichess: their mistakes become reviews. */
@Composable
fun ImportScreen(
    services: AppServices,
    onBack: () -> Unit,
    onOpenReviews: () -> Unit,
    viewModel: ImportViewModel = viewModel { ImportViewModel(services.imports, services.accounts, services.sounds) },
) {
    LaunchedEffect(Unit) { viewModel.onShown() }
    val stage = viewModel.stage
    ScenePage(
        Scene.IMPORT,
        title = tr("Import games", "Import de parties"),
        subtitle = tr("Your mistakes become reviews.", "Tes erreurs deviennent des révisions."),
        onBack = onBack,
    ) { Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
            .testTag("import")
            .semantics { stateDescription = importState(viewModel) },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (stage) {
            ImportViewModel.Stage.FETCHING -> Panel {
                PanelPicture(Scene.IMPORT.world, 150.dp, { inspection() })
                Text(
                    tr("Fetching your games…", "Je récupère tes parties…"),
                    style = ArcadeType.Title,
                    color = Arcade.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                QuietButton(tr("Cancel", "Annuler"), viewModel::stop, modifier = Modifier.fillMaxWidth())
            }
            ImportViewModel.Stage.ANALYSING -> AnalysingPanel(viewModel)
            ImportViewModel.Stage.DONE -> ResultPanel(viewModel, onOpenReviews, onBack)
            else -> FormPanel(viewModel)
        }
    } }
}

private fun importState(viewModel: ImportViewModel): String = when (viewModel.stage) {
    ImportViewModel.Stage.ANALYSING -> "ANALYSING:${(viewModel.progress?.game ?: 0) + 1}/${viewModel.progress?.games ?: 0}"
    ImportViewModel.Stage.DONE -> "DONE:${viewModel.summary.games}:${viewModel.summary.toReview}"
    else -> viewModel.stage.name
}

@Composable
private fun FormPanel(viewModel: ImportViewModel) {
    Panel {
        SectionLabel(ActionIcon.IMPORT, tr("From", "Depuis"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (source in listOf(GameSource.LICHESS, GameSource.CHESS_COM)) {
                ChoiceTile(source.displayName, viewModel.source == source, { viewModel.selectSource(source) }, Modifier.weight(1f))
            }
        }
        SectionLabel(ActionIcon.FRIEND, tr("Username", "Nom d'utilisateur"))
        UsernameField(
            value = viewModel.username,
            onValueChange = viewModel::editUsername,
            placeholder = if (viewModel.source == GameSource.CHESS_COM) {
                tr("Your chess.com username", "Ton pseudo chess.com")
            } else {
                tr("Your Lichess username", "Ton pseudo Lichess")
            },
            onDone = viewModel::start,
        )
        viewModel.error?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
        ArcadeButton(
            tr("Import and analyse", "Importer et analyser"),
            onClick = viewModel::start,
            icon = ActionIcon.CONTINUE,
            enabled = viewModel.username.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            tr(
                "Your last 20 games.",
                "Tes 20 dernières parties.",
            ),
            style = ArcadeType.Caption,
            color = Arcade.Muted,
        )
    }
}

@Composable
private fun AnalysingPanel(viewModel: ImportViewModel) {
    val progress = viewModel.progress
    val games = progress?.games ?: 0
    val current = ((progress?.game ?: 0) + 1).coerceAtMost(games.coerceAtLeast(1))
    Panel {
        PanelPicture(Scene.IMPORT.world, 150.dp, { inspection() })
        Text(
            tr("Game ${formatNumber(current)} of ${formatNumber(games)}", "Partie ${formatNumber(current)} sur ${formatNumber(games)}"),
            style = ArcadeType.Title,
            color = Arcade.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        ProgressBar(progress?.fraction ?: 0f)
        Text(
            foundLine(viewModel.summary.toReview),
            style = ArcadeType.BodySmall,
            color = Arcade.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        QuietButton(tr("Stop", "Arrêter"), viewModel::stop, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ResultPanel(viewModel: ImportViewModel, onOpenReviews: () -> Unit, onBack: () -> Unit) {
    val summary = viewModel.summary
    Panel {
        if (summary.games == 0 && !viewModel.stopped) {
            MomentHeader(
                ActionIcon.ANALYSIS,
                if (viewModel.found == 0) {
                    tr("No recent games found.", "Aucune partie récente trouvée.")
                } else {
                    tr("No new games since your last import.", "Aucune nouvelle partie depuis ton dernier import.")
                },
            )
        } else {
            MomentHeader(
                if (summary.toReview > 0) ActionIcon.REVIEW else ActionIcon.VICTORY,
                resultLine(summary),
                if (viewModel.stopped) tr("Stopped. The games analysed are kept.", "Arrêté. Les parties analysées sont gardées.") else null,
            )
        }
        viewModel.error?.let { NoticeLine(it.localized(), Arcade.RedInk, icon = ActionIcon.WARNING) }
        if (summary.toReview > 0) {
            ArcadeButton(tr("See my reviews", "Voir mes révisions"), onOpenReviews, icon = ActionIcon.REVIEW, modifier = Modifier.fillMaxWidth())
        }
        ButtonPair(
            { QuietButton(tr("Import more", "Importer encore"), viewModel::onShown, modifier = Modifier.fillMaxWidth()) },
            { QuietButton(tr("Done", "Terminé"), onBack, modifier = Modifier.fillMaxWidth()) },
        )
    }
}

/** While the analysis runs: what it found so far. */
@Composable
private fun foundLine(found: Int): String = when (found) {
    0 -> tr("Looking for your mistakes…", "Je cherche tes erreurs…")
    1 -> tr("1 mistake found", "1 erreur trouvée")
    else -> tr("${formatNumber(found)} mistakes found", "${formatNumber(found)} erreurs trouvées")
}

/** "12 games, 9 mistakes to review". */
@Composable
private fun resultLine(summary: ImportSummary): String {
    val games = formatNumber(summary.games)
    val gamesText = if (summary.games == 1) tr("1 game", "1 partie") else tr("$games games", "$games parties")
    return "$gamesText, ${mistakesLine(summary)}"
}

@Composable
private fun mistakesLine(summary: ImportSummary): String {
    val count = formatNumber(summary.toReview)
    return when (summary.toReview) {
        0 -> tr("no mistakes to review", "aucune erreur à réviser")
        1 -> tr("1 mistake to review", "1 erreur à réviser")
        else -> tr("$count mistakes to review", "$count erreurs à réviser")
    }
}
