package app.notchess.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.notchess.core.EndReason
import app.notchess.core.Language
import app.notchess.core.coach.MoveQuality
import app.notchess.core.play.GameSummary
import app.notchess.core.play.Phase
import app.notchess.core.play.SessionState
import app.notchess.core.review.GameRecord
import app.notchess.core.review.GameReport
import app.notchess.data.EloChange
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.MoveMark
import app.notchess.ui.art.MoveMarkPicture
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.EndingHeader
import app.notchess.ui.components.GameEnding
import app.notchess.ui.components.MomentHeader
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.appear
import app.notchess.ui.components.confetti
import app.notchess.ui.components.formatNumber
import app.notchess.ui.components.popIn
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.report.AnalysisBar
import app.notchess.ui.report.AnalysisFailed
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Colours of a move quality: its arrows and marks, and words about it on the page. */
data class QualityStyle(val color: Color, val text: Color) {
    companion object {
        fun of(quality: MoveQuality): QualityStyle = QualityStyle(
            color = MoveMark.of(quality).face,
            text = when (quality) {
                MoveQuality.BRILLIANT -> onPage(0xFF07708A, 0xFF6FE0F5)
                MoveQuality.GREAT -> onPage(0xFF1F5FCC, 0xFF8DB6FF)
                MoveQuality.BEST, MoveQuality.EXCELLENT -> Arcade.GreenInk
                MoveQuality.GOOD -> onPage(0xFF44714F, 0xFFA6C9AF)
                MoveQuality.BOOK -> onPage(0xFF805B34, 0xFFD2B08A)
                MoveQuality.INACCURACY -> Arcade.YellowInk
                MoveQuality.MISTAKE -> Arcade.OrangeInk
                MoveQuality.MISS -> onPage(0xFFBE2B56, 0xFFFF9BB6)
                MoveQuality.BLUNDER -> Arcade.RedInk
            },
        )

        private fun onPage(light: Long, dark: Long) = Color(if (Arcade.isLight) light else dark)
    }
}

/** Whose turn it is. A hint shows on the board itself. */
@Composable
internal fun StatusPanel(state: SessionState) {
    // While the engine starts, the game screen shows the loading emblem instead.
    val title = when {
        state.phase == Phase.OPPONENT_TURN -> tr("Stockfish is thinking…", "Stockfish réfléchit…")
        state.isPlayerTurn -> tr("Your move", "À toi de jouer")
        else -> return
    }
    Panel {
        Text(title, style = ArcadeType.TitleSmall, color = Arcade.Text)
    }
}

/**
 * End-of-game summary: the result and the Elo at once, then, once the coach has analysed
 * the whole game ([report]), the accuracy and the mistakes sent to the reviews.
 */
@Composable
internal fun EndPanel(
    summary: GameSummary,
    eloChange: EloChange?,
    /** The game as the history keeps it; null if it is not kept. */
    report: GameRecord?,
    /** How far the analysis is (0 to 1), null when it is not running. */
    analysisProgress: Float?,
    analysisFailed: Boolean,
    onRetryAnalysis: () -> Unit,
    onNewGame: () -> Unit,
    onBack: () -> Unit,
    /** Opens the game's report; null hides the button. */
    onReport: (() -> Unit)? = null,
    /** Label of the new-game button, "New game" when null. */
    newGameLabel: String? = null,
) {
    val analysed = report?.takeIf { it.analysed }
    val counts = analysed?.let { GameReport.counts(it) }
    val waiting = report != null && analysed == null && !analysisFailed
    val language = LocalLanguage.current
    val (title, color) = when (summary.playerScore) {
        1.0 -> tr("Victory", "Victoire") to Arcade.GreenInk
        0.0 -> tr("Defeat", "Défaite") to Arcade.RedInk
        else -> tr("Draw", "Nulle") to Arcade.CobaltInk
    }
    Panel(Modifier.testTag("summary").appear().confetti(summary.playerScore == 1.0)) {
        EndingHeader(GameEnding.of(summary.playerScore), title, color, reasonText(summary, language))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val elo = when {
                eloChange == null || !eloChange.rated -> "—"
                eloChange.delta > 0 -> "+${eloChange.delta}"
                eloChange.delta < 0 -> "−${-eloChange.delta}"
                else -> "±0"
            }
            val eloColor = when {
                eloChange == null || !eloChange.rated -> Arcade.Muted
                eloChange.delta > 0 -> Arcade.GreenInk
                eloChange.delta < 0 -> Arcade.RedInk
                else -> Arcade.Text
            }
            val eloLabel = when {
                !summary.rated -> tr("Unrated", "Non classée")
                eloChange != null -> "Elo · ${formatNumber(eloChange.after)}"
                else -> "Elo"
            }
            StatTile(elo, eloLabel, eloColor, Modifier.weight(1f))
            // "87%" in English, "87 %" (no-break space) in French; "…" while the coach analyses.
            val accuracy = analysed?.accuracy?.let {
                val percent = kotlin.math.round(it).toInt()
                language.pick("$percent%", "$percent\u00A0%")
            } ?: if (waiting) "…" else "—"
            StatTile(accuracy, tr("Accuracy", "Précision"), Arcade.Text, Modifier.weight(1f))
            val toReview = counts?.let { c -> MoveQuality.entries.filter { it.isReview }.sumOf { c[it] ?: 0 } }
            StatTile(
                toReview?.toString() ?: if (waiting) "…" else "—",
                tr("to review", "à réviser"),
                if ((toReview ?: 0) > 0) Arcade.OrangeInk else Arcade.Text,
                Modifier.weight(1f),
            )
        }
        when {
            analysisProgress != null || waiting -> AnalysisBar(analysisProgress ?: 0f)
            analysisFailed -> AnalysisFailed(onRetryAnalysis)
        }
        val brilliant = counts?.get(MoveQuality.BRILLIANT) ?: 0
        if (brilliant > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MoveMarkPicture(MoveMark.BRILLIANT, Modifier.size(24.dp).popIn())
                Text(
                    if (brilliant == 1) {
                        tr("1 brilliant move in this game", "1 coup brillant dans cette partie")
                    } else {
                        tr("$brilliant brilliant moves in this game", "$brilliant coups brillants dans cette partie")
                    },
                    style = ArcadeType.Label,
                    color = QualityStyle.of(MoveQuality.BRILLIANT).text,
                )
            }
        }
        ButtonPair(newGameLabel ?: tr("New game", "Nouvelle partie"), ActionIcon.RESTART, onNewGame, tr("Back", "Retour"), onBack)
        if (onReport != null) {
            QuietButton(tr("Game report", "Bilan de la partie"), onClick = onReport, icon = ActionIcon.REPORT, modifier = Modifier.fillMaxWidth(), height = 46.dp)
        }
    }
}

private fun reasonText(summary: GameSummary, language: Language): String {
    val won = summary.playerScore == 1.0
    return when (summary.result.reason) {
        EndReason.CHECKMATE -> if (won) {
            language.pick("You checkmated Stockfish.", "Tu as maté Stockfish.")
        } else {
            language.pick("Stockfish checkmated you.", "Stockfish t'a maté.")
        }
        EndReason.RESIGNATION -> if (won) {
            language.pick("Stockfish resigns.", "Stockfish abandonne.")
        } else {
            language.pick("You resigned.", "Tu as abandonné.")
        }
        EndReason.STALEMATE -> language.pick("Stalemate: the side to move has no legal move.", "Pat : le camp au trait n'a plus de coup légal.")
        EndReason.THREEFOLD_REPETITION -> language.pick("The same position came up three times.", "La même position est revenue trois fois.")
        EndReason.FIFTY_MOVES -> language.pick("Fifty moves without a capture or a pawn move.", "Cinquante coups sans prise ni coup de pion.")
        EndReason.INSUFFICIENT_MATERIAL -> language.pick("Not enough material left to checkmate.", "Plus assez de matériel pour mater.")
        EndReason.AGREEMENT -> language.pick("Draw by agreement.", "Nulle d'un commun accord.")
        EndReason.TIMEOUT -> if (won) {
            language.pick("Stockfish lost on time.", "Stockfish a perdu au temps.")
        } else {
            language.pick("You lost on time.", "Tu as perdu au temps.")
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Arcade.Surface2)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = ArcadeType.Title, color = color, maxLines = 1)
        Text(label, style = ArcadeType.Caption, color = Arcade.Muted, maxLines = 1, textAlign = TextAlign.Center)
    }
}

/**
 * Primary and secondary buttons side by side. On a narrow screen the primary
 * button's icon is dropped so that its text fits in full.
 */
@Composable
private fun ButtonPair(
    primary: String,
    icon: ActionIcon,
    onPrimary: () -> Unit,
    secondary: String,
    onSecondary: () -> Unit,
    color: Color = Arcade.Coral,
    shadow: Color = Arcade.CoralShadow,
    contentColor: Color = Arcade.OnCoral,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 320.dp
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            ArcadeButton(
                primary,
                onClick = onPrimary,
                icon = if (narrow) null else icon,
                color = color,
                shadow = shadow,
                contentColor = contentColor,
                modifier = Modifier.weight(1.3f),
                height = 46.dp,
            )
            QuietButton(secondary, onClick = onSecondary, modifier = Modifier.weight(1f), height = 46.dp)
        }
    }
}

/** Confirmation before resigning. */
@Composable
internal fun ResignPanel(onResign: () -> Unit, onCancel: () -> Unit) {
    Panel {
        MomentHeader(ActionIcon.RESIGN, tr("Resign the game?", "Abandonner la partie ?"), tr("It will count as a loss.", "Elle comptera comme une défaite."))
        ButtonPair(
            tr("Yes, resign", "Abandonner"),
            ActionIcon.RESIGN,
            onResign,
            tr("Keep playing", "Continuer"),
            onCancel,
            color = Arcade.Red,
            shadow = Color(0xFFA32636),
            contentColor = Color.White,
        )
    }
}

/** The engine stopped responding: offer to restart it. */
@Composable
internal fun EngineErrorPanel(onRetry: () -> Unit) {
    Panel {
        MomentHeader(
            ActionIcon.ENGINE,
            tr("Stockfish isn't responding", "Stockfish ne répond pas"),
            tr("Restart it to go on with the game.", "Relance-le pour continuer la partie."),
        )
        ArcadeButton(
            tr("Restart Stockfish", "Relancer Stockfish"),
            onClick = onRetry,
            icon = ActionIcon.RESTART,
            color = Arcade.Cobalt,
            shadow = Arcade.CobaltShadow,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
            height = 46.dp,
        )
    }
}
