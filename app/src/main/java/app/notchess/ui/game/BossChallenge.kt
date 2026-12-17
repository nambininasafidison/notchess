package app.notchess.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.notchess.core.course.Curriculum
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Panel
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * A world's boss: a real game against Stockfish at the world's strength; a win clears
 * the stage. [early]: challenged before its world is open, to skip ahead.
 */
data class BossChallenge(val stageId: String, val world: Int, val elo: Int, val early: Boolean = false)

/** Above the game's summary: the boss beaten (the next world opens) or still standing. */
@Composable
internal fun BossResult(boss: BossChallenge, beaten: Boolean) {
    Panel(Modifier.testTag("boss-result"), accent = if (beaten) Arcade.Yellow else Arcade.Cobalt) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(AppIcons.Crown, contentDescription = null, tint = if (beaten) Arcade.Yellow else Arcade.CobaltLight, modifier = Modifier.size(24.dp))
            Text(
                if (beaten) tr("Boss beaten!", "Boss battu !") else tr("The boss holds", "Le boss résiste"),
                style = ArcadeType.Title,
                color = Arcade.Text,
            )
        }
        val elo = formatNumber(boss.elo)
        val next = boss.world + 1
        Text(
            when {
                !beaten -> tr("Stockfish $elo is still standing. Try again whenever you like.", "Stockfish $elo tient bon. Retente quand tu veux.")
                boss.early -> tr("World ${boss.world} is open: jump in.", "Le monde ${boss.world} est ouvert : fonce.")
                next > Curriculum.worlds.size -> tr("The whole journey is done. Bravo!", "Tout le parcours est fait. Bravo !")
                else -> tr("World ${boss.world} cleared. World $next is open.", "Monde ${boss.world} validé. Le monde $next est ouvert.")
            },
            style = ArcadeType.Body,
            color = Arcade.TextSoft,
        )
    }
}
