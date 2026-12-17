package app.notchess.ui.online

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** "Play" tab: the card that opens online play on Lichess. */
@Composable
fun OnlineCard(onPlayOnline: () -> Unit) {
    Panel {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onPlayOnline),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(OnlineIcons.Globe)
            Column(Modifier.weight(1f)) {
                Text(tr("Play online on Lichess", "Jouer en ligne sur Lichess"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                Text(
                    tr("Real opponents. The coach stays quiet during the game.", "De vrais adversaires. Le coach se tait pendant la partie."),
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                )
            }
            Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Muted, modifier = Modifier.size(20.dp))
        }
    }
}

/** "Coach" tab: the entry to import games from chess.com or Lichess. */
@Composable
fun ImportGamesCard(onImport: () -> Unit) {
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(OnlineIcons.Import)
            Column(Modifier.weight(1f)) {
                Text(tr("Your games elsewhere", "Tes parties ailleurs"), style = ArcadeType.TitleSmall, color = Arcade.Text)
                Text(
                    tr("From chess.com or Lichess: the coach finds your mistakes.", "De chess.com ou Lichess : le coach trouve tes erreurs."),
                    style = ArcadeType.BodySmall,
                    color = Arcade.Muted,
                )
            }
        }
        QuietButton(tr("Import my games", "Importer mes parties"), onImport, icon = OnlineIcons.Import, modifier = Modifier.fillMaxWidth())
    }
}
