package app.notchess.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ArtPicture
import app.notchess.ui.art.promotion
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * The Notchess emblem, drawn like the app icon: a king crowned with an upward chevron.
 * When [animated], the chevron lifts and an echo of it keeps rising: the coach pulling
 * the player up. Used wherever the app waits (engine start, puzzle pack).
 */
@Composable
fun RisingKing(modifier: Modifier = Modifier, animated: Boolean = true) {
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "rising-king")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),
            label = "phase",
        ).value
    } else {
        0f
    }
    Canvas(modifier) { drawRisingKing(phase) }
}

/** A pawn on its way to the last square, with a short caption under it, centered: the app's loading view. */
@Composable
fun LoadingEmblem(caption: String?, modifier: Modifier = Modifier, size: Dp = 88.dp) {
    Column(
        modifier.semantics { contentDescription = caption ?: "" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ArtPicture(WorldColors.of(1), Arcade.palette, Modifier.size(width = size * 1.3f, height = size)) { promotion() }
        if (caption != null) {
            Text(caption, style = ArcadeType.BodySmall, color = Arcade.Muted, textAlign = TextAlign.Center)
        }
    }
}

/** The king's two sides: pale by night, navy on a light page. */
private val Light: Color get() = if (Arcade.isLight) Color(0xFF3A4270) else Color(0xFFEEF0F4)
private val Shade: Color get() = if (Arcade.isLight) Color(0xFF1E2240) else Color(0xFFA9B0BE)

/** Same coordinates as the launcher icon (a 108 grid). */
private val KingPath = polygon(
    46f to 78f, 48f to 56f, 43f to 56f, 43f to 51f, 45f to 51f, 41f to 38f,
    67f to 38f, 63f to 51f, 65f to 51f, 65f to 56f, 60f to 56f, 62f to 78f,
)
private val BasePath = polygon(36f to 79f, 72f to 79f, 72f to 86f, 36f to 86f)
private val ChevronPath = polygon(54f to 16f, 68f to 30f, 61f to 30f, 54f to 23f, 47f to 30f, 40f to 30f)
private val StemPath = polygon(50f to 30f, 58f to 30f, 58f to 35f, 50f to 35f)

private fun polygon(vararg points: Pair<Float, Float>): Path = Path().apply {
    moveTo(points[0].first, points[0].second)
    for (i in 1 until points.size) lineTo(points[i].first, points[i].second)
    close()
}

/** Draws the emblem centered in the canvas; [phase] (0 to 1) drives the animation. */
private fun DrawScope.drawRisingKing(phase: Float) {
    // The drawing spans about 84 units (echo included); (54, 50) sits at the center.
    val unit = size.minDimension / 84f
    withTransform({
        translate(size.width / 2 - 54f * unit, size.height / 2 - 50f * unit)
        scale(unit, unit, pivot = Offset.Zero)
    }) {
        drawPath(KingPath, Light)
        drawPath(BasePath, Light)
        clipRect(left = 54f, top = 0f, right = 120f, bottom = 120f) {
            drawPath(KingPath, Shade)
            drawPath(BasePath, Shade)
        }

        // The chevron lifts during the first half, then settles back.
        val lift = 5f * sin(PI * phase).toFloat().let { it * it }
        translate(top = -lift) {
            drawPath(StemPath, Arcade.Coral)
            drawPath(ChevronPath, Arcade.Coral)
        }

        // An echo of the chevron leaves it and keeps rising while it fades.
        val echo = ((phase - 0.15f) / 0.7f).coerceIn(0f, 1f)
        if (echo > 0f && echo < 1f) {
            translate(top = -lift - 16f * echo) {
                drawPath(ChevronPath, Arcade.Coral.copy(alpha = 0.7f * (1f - echo)))
            }
        }
    }
}
