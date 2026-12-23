package app.notchess.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.Scene
import app.notchess.ui.components.Panel
import app.notchess.ui.components.RisingKing
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.SectionLabel
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Credits, licenses and privacy; [updates] when this build looks for its own. */
@Composable
fun AboutScreen(version: String, onBack: () -> Unit, updates: Boolean = false) {
    ScenePage(Scene.ABOUT, title = tr("About", "À propos"), onBack = onBack) { Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.padding(vertical = 8.dp).align(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally) {
            RisingKing(Modifier.size(84.dp), animated = false)
            Text("Notchess", style = ArcadeType.Title, color = Arcade.Text)
            Text(tr("Version $version", "Version $version"), style = ArcadeType.Caption, color = Arcade.Muted)
        }
        Section(
            ActionIcon.LOCK,
            tr("Privacy", "Confidentialité"),
            tr(
                "No account, no ads, no tracking. Your games, ratings and settings stay on this phone. " +
                    "The app only goes online when you import your games from chess.com or Lichess, " +
                    "or play on Lichess: then it talks to those sites directly." +
                    if (updates) " Once a day, it also asks GitHub for its latest version, without sending anything about you." else "",
                "Pas de compte, pas de pub, pas de pistage. Tes parties, ton classement et tes réglages restent sur ce téléphone. " +
                    "L'app ne se connecte que si tu importes tes parties depuis chess.com ou Lichess, " +
                    "ou si tu joues sur Lichess : elle parle alors directement à ces sites." +
                    if (updates) " Une fois par jour, elle demande aussi à GitHub sa dernière version, sans rien envoyer sur toi." else "",
            ),
        )
        Section(
            ActionIcon.ABOUT,
            tr("Free software", "Logiciel libre"),
            tr(
                "Notchess is free software under the GNU GPL v3. Source code: github.com/nambininasafidison/notchess",
                "Notchess est un logiciel libre sous GNU GPL v3. Code source : github.com/nambininasafidison/notchess",
            ),
        )
        Section(
            ActionIcon.VICTORY,
            tr("Credits", "Crédits"),
            listOf(
                "Stockfish 19 — The Stockfish developers (GPL v3)",
                tr("Tactics puzzles — Lichess.org database (CC0)", "Puzzles tactiques — base Lichess.org (CC0)"),
                tr("Pieces \"cburnett\" — Colin M.L. Burnett (CC BY-SA 3.0)", "Pièces « cburnett » — Colin M.L. Burnett (CC BY-SA 3.0)"),
                tr("Inter and Unbounded fonts (SIL Open Font License)", "Polices Inter et Unbounded (SIL Open Font License)"),
            ).joinToString("\n"),
        )
    } }
}

@Composable
private fun Section(icon: ActionIcon, title: String, body: String) {
    Panel {
        SectionLabel(icon, title)
        Text(body, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
    }
}
