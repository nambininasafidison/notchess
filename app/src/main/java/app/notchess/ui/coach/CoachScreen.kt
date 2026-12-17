package app.notchess.ui.coach

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.report.RecentGames
import app.notchess.ui.online.ImportGamesCard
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
    onImportGames: (() -> Unit)? = null,
) {
    val total = Curriculum.allStages.size
    val done = profile.progress.completed.size
    val next = profile.progress.currentStage
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Your coach", "Ton coach"), style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.weight(1f))
            RoundIconButton(AppIcons.Settings, tr("Settings", "Réglages"), onOpenSettings)
        }

        Panel {
            Text(tr("Rating", "Classement"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(formatNumber(profile.elo), style = ArcadeType.Display, color = Arcade.Text)
                Text(
                    if (profile.isProvisional) tr("provisional", "provisoire") else "Elo",
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                if (profile.isProvisional) {
                    val left = PlayerProfile.PROVISIONAL_GAMES - profile.ratedGames
                    if (left == 1) {
                        tr(
                            "1 more rated game against Stockfish to pin down your real level.",
                            "Encore 1 partie classée contre Stockfish pour fixer ton vrai niveau.",
                        )
                    } else {
                        tr(
                            "$left more rated games against Stockfish to pin down your real level.",
                            "Encore $left parties classées contre Stockfish pour fixer ton vrai niveau.",
                        )
                    }
                } else {
                    tr(
                        "Updated after every rated game (no hints, no takebacks).",
                        "Mis à jour après chaque partie classée (sans indice ni coup rejoué).",
                    )
                },
                style = ArcadeType.BodySmall,
                color = Arcade.Muted,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(tr("Games", "Parties"), formatNumber(profile.gamesPlayed), Arcade.Text, Modifier.weight(1f))
            val percent = tr("%", "\u00A0%")
            val accuracy = profile.averageAccuracy?.let { "${kotlin.math.round(it).toInt()}$percent" } ?: "—"
            Stat(tr("Accuracy", "Précision"), accuracy, Arcade.GreenLight, Modifier.weight(1f))
            Stat(tr("To review", "À réviser"), formatNumber(profile.reviewsDue), Arcade.CoralLight, Modifier.weight(1f))
        }

        RecentGames(recentGames, onOpenGame)

        Panel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("Journey", "Parcours"), style = ArcadeType.Label, color = Arcade.CobaltLight)
                Text(tr("$done / $total stages", "$done / $total étapes"), style = ArcadeType.Caption, color = Arcade.Muted)
            }
            ProgressBar(done.toFloat() / total)
            if (next != null) {
                Text(tr("Next stage", "Prochaine étape"), style = ArcadeType.Caption, color = Arcade.Muted)
                Text(next.title(LocalLanguage.current), style = ArcadeType.TitleSmall, color = Arcade.Text)
            }
            ArcadeButton(tr("See the journey", "Voir le parcours"), onOpenJourney, icon = AppIcons.Map, modifier = Modifier.fillMaxWidth())
        }

        if (onImportGames != null) ImportGamesCard(onImportGames)
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Panel(modifier) {
        Text(value, style = ArcadeType.Title, color = color)
        Text(label, style = ArcadeType.Caption, color = Arcade.Muted)
    }
}
