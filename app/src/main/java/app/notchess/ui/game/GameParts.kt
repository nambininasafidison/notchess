package app.notchess.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.notchess.core.EndReason
import app.notchess.core.Language
import app.notchess.core.coach.Emphasis
import app.notchess.core.coach.MoveQuality
import app.notchess.core.coach.TextPart
import app.notchess.core.play.Feedback
import app.notchess.core.play.GameSummary
import app.notchess.core.play.Phase
import app.notchess.core.play.SessionState
import app.notchess.data.EloChange
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.formatNumber
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Colors of a move quality: badge, badge ink, text on a dark background. */
data class QualityStyle(val color: Color, val ink: Color, val text: Color) {
    companion object {
        fun of(quality: MoveQuality): QualityStyle = when (quality) {
            MoveQuality.BRILLIANT -> QualityStyle(Arcade.Cyan, Color.White, Color(0xFF6FE0F5))
            MoveQuality.BEST, MoveQuality.EXCELLENT -> QualityStyle(Arcade.Green, Color.White, Arcade.GreenLight)
            MoveQuality.GOOD -> QualityStyle(Arcade.CobaltLight, Arcade.Ink, Arcade.CobaltLight)
            MoveQuality.INACCURACY -> QualityStyle(Arcade.Yellow, Arcade.OnYellow, Arcade.Yellow)
            MoveQuality.MISTAKE -> QualityStyle(Arcade.Orange, Arcade.Ink, Arcade.Orange)
            MoveQuality.BLUNDER -> QualityStyle(Arcade.Red, Color.White, Arcade.RedLight)
        }
    }
}

private val Threat = Color(0xFFFF9F66)

/** The coach's feedback on the player's last move (game screen mockup). */
@Composable
internal fun CoachPanel(feedback: Feedback, onRetry: () -> Unit, onContinue: () -> Unit) {
    val style = QualityStyle.of(feedback.quality)
    val language = LocalLanguage.current
    Panel(Modifier.testTag("coach"), accent = style.color) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(style.color),
                contentAlignment = Alignment.Center,
            ) {
                Text(feedback.quality.symbol, style = ArcadeType.Number, color = style.ink)
            }
            Column(Modifier.weight(1f)) {
                Text(feedback.quality.label(language), style = ArcadeType.TitleSmall, color = style.text)
                val san = feedback.san(language)
                val caption = if (feedback.stale) tr("Your previous move: $san", "Ton coup précédent : $san") else tr("Your move: $san", "Ton coup : $san")
                Text(caption, style = ArcadeType.Caption, color = Arcade.Muted)
            }
            Text(
                "${feedback.scoreBefore.display(language)} → ${feedback.judgement.scoreAfter.display(language)}",
                style = ArcadeType.Label,
                color = Arcade.TextSoft,
            )
        }
        Text(explanationText(feedback.explanation(language)), style = ArcadeType.Body, color = Arcade.TextSoft)
        if (feedback.pausing) {
            ButtonPair(tr("Retry move", "Rejouer le coup"), AppIcons.Undo, onRetry, tr("Continue", "Continuer"), onContinue)
        }
    }
}

private fun explanationText(parts: List<TextPart>): AnnotatedString = buildAnnotatedString {
    for (part in parts) {
        when (part.emphasis) {
            Emphasis.PLAIN -> append(part.text)
            Emphasis.GOOD -> withStyle(SpanStyle(color = Arcade.GreenLight, fontWeight = FontWeight.Bold)) { append(part.text) }
            Emphasis.THREAT -> withStyle(SpanStyle(color = Threat, fontWeight = FontWeight.Bold)) { append(part.text) }
        }
    }
}

/** What is going on when the coach has nothing to say. */
@Composable
internal fun StatusPanel(state: SessionState) {
    // While the engine starts, the game screen shows the loading emblem instead.
    val (title, body) = when (state.phase) {
        Phase.JUDGING -> tr("The coach is checking your move", "Le coach regarde ton coup") to
            tr("Stockfish is working out what your move changes.", "Stockfish vérifie ce que ton coup change.")
        Phase.OPPONENT_TURN -> tr("Stockfish is thinking", "Stockfish réfléchit") to
            tr("Meanwhile, look for what its last move threatens.", "Pendant ce temps, cherche ce que menace son dernier coup.")
        else -> {
            val hint = state.hint
            when {
                hint?.move != null -> tr("Hint", "Indice") to tr("The blue arrow shows the move to play.", "La flèche bleue montre le coup à jouer.")
                hint != null -> tr("Hint", "Indice") to tr(
                    "The blue piece has the right move. Tap “Hint” again to see which one.",
                    "La pièce en bleu a le bon coup. Touche encore « Indice » pour voir lequel.",
                )
                state.isPlayerTurn -> tr("Your move", "À toi de jouer") to if (state.coachEnabled) {
                    tr("The coach will judge your move as soon as you play it.", "Le coach jugera ton coup dès que tu l'auras joué.")
                } else {
                    tr("Coach paused: you play on your own, Stockfish keeps score.", "Coach en pause : tu joues seul, Stockfish garde le score.")
                }
                else -> "" to ""
            }
        }
    }
    if (title.isEmpty()) return
    Panel {
        Text(title, style = ArcadeType.TitleSmall, color = Arcade.Text)
        Text(body, style = ArcadeType.BodySmall, color = Arcade.Muted)
    }
}

/** End-of-game summary. */
@Composable
internal fun EndPanel(
    summary: GameSummary,
    eloChange: EloChange?,
    newReviews: Int,
    onNewGame: () -> Unit,
    onBack: () -> Unit,
    /** Opens the game's report; null hides the button. */
    onReport: (() -> Unit)? = null,
) {
    // A retried blunder is no longer in the game, but it still needs review.
    val toReview = maxOf(summary.errors, newReviews)
    val language = LocalLanguage.current
    val (title, color) = when (summary.playerScore) {
        1.0 -> tr("Victory", "Victoire") to Arcade.GreenLight
        0.0 -> tr("Defeat", "Défaite") to Arcade.RedLight
        else -> tr("Draw", "Nulle") to Arcade.CobaltLight
    }
    Panel(Modifier.testTag("summary"), accent = color) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = ArcadeType.Headline, color = color)
            Text(reasonText(summary, language), style = ArcadeType.BodySmall, color = Arcade.Muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val elo = when {
                eloChange == null || !eloChange.rated -> "—"
                eloChange.delta > 0 -> "+${eloChange.delta}"
                eloChange.delta < 0 -> "−${-eloChange.delta}"
                else -> "±0"
            }
            val eloColor = when {
                eloChange == null || !eloChange.rated -> Arcade.Muted
                eloChange.delta > 0 -> Arcade.GreenLight
                eloChange.delta < 0 -> Arcade.RedLight
                else -> Arcade.Text
            }
            StatTile(elo, eloChange?.let { "Elo · ${formatNumber(it.after)}" } ?: "Elo", eloColor, Modifier.weight(1f))
            // "87%" in English, "87 %" (no-break space) in French.
            val accuracy = summary.accuracy?.let {
                val percent = kotlin.math.round(it).toInt()
                language.pick("$percent%", "$percent\u00A0%")
            } ?: "—"
            StatTile(accuracy, tr("Accuracy", "Précision"), Arcade.Text, Modifier.weight(1f))
            StatTile(
                toReview.toString(),
                tr("to review", "à réviser"),
                if (toReview > 0) Arcade.Orange else Arcade.Text,
                Modifier.weight(1f),
            )
        }
        val brilliant = summary.count(MoveQuality.BRILLIANT)
        if (brilliant > 0) {
            Text(
                if (brilliant == 1) {
                    tr("!! 1 brilliant move in this game", "!! 1 coup brillant dans cette partie")
                } else {
                    tr("!! $brilliant brilliant moves in this game", "!! $brilliant coups brillants dans cette partie")
                },
                style = ArcadeType.Label,
                color = QualityStyle.of(MoveQuality.BRILLIANT).text,
            )
        }
        if (!summary.rated) {
            Text(
                tr("Unrated: you took help, so your Elo stays put.", "Non classée : tu as pris une aide, ton Elo ne bouge pas."),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
            )
        }
        ButtonPair(tr("New game", "Nouvelle partie"), AppIcons.Restart, onNewGame, tr("Back", "Retour"), onBack)
        if (onReport != null) {
            QuietButton(tr("Game report", "Bilan de la partie"), onClick = onReport, icon = AppIcons.Trend, modifier = Modifier.fillMaxWidth(), height = 46.dp)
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
    icon: ImageVector,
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
    Panel(accent = Arcade.Red) {
        Text(tr("Resign the game?", "Abandonner la partie ?"), style = ArcadeType.TitleSmall, color = Arcade.Text)
        Text(tr("It will count as a loss.", "Elle comptera comme une défaite."), style = ArcadeType.BodySmall, color = Arcade.Muted)
        ButtonPair(
            tr("Yes, resign", "Abandonner"),
            AppIcons.Flag,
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
internal fun EngineErrorPanel(error: String?, onRetry: () -> Unit) {
    Panel(accent = Arcade.Orange) {
        Text(tr("Stockfish isn't responding", "Stockfish ne répond pas"), style = ArcadeType.TitleSmall, color = Arcade.Text)
        Text(
            error ?: tr("The engine stopped.", "Le moteur s'est arrêté."),
            style = ArcadeType.BodySmall,
            color = Arcade.Muted,
        )
        ArcadeButton(
            tr("Restart Stockfish", "Relancer Stockfish"),
            onClick = onRetry,
            icon = AppIcons.Restart,
            color = Arcade.Cobalt,
            shadow = Arcade.CobaltShadow,
            contentColor = Color.White,
            modifier = Modifier.fillMaxWidth(),
            height = 46.dp,
        )
    }
}
