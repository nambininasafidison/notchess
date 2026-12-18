package app.notchess.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.notchess.core.Language
import app.notchess.core.course.History
import app.notchess.ui.PlayerProfile
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeSurface
import app.notchess.ui.components.Chip
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * The History section: the world champions in order, each with their years, what they
 * brought to chess and the game of their chapter. A chapter opens on the board.
 */
@Composable
fun HistoryScreen(profile: PlayerProfile, onBack: () -> Unit, onOpen: (History.Champion) -> Unit) {
    val champions = History.champions
    val next = History.nextToRead(profile.historyDone)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = next?.let { champions.indexOf(it) }?.coerceAtLeast(0) ?: 0)
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .testTag("history"),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
            Column(Modifier.weight(1f)) {
                Text(tr("History", "Histoire"), style = ArcadeType.Headline, color = Arcade.Text)
                val count = champions.size
                Text(
                    tr("The $count world champions, one game each", "Les $count champions du monde, une partie chacun"),
                    style = ArcadeType.Caption,
                    color = Arcade.Muted,
                )
            }
            val done = champions.count { it.id in profile.historyDone }
            if (done > 0) Chip("$done/${champions.size}", color = Arcade.Surface, contentColor = Arcade.Text)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(champions, key = { it.id }) { champion ->
                ChampionCard(
                    champion = champion,
                    done = champion.id in profile.historyDone,
                    isNext = champion == next,
                    onClick = { onOpen(champion) },
                )
            }
        }
        Box(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun ChampionCard(champion: History.Champion, done: Boolean, isNext: Boolean, onClick: () -> Unit) {
    val language = LocalLanguage.current
    val name = champion.name.get(language)
    ArcadeSurface(
        onClick = onClick,
        color = if (isNext) Arcade.Cobalt else Arcade.Surface,
        shadow = if (isNext) Arcade.CobaltShadow else Arcade.LockedShadow,
        shape = RoundedCornerShape(22.dp),
        depth = 4.dp,
        contentDescription = "${championLabel(champion.number)}: $name",
        modifier = Modifier.testTag("champion-${champion.number}"),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            done -> Arcade.Coral
                            isNext -> Arcade.CobaltShadow
                            else -> Arcade.Surface2
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (done) {
                    Icon(AppIcons.Check, contentDescription = null, tint = Arcade.OnCoral, modifier = Modifier.size(20.dp))
                } else {
                    Text(champion.number.toString(), style = ArcadeType.Number, color = Arcade.Text)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    // A word joiner on each side of a dash: a reign wraps after its comma, never inside "1927–1935".
                    "${championLabel(champion.number)} · ${champion.reign.replace("–", "\u2060–\u2060")}",
                    style = ArcadeType.Label,
                    color = if (isNext) Arcade.CobaltTint else Arcade.CobaltLight,
                )
                Text(name, style = ArcadeType.Title, color = Arcade.Text)
                Text(champion.idea.get(language), style = ArcadeType.BodySmall, color = if (isNext) Arcade.CobaltTint else Arcade.TextSoft)
                Row(
                    Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        AppIcons.Board,
                        contentDescription = null,
                        tint = if (isNext) Arcade.CobaltTint else Arcade.Muted,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(champion.game.get(language), style = ArcadeType.Caption, color = if (isNext) Arcade.CobaltTint else Arcade.Muted)
                }
            }
        }
    }
}

/** "5th world champion" / "5e champion du monde". */
@Composable
internal fun championLabel(number: Int): String = when (LocalLanguage.current) {
    Language.ENGLISH -> "${englishOrdinal(number)} world champion"
    Language.FRENCH -> "${if (number == 1) "1er" else "${number}e"} champion du monde"
}

private fun englishOrdinal(n: Int): String {
    val suffix = when {
        n % 100 in 11..13 -> "th"
        n % 10 == 1 -> "st"
        n % 10 == 2 -> "nd"
        n % 10 == 3 -> "rd"
        else -> "th"
    }
    return "$n$suffix"
}
