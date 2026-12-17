package app.chesscoach.ui.coach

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
import app.chesscoach.core.course.Curriculum
import app.chesscoach.ui.PlayerProfile
import app.chesscoach.ui.components.AppIcons
import app.chesscoach.ui.components.ArcadeButton
import app.chesscoach.ui.components.Panel
import app.chesscoach.ui.components.ProgressBar
import app.chesscoach.ui.components.formatNumber
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

/** "Coach" tab: where the player stands, and what comes next. */
@Composable
fun CoachScreen(profile: PlayerProfile, onOpenJourney: () -> Unit) {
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
        Text("Ton coach", style = ArcadeType.Headline, color = Arcade.Text, modifier = Modifier.padding(horizontal = 4.dp))

        Panel {
            Text("Classement", style = ArcadeType.Label, color = Arcade.CobaltLight)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(formatNumber(profile.elo), style = ArcadeType.Display, color = Arcade.Text)
                Text(
                    if (profile.isProvisional) "provisoire" else "Elo",
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                if (profile.isProvisional) {
                    val left = PlayerProfile.PROVISIONAL_GAMES - profile.ratedGames
                    if (left == 1) {
                        "Encore 1 partie classée contre Stockfish pour fixer ton vrai niveau."
                    } else {
                        "Encore $left parties classées contre Stockfish pour fixer ton vrai niveau."
                    }
                } else {
                    "Mis à jour après chaque partie classée (sans indice ni coup rejoué)."
                },
                style = ArcadeType.BodySmall,
                color = Arcade.Muted,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("Parties", formatNumber(profile.gamesPlayed), Arcade.Text, Modifier.weight(1f))
            val accuracy = profile.averageAccuracy?.let { "${kotlin.math.round(it).toInt()}\u00A0%" } ?: "—"
            Stat("Précision", accuracy, Arcade.GreenLight, Modifier.weight(1f))
            Stat("À réviser", formatNumber(profile.reviewsDue), Arcade.CoralLight, Modifier.weight(1f))
        }

        Panel {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Parcours", style = ArcadeType.Label, color = Arcade.CobaltLight)
                Text("$done / $total étapes", style = ArcadeType.Caption, color = Arcade.Muted)
            }
            ProgressBar(done.toFloat() / total)
            if (next != null) {
                Text("Prochaine étape", style = ArcadeType.Caption, color = Arcade.Muted)
                Text(next.title, style = ArcadeType.TitleSmall, color = Arcade.Text)
            }
            ArcadeButton("Voir le parcours", onOpenJourney, icon = AppIcons.Map, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier) {
    Panel(modifier) {
        Text(value, style = ArcadeType.Title, color = color)
        Text(label, style = ArcadeType.Caption, color = Arcade.Muted)
    }
}
