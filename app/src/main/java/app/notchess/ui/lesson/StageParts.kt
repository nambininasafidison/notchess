package app.notchess.ui.lesson

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.course.Curriculum
import app.notchess.core.course.Stage
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.components.appear
import app.notchess.ui.components.confetti
import app.notchess.ui.components.popIn
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.journey.kindLabel
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Top of a stage being played: close, the stage's name, its progress. */
@Composable
internal fun StageTopBar(stage: Stage, progress: Float, count: String, onClose: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundIconButton(AppIcons.Close, tr("Close", "Fermer"), onClose)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stage.title(LocalLanguage.current),
                    style = ArcadeType.Label,
                    color = Arcade.Muted,
                    modifier = Modifier.weight(1f),
                )
                Text(count, style = ArcadeType.Label, color = Arcade.TextSoft)
            }
            ProgressBar(progress, color = Arcade.Coral)
        }
        trailing()
    }
}

/** Stars to take, drawn over the board's squares (same size as the board). */
@Composable
internal fun StarsOverlay(stars: Set<Int>, orientation: Side, modifier: Modifier) {
    Canvas(modifier) {
        val sq = size.width / 8f
        for (square in stars) {
            val f = Squares.file(square)
            val r = Squares.rank(square)
            val col = if (orientation == Side.WHITE) f else 7 - f
            val row = if (orientation == Side.WHITE) 7 - r else r
            val c = Offset(col * sq + sq / 2, row * sq + sq / 2)
            drawCircle(Color.Black.copy(alpha = 0.18f), radius = sq * 0.36f, center = c + Offset(0f, sq * 0.04f))
            drawPath(starPath(c, sq * 0.36f, sq * 0.15f), Arcade.Yellow)
            drawPath(starPath(c + Offset(-sq * 0.04f, -sq * 0.05f), sq * 0.12f, sq * 0.05f), Color.White.copy(alpha = 0.55f))
        }
    }
}

private fun starPath(center: Offset, outer: Float, inner: Float): Path = Path().apply {
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outer else inner
        val angle = -PI / 2 + i * PI / 5
        val p = Offset(center.x + (radius * cos(angle)).toFloat(), center.y + (radius * sin(angle)).toFloat())
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/** What comes after a cleared stage: its kind and place ("Lesson 4"), and its title. */
internal data class UpNext(val label: String, val title: String)

/** The journey's next stage, as [StageCleared] names it. */
@Composable
internal fun journeyNext(stage: Stage?): UpNext? {
    stage ?: return null
    val language = LocalLanguage.current
    val world = Curriculum.worldOf(stage)
    return UpNext("${kindLabel(stage.kind, language)} ${world.stages.indexOf(stage) + 1}", stage.title(language))
}

/** The end of a stage: cleared, a word on how it went, and what comes next. */
@Composable
internal fun StageCleared(
    stage: Stage,
    stats: List<String>,
    next: UpNext?,
    onContinue: () -> Unit,
    headline: String = tr("Stage cleared!", "Étape validée !"),
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("stage-cleared")
            .confetti()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            // The medal pops in; its rays turn slowly.
            val turn by rememberInfiniteTransition(label = "rays").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing)),
                label = "turn",
            )
            Box(Modifier.size(132.dp).popIn(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize()) {
                    val c = center
                    for (i in 0 until 12) {
                        val angle = i * PI / 6 + turn * 2 * PI
                        val a = Offset(c.x + (size.width * 0.40f * cos(angle)).toFloat(), c.y + (size.width * 0.40f * sin(angle)).toFloat())
                        val b = Offset(c.x + (size.width * 0.48f * cos(angle)).toFloat(), c.y + (size.width * 0.48f * sin(angle)).toFloat())
                        drawLine(if (i % 2 == 0) Arcade.Yellow else Arcade.Coral, a, b, strokeWidth = 5.dp.toPx())
                    }
                    drawCircle(Arcade.CoralShadow, radius = size.width * 0.32f, center = c + Offset(0f, 6.dp.toPx()))
                    drawCircle(Arcade.Coral, radius = size.width * 0.32f, center = c)
                }
                Icon(AppIcons.Check, contentDescription = null, tint = Arcade.OnCoral, modifier = Modifier.size(48.dp))
            }
            Text(headline, style = ArcadeType.Headline, color = Arcade.Text, textAlign = TextAlign.Center, modifier = Modifier.appear(1))
            Text(stage.title(LocalLanguage.current), style = ArcadeType.Title, color = Arcade.CobaltLight, textAlign = TextAlign.Center, modifier = Modifier.appear(2))
            if (stats.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (stat in stats) {
                        Text(
                            stat,
                            style = ArcadeType.Label,
                            color = Arcade.TextSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Arcade.Surface2)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            if (next != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Arcade.Surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Arcade.Coral))
                    Column(Modifier.weight(1f)) {
                        val label = next.label
                        Text(tr("Next · $label", "Ensuite · $label"), style = ArcadeType.Label, color = Arcade.Muted)
                        Text(next.title, style = ArcadeType.Strong, color = Arcade.Text, maxLines = 2)
                    }
                }
            }
        }
        ArcadeButton(tr("Continue", "Continuer"), onClick = onContinue, icon = AppIcons.ArrowRight, modifier = Modifier.fillMaxWidth())
    }
}

/** A world's test ended below its mark: what was reached, and a new try. */
@Composable
internal fun TestFailed(stage: Stage, clean: Int, passMark: Int, played: Int, onRetry: () -> Unit, onClose: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("test-failed")
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        ) {
            Box(
                Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Arcade.Surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AppIcons.Restart, contentDescription = null, tint = Arcade.CobaltLight, modifier = Modifier.size(40.dp))
            }
            Text(tr("Not this time", "Pas cette fois"), style = ArcadeType.Headline, color = Arcade.Text, textAlign = TextAlign.Center)
            Text(stage.title(LocalLanguage.current), style = ArcadeType.Title, color = Arcade.CobaltLight, textAlign = TextAlign.Center)
            Text(
                tr("$clean first try out of $played", "$clean du premier coup sur $played"),
                style = ArcadeType.Label,
                color = Arcade.TextSoft,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Arcade.Surface2)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
            Text(
                tr(
                    "The test asks for $passMark positions out of ${stage.steps} at the first try. New positions every time.",
                    "Le contrôle demande $passMark positions sur ${stage.steps} du premier coup. Nouvelles positions à chaque essai.",
                ),
                style = ArcadeType.Body,
                color = Arcade.TextSoft,
                textAlign = TextAlign.Center,
            )
        }
        ArcadeButton(tr("Try again", "Réessayer"), onClick = onRetry, icon = AppIcons.Restart, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        QuietButton(tr("Back", "Retour"), onClick = onClose, modifier = Modifier.fillMaxWidth(), height = 46.dp)
    }
}
