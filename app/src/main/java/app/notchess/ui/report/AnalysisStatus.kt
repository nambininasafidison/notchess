package app.notchess.ui.report

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.notchess.core.coach.Emphasis
import app.notchess.core.coach.TextPart
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.QuietButton
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlin.math.roundToInt

/** The coach analysing a finished game: how far it is. */
@Composable
fun AnalysisBar(fraction: Float, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(300), label = "analysis")
    val percent = (fraction.coerceIn(0f, 1f) * 100).roundToInt()
    val language = LocalLanguage.current
    Column(modifier.fillMaxWidth().testTag("analysis"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("The coach is analysing the game…", "Le coach analyse la partie…"),
                style = ArcadeType.BodySmall,
                color = Arcade.TextSoft,
                modifier = Modifier.weight(1f),
            )
            Text(language.pick("$percent%", "$percent\u00A0%"), style = ArcadeType.Label, color = Arcade.CobaltLight)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Arcade.Surface2)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f) },
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(shown)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Arcade.CobaltLight),
            )
        }
    }
}

/** The analysis stopped on an engine failure: offer to try again. */
@Composable
fun AnalysisFailed(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            tr("Stockfish stopped before the end of the analysis.", "Stockfish s'est arrêté avant la fin de l'analyse."),
            style = ArcadeType.BodySmall,
            color = Arcade.Muted,
        )
        QuietButton(tr("Analyse again", "Relancer l'analyse"), onClick = onRetry, icon = AppIcons.Restart, modifier = Modifier.fillMaxWidth(), height = 42.dp)
    }
}

/** The coach's words, with the good moves in green and the threats in orange. */
fun coachText(parts: List<TextPart>): AnnotatedString = buildAnnotatedString {
    for (part in parts) {
        when (part.emphasis) {
            Emphasis.PLAIN -> append(part.text)
            Emphasis.GOOD -> withStyle(SpanStyle(color = Arcade.GreenLight, fontWeight = FontWeight.Bold)) { append(part.text) }
            Emphasis.THREAT -> withStyle(SpanStyle(color = Arcade.Threat, fontWeight = FontWeight.Bold)) { append(part.text) }
        }
    }
}
