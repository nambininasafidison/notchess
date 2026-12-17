package app.notchess.ui.online

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.notchess.data.AccountsRepository
import app.notchess.data.LichessLogin
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Settings, "Accounts": the Lichess link and the chess.com username, and the import. */
@Composable
fun AccountsSection(accounts: AccountsRepository, login: LichessLogin, onOpenImport: () -> Unit) {
    val linked = accounts.lichessUsername.takeIf { accounts.isLichessLinked }
    Panel(Modifier.testTag("accounts").semantics { stateDescription = if (linked != null) "LINKED:$linked" else "NOT_LINKED" }) {
        Text(tr("Accounts", "Comptes"), style = ArcadeType.Label, color = Arcade.CobaltLight)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Lichess", style = ArcadeType.Strong, color = Arcade.Text)
                Text(
                    if (linked != null) tr("Linked: $linked", "Relié : $linked") else tr("To play online and import your games.", "Pour jouer en ligne et importer tes parties."),
                    style = ArcadeType.Caption,
                    color = if (linked != null) Arcade.GreenLight else Arcade.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (linked != null) QuietButton(tr("Unlink", "Délier"), login::unlink, height = 40.dp)
        }
        if (linked == null) LinkControls(login)
        HorizontalDivider(thickness = 1.dp, color = Arcade.Line)
        Text("Chess.com", style = ArcadeType.Strong, color = Arcade.Text)
        UsernameField(
            value = accounts.chessComUsername,
            onValueChange = accounts::saveChessComUsername,
            placeholder = tr("Your chess.com username", "Ton pseudo chess.com"),
        )
        QuietButton(tr("Import my games", "Importer mes parties"), onOpenImport, icon = OnlineIcons.Import, modifier = Modifier.fillMaxWidth())
    }
}
