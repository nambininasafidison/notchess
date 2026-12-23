package app.notchess.ui.report

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.ui.art.ArtPiece
import app.notchess.ui.art.Scene
import app.notchess.ui.art.pieceEmblem
import app.notchess.ui.components.Emblem
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ScenePage
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** The groups the list of games can be narrowed to. */
private enum class GameFilter(val kinds: Set<GameKind>?) {
    ALL(null),
    STOCKFISH(setOf(GameKind.STOCKFISH, GameKind.JOURNEY, GameKind.LESSON)),
    ONLINE(setOf(GameKind.ONLINE, GameKind.IMPORTED)),
    FREE_BOARD(setOf(GameKind.FREE_BOARD)),
}

/**
 * Every game kept, newest first, from all the places they were played; a tap opens the
 * report, whose analysis is made then if the game has none at hand.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamesScreen(games: List<GameRecord>, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    var filter by rememberSaveable { mutableStateOf(GameFilter.ALL) }
    val now = remember(games) { System.currentTimeMillis() }
    val shown = remember(games, filter) { filter.kinds?.let { kinds -> games.filter { it.kind in kinds } } ?: games }
    ScenePage(
        Scene.GAMES,
        title = tr("Games", "Parties"),
        subtitle = tr("${formatNumber(games.size)} games played", "${formatNumber(games.size)} parties jouées"),
        modifier = Modifier.testTag("games"),
        onBack = onBack,
    ) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (option in GameFilter.entries) {
                val label = when (option) {
                    GameFilter.ALL -> tr("All", "Toutes")
                    GameFilter.STOCKFISH -> "Stockfish"
                    GameFilter.ONLINE -> tr("Online", "En ligne")
                    GameFilter.FREE_BOARD -> tr("Free board", "Libre")
                }
                FilterChip(label, option == filter) { filter = option }
            }
        }
        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.TopCenter) {
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Emblem(Scene.GAMES.world) { pieceEmblem(ArtPiece.KNIGHT) }
                        Text(tr("No game here yet.", "Aucune partie ici pour l'instant."), style = ArcadeType.Strong, color = Arcade.Text, modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(shown, key = { it.id }) { game ->
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Arcade.Surface).padding(horizontal = 12.dp, vertical = 4.dp)) { GameRow(game, now, onOpen) }
                }
            }
        }
        Box(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Arcade.Cobalt else Arcade.Surface)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = ArcadeType.Label, color = if (selected) Arcade.OnCobalt else Arcade.TextSoft, maxLines = 1)
    }
}
