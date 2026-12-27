package app.notchess.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.notchess.core.Side
import app.notchess.core.course.BossMatch
import app.notchess.core.course.Curriculum
import app.notchess.core.course.StageKind
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.WorldMedal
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
                ActionPicture(if (game.isBoss) ActionIcon.CROWN else ActionIcon.ENGINE, Modifier.size(56.dp), moves = true)
            }
            Text(
                when {
                    !game.isBoss -> if (outcome.won) tr("Stage cleared!", "Étape validée !") else tr("Not yet", "Pas encore")
                    match == null || match.isWon -> tr("Boss beaten!", "Boss battu !")
                    else -> bossTally(match)
                },
                style = ArcadeType.Title,
                color = Arcade.Text,
                modifier = Modifier.testTag("stage-result-title"),
            )
        }
        if (match != null) BossGames(match)
        val elo = formatNumber(game.elo)
        val next = game.world + 1
        Text(
            when {
                !game.isBoss && outcome.won -> tr("You beat Stockfish $elo. The boss is next.", "Tu as battu Stockfish $elo. Place au boss.")
                !game.isBoss -> tr("Beat Stockfish $elo once to clear this stage.", "Bats Stockfish $elo une fois pour valider l'étape.")
                match == null -> ""
                !match.isWon -> {
                    val white = match.nextSide == Side.WHITE
                    tr(
                        "Win ${Curriculum.BOSS_WINS} of your last ${Curriculum.BOSS_GAMES} games to beat Stockfish $elo. Next game with ${if (white) "White" else "Black"}.",
                        "Gagne ${Curriculum.BOSS_WINS} de tes ${Curriculum.BOSS_GAMES} dernières parties pour battre Stockfish $elo. La prochaine se joue avec les ${if (white) "Blancs" else "Noirs"}.",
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

/** The wins that count against a boss, out of those that beat it. */
@Composable
internal fun bossTally(match: BossMatch): String =
    tr("Wins: ${match.wins} of ${Curriculum.BOSS_WINS}", "Victoires : ${match.wins} sur ${Curriculum.BOSS_WINS}")

/** The last games against a boss, oldest first: a tick for a win, a cross otherwise, then the places still free. */
@Composable
internal fun BossGames(match: BossMatch, modifier: Modifier = Modifier) {
    val tally = bossTally(match)
    Row(
        modifier.testTag("boss-games").clearAndSetSemantics { contentDescription = tally },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (i in 0 until Curriculum.BOSS_GAMES) {
            val won = match.recent.getOrNull(i)
            val color = when (won) {
                true -> Arcade.Green.copy(alpha = 0.2f)
                false -> Arcade.Red.copy(alpha = 0.16f)
                null -> Arcade.Surface2
            }
            Box(Modifier.size(34.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                if (won != null) {
                    ActionPicture(if (won) ActionIcon.CHECK else ActionIcon.ABORT, Modifier.size(18.dp), moves = i == match.recent.lastIndex)
                }
            }
        }
    }
}
