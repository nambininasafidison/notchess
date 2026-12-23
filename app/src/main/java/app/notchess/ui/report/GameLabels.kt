package app.notchess.ui.report

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.notchess.core.Outcome
import app.notchess.core.Side
import app.notchess.core.coach.EngineSettings
import app.notchess.core.review.GameKind
import app.notchess.core.review.GameRecord
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.tr
import app.notchess.ui.online.speedLabel
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.SideColors

/** Games against Stockfish, whose opponent is the engine at [GameRecord.opponentElo]. */
private val ENGINE_KINDS = setOf(GameKind.STOCKFISH, GameKind.JOURNEY, GameKind.LESSON)

/** Whether [side] was played by Stockfish in this game. */
fun isEngine(record: GameRecord, side: Side): Boolean = side != record.playerSide && record.kind in ENGINE_KINDS && !record.bothSidesMine

/** The name of [side]'s player, as the report and the game lists show it. */
@Composable
fun playerName(record: GameRecord, side: Side): String {
    val stored = if (side == Side.WHITE) record.whiteName else record.blackName
    return when {
        stored != null -> stored
        record.bothSidesMine -> if (side == Side.WHITE) tr("White", "Blancs") else tr("Black", "Noirs")
        side == record.playerSide -> tr("You", "Toi")
        record.kind in ENGINE_KINDS -> "Stockfish"
        else -> tr("Opponent", "Adversaire")
    }
}

/** [side]'s rating when known: the player's Elo, Stockfish's strength, a site's rating. */
@Composable
fun playerRating(record: GameRecord, side: Side): String? {
    val stored = if (side == Side.WHITE) record.whiteElo else record.blackElo
    val engine = isEngine(record, side)
    val elo = stored ?: record.opponentElo.takeIf { engine && it > 0 } ?: return null
    return if (engine && EngineSettings.isFullStrength(elo)) tr("full strength", "pleine puissance") else formatNumber(elo)
}

/** Where the game was played: "Stockfish 1,250", "Free board", "Lichess"… */
@Composable
fun gameSource(record: GameRecord): String = when (record.kind) {
    GameKind.STOCKFISH -> "Stockfish ${playerRating(record, record.playerSide.opposite).orEmpty()}".trim()
    GameKind.JOURNEY -> tr("Journey", "Parcours") + " · Stockfish ${playerRating(record, record.playerSide.opposite).orEmpty()}".trimEnd()
    GameKind.LESSON -> tr("Lesson", "Leçon")
    GameKind.FREE_BOARD -> tr("Free board", "Échiquier libre")
    GameKind.ONLINE -> "Lichess"
    GameKind.IMPORTED -> if (record.externalId?.startsWith("chesscom:") == true) "Chess.com" else "Lichess"
}

/** "Blitz 3+2", null for a game without a clock. */
@Composable
fun clockLabel(record: GameRecord): String? = record.timeControl?.let { "${speedLabel(it.speed)} ${it.label}" }

/**
 * The result in words and its colour: the player's victory, defeat or draw; on the free
 * board, where both sides are the phone's owner, which side won.
 */
@Composable
fun resultText(record: GameRecord): Pair<String, Color> = if (record.bothSidesMine) {
    when (record.result.outcome) {
        Outcome.WHITE_WINS -> tr("White wins", "Les Blancs gagnent") to Arcade.Text
        Outcome.BLACK_WINS -> tr("Black wins", "Les Noirs gagnent") to Arcade.Text
        Outcome.DRAW -> tr("Draw", "Nulle") to Arcade.CobaltInk
    }
} else {
    when (record.playerScore) {
        1.0 -> tr("Victory", "Victoire") to Arcade.GreenInk
        0.0 -> tr("Defeat", "Défaite") to Arcade.RedInk
        else -> tr("Draw", "Nulle") to Arcade.CobaltInk
    }
}

/** The result in a short mark for the lists: W/L/D for the player, 1-0/0-1/½ on the free board. */
@Composable
fun resultMark(record: GameRecord): Pair<String, Color> = if (record.bothSidesMine) {
    when (record.result.outcome) {
        Outcome.WHITE_WINS -> "1-0" to SideColors.Black
        Outcome.BLACK_WINS -> "0-1" to SideColors.Black
        Outcome.DRAW -> "½" to Arcade.Cobalt
    }
} else {
    when (record.playerScore) {
        1.0 -> tr("W", "V") to Arcade.Green
        0.0 -> tr("L", "D") to Arcade.Red
        else -> tr("D", "N") to Arcade.Cobalt
    }
}
