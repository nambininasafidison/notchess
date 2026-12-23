package app.notchess.ui.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.notchess.core.course.Curriculum
import app.notchess.core.review.GameRecord
import app.notchess.ui.PlayerProfile
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.Scene
import app.notchess.ui.components.AnimatedNumber
import app.notchess.ui.components.Appear
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.SectionLabel
import app.notchess.ui.components.appear
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.journey.cast
import app.notchess.ui.online.ImportGamesCard
import app.notchess.ui.report.RecentGames
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** "Coach" tab: where the player stands, and what comes next. */
@Composable
fun CoachScreen(
    profile: PlayerProfile,
    onOpenJourney: () -> Unit,
    onOpenSettings: () -> Unit,
    /** The last finished games, newest first. */
    recentGames: List<GameRecord> = emptyList(),
    /** Opens a game's report. */
    onOpenGame: (Long) -> Unit = {},
    onShowAllGames: () -> Unit = {},
    onImportGames: (() -> Unit)? = null,
) {
    val total = Curriculum.allStages.size
    val done = profile.progress.completed.size
    val next = profile.progress.currentStage
    ScenePage(
        Scene.COACH,
        title = tr("Your coach", "Ton coach"),
        cast = profile.cast,
        action = { RoundIconButton(ActionIcon.SETTINGS, tr("Settings", "Réglages"), onOpenSettings) },
    ) { Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Panel(Modifier.appear(1)) {
            SectionLabel(ActionIcon.VICTORY, tr("Rating", "Classement"))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedNumber(profile.elo, style = ArcadeType.Display, color = Arcade.Text)
                Text(
                    if (profile.isProvisional) tr("provisional", "provisoire") else "Elo",
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }

        Row(Modifier.appear(2), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(ActionIcon.SWORDS, tr("Games", "Parties"), formatNumber(profile.gamesPlayed), Arcade.Text, Modifier.weight(1f))
            val percent = tr("%", "\u00A0%")
            val accuracy = profile.averageAccuracy?.let { "${kotlin.math.round(it).toInt()}$percent" } ?: "—"
            Stat(ActionIcon.TARGET, tr("Accuracy", "Précision"), accuracy, Arcade.GreenInk, Modifier.weight(1f))
            Stat(ActionIcon.REVIEW, tr("To review", "À réviser"), formatNumber(profile.reviewsDue), Arcade.CoralInk, Modifier.weight(1f))
        }

        Appear(3) { RecentGames(recentGames, onOpenGame, onShowAllGames) }

        Panel(Modifier.appear(4)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(ActionIcon.JOURNEY, tr("Journey", "Parcours"))
                Text(tr("$done / $total stages", "$done / $total étapes"), style = ArcadeType.Caption, color = Arcade.Muted)
            }
            ProgressBar(done.toFloat() / total)
            if (next != null) {
                Text(tr("Next stage", "Prochaine étape"), style = ArcadeType.Caption, color = Arcade.Muted)
                Text(next.title(LocalLanguage.current), style = ArcadeType.TitleSmall, color = Arcade.Text)
            }
            ArcadeButton(tr("See the journey", "Voir le parcours"), onOpenJourney, icon = ActionIcon.JOURNEY, modifier = Modifier.fillMaxWidth())
        }

        if (onImportGames != null) Appear(5) { ImportGamesCard(onImportGames) }
    } }
}

@Composable
private fun Stat(icon: ActionIcon, label: String, value: String, color: Color, modifier: Modifier) {
    Panel(modifier) {
        ActionPicture(icon, Modifier.size(34.dp), moves = true)
        Text(value, style = ArcadeType.Title, color = color)
        Text(label, style = ArcadeType.Caption, color = Arcade.Muted)
    }
}
