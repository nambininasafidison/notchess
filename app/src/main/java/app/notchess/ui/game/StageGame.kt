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
import app.notchess.core.Side
import app.notchess.core.course.BossMatch
import app.notchess.core.course.Curriculum
import app.notchess.core.course.StageKind
import app.notchess.ui.art.WorldMedal
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Panel
import app.notchess.ui.components.appear
import app.notchess.ui.components.confetti
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * A journey game against Stockfish at [elo]: a world's [StageKind.GAME] stage (one win
 * clears it) or its [StageKind.BOSS] (a match, see [BossMatch]). [early]: a boss
 * challenged before its world is open, to skip ahead.
 */
data class StageGame(
    val stageId: String,
    val world: Int,
    val elo: Int,
    val kind: StageKind,
    val early: Boolean = false,
) {
    val isBoss: Boolean get() = kind == StageKind.BOSS
}

/** Where a journey game leaves the stage, once it is over. */
data class StageGameOutcome(
    /** The game was won. */
    val won: Boolean,
    /** The boss match after this game; null for a game stage. */
    val match: BossMatch?,
) {
    /** The stage is cleared by this game. */
    val cleared: Boolean get() = match?.isWon ?: won
}

/** Above the game's summary: what the game did for the stage. */
@Composable
internal fun StageGameResult(game: StageGame, outcome: StageGameOutcome) {
    val match = outcome.match
    Panel(Modifier.testTag("stage-result").appear().confetti(outcome.cleared, seed = 11)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (outcome.cleared) {
                WorldMedal(game.world, Modifier.size(84.dp))
            } else {
                Icon(
                    if (game.isBoss) AppIcons.Crown else AppIcons.Engine,
                    contentDescription = null,
                    tint = Arcade.CobaltLight,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                when {
                    !game.isBoss -> if (outcome.won) tr("Stage cleared!", "Étape validée !") else tr("Not yet", "Pas encore")
                    match == null || match.isWon -> tr("Boss beaten!", "Boss battu !")
                    match.isLost -> tr("The boss holds", "Le boss résiste")
                    else -> tr(
                        "Match: ${match.wins} of ${Curriculum.BOSS_WINS} wins",
                        "Match : ${match.wins} victoire${if (match.wins > 1) "s" else ""} sur ${Curriculum.BOSS_WINS}",
                    )
                },
                style = ArcadeType.Title,
                color = Arcade.Text,
                modifier = Modifier.testTag("stage-result-title"),
            )
        }
        val elo = formatNumber(game.elo)
        val next = game.world + 1
        Text(
            when {
                !game.isBoss && outcome.won -> tr("You beat Stockfish $elo. The boss is next.", "Tu as battu Stockfish $elo. Place au boss.")
                !game.isBoss -> tr("Beat Stockfish $elo once to clear this stage.", "Bats Stockfish $elo une fois pour valider l'étape.")
                match == null -> ""
                match.isLost -> tr(
                    "Stockfish $elo takes the match. A new match starts whenever you like.",
                    "Stockfish $elo remporte le match. Un nouveau match t'attend quand tu veux.",
                )
                !match.isWon -> {
                    val white = match.nextSide == Side.WHITE
                    tr(
                        "Game ${match.nextGame} of ${Curriculum.BOSS_GAMES} is next, with ${if (white) "White" else "Black"}.",
                        "Partie ${match.nextGame} sur ${Curriculum.BOSS_GAMES} ensuite, avec les ${if (white) "Blancs" else "Noirs"}.",
                    )
                }
                game.early -> tr("World ${game.world} is open: jump in.", "Le monde ${game.world} est ouvert : fonce.")
                next > Curriculum.worlds.size -> tr(
                    "Stockfish $elo beaten in a match. The whole journey is done.",
                    "Stockfish $elo battu en match. Tout le parcours est fait.",
                )
                else -> tr("World ${game.world} cleared. World $next is open.", "Monde ${game.world} validé. Le monde $next est ouvert.")
            },
            style = ArcadeType.Body,
            color = Arcade.TextSoft,
        )
    }
}
