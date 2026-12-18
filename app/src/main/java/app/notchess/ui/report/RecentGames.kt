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
import androidx.compose.runtime.remember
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

/** The last games, newest first; a tap opens the report, "Show all" the whole list. Nothing while there is none. */
@Composable
fun RecentGames(games: List<GameRecord>, onOpen: (Long) -> Unit, onShowAll: () -> Unit = {}) {
    if (games.isEmpty()) return
    val now = remember(games) { System.currentTimeMillis() }
    Panel(Modifier.testTag("recent-games")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Recent games", "Dernières parties"), style = ArcadeType.Label, color = Arcade.CobaltLight, modifier = Modifier.weight(1f))
            Text(formatNumber(games.size), style = ArcadeType.Caption, color = Arcade.Muted)
        }
        for (game in games.take(SHOWN)) GameRow(game, now, onOpen)
        if (games.size > SHOWN) {
            QuietButton(
                tr("Show all", "Tout voir"),
                onClick = onShowAll,
                modifier = Modifier.fillMaxWidth(),
                height = 40.dp,
            )
        }
    }
}

private const val SHOWN = 5

/** One game of a list: its result, where it was played, when, its clock and accuracy. */
@Composable
internal fun GameRow(game: GameRecord, now: Long, onOpen: (Long) -> Unit) {
    val (mark, color) = resultMark(game)
    val (result, _) = resultText(game)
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
            Text(mark, style = ArcadeType.Number, color = Color.White, maxLines = 1)
        }
        Column(Modifier.weight(1f)) {
            Text(
                "$result · ${gameSource(game)}",
                style = ArcadeType.Strong,
                color = Arcade.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val accuracy = game.accuracy?.takeIf { !game.bothSidesMine }?.let {
                val n = it.roundToInt()
                tr("$n% accuracy", "précision $n\u00A0%")
            }
            Text(
                listOfNotNull(shortDate(game.finishedAt, now), clockLabel(game), accuracy).joinToString(" · "),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Faint, modifier = Modifier.size(18.dp))
    }
}
