package app.notchess.ui.report

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.notchess.core.review.GameRecord
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlin.math.roundToInt

/** The last games, newest first; a tap opens the report. Nothing while there is none. */
@Composable
fun RecentGames(games: List<GameRecord>, onOpen: (Long) -> Unit) {
    if (games.isEmpty()) return
    var all by rememberSaveable { mutableStateOf(false) }
    val now = remember(games) { System.currentTimeMillis() }
    Panel(Modifier.testTag("recent-games")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Recent games", "Dernières parties"), style = ArcadeType.Label, color = Arcade.CobaltLight, modifier = Modifier.weight(1f))
            Text(formatNumber(games.size), style = ArcadeType.Caption, color = Arcade.Muted)
        }
        for (game in if (all) games else games.take(SHOWN)) GameRow(game, now, onOpen)
        if (games.size > SHOWN) {
            QuietButton(
                if (all) tr("Show less", "Moins") else tr("Show all", "Tout voir"),
                onClick = { all = !all },
                modifier = Modifier.fillMaxWidth(),
                height = 40.dp,
            )
        }
    }
}

private const val SHOWN = 5

@Composable
private fun GameRow(game: GameRecord, now: Long, onOpen: (Long) -> Unit) {
    val (letter, color) = when (game.playerScore) {
        1.0 -> tr("W", "V") to Arcade.Green
        0.0 -> tr("L", "D") to Arcade.Red
        else -> tr("D", "N") to Arcade.Cobalt
    }
    val result = when (game.playerScore) {
        1.0 -> tr("Victory", "Victoire")
        0.0 -> tr("Defeat", "Défaite")
        else -> tr("Draw", "Nulle")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClickLabel = tr("Game report", "Bilan de la partie")) { onOpen(game.id) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(letter, style = ArcadeType.Number, color = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text(
                "$result · Stockfish ${formatNumber(game.opponentElo)}",
                style = ArcadeType.Strong,
                color = Arcade.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val accuracy = game.accuracy?.let {
                val n = it.roundToInt()
                " · " + tr("$n% accuracy", "précision $n\u00A0%")
            }.orEmpty()
            Text(shortDate(game.finishedAt, now) + accuracy, style = ArcadeType.Caption, color = Arcade.Muted, maxLines = 1)
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Faint, modifier = Modifier.size(18.dp))
    }
}
