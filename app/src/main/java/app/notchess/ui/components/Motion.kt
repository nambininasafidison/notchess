package app.notchess.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.notchess.ui.theme.Arcade
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Comes in once, when first shown: fades in and rises a little, [index] steps after the
 * first of a group so that a screen's cards arrive one after the other.
 */
fun Modifier.appear(index: Int = 0): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(APPEAR_MS, delayMillis = index * APPEAR_STEP_MS, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 14.dp.toPx()
        val scale = 0.97f + 0.03f * p
        scaleX = scale
        scaleY = scale
    }
}

/** [content] coming in as [appear] does, [index] steps after the first of its group. */
@Composable
fun Appear(index: Int, content: @Composable () -> Unit) {
    Box(Modifier.appear(index)) { content() }
}

/**
 * Pops when [key] changes after the first show, to anything but null: shrinks a little,
 * then springs back (a stage just done, a tab just picked).
 */
fun Modifier.popOn(key: Any?): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val first = remember { mutableListOf(key) }
    LaunchedEffect(key) {
        if (first[0] == key) return@LaunchedEffect
        first[0] = key
        if (key == null) return@LaunchedEffect
        scale.snapTo(0.72f)
        scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
    }
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Springs in when first shown: from small to its size, overshooting a little. */
fun Modifier.popIn(delayMillis: Int = 0): Modifier = composed {
    val scale = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMillis.toLong())
        scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = ((scale.value - 0.3f) / 0.5f).coerceIn(0f, 1f)
    }
}

/** A whole number that counts to its new value when it changes. */
@Composable
fun AnimatedNumber(value: Int, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val shown by animateIntAsState(value, tween(COUNT_MS, easing = FastOutSlowInEasing), label = "number")
    Text(formatNumber(shown), style = style, color = color, modifier = modifier)
}

/**
 * A burst of confetti over this, once, when first shown ([enabled]): squares, strips and
 * little stars in [colors], thrown up from the middle and falling back, past the edges
 * for a small area. Touches go through.
 */
fun Modifier.confetti(enabled: Boolean = true, seed: Int = 7, pieces: Int = 70, colors: List<Color> = CelebrationColors): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val progress = remember { Animatable(0f) }
            LaunchedEffect(Unit) { progress.animateTo(1f, tween(CONFETTI_MS, easing = LinearEasing)) }
            val bits = remember(seed, pieces) {
                val random = Random(seed)
                List(pieces) {
                    val angle = -PI / 2 + (random.nextFloat() - 0.5f) * PI * 0.95
                    val speed = 0.55f + random.nextFloat() * 0.75f
                    ConfettiBit(
                        startX = 0.25f + random.nextFloat() * 0.5f,
                        vx = (cos(angle) * speed).toFloat(),
                        vy = (sin(angle) * speed).toFloat(),
                        spin = (random.nextFloat() - 0.5f) * 1400f,
                        sway = random.nextFloat() * 6f,
                        size = 5f + random.nextFloat() * 6f,
                        shape = random.nextInt(3),
                        color = colors[random.nextInt(colors.size)],
                    )
                }
            }
            drawWithContent {
                drawContent()
                val t = progress.value
                if (t <= 0f || t >= 1f) return@drawWithContent
                val fade = if (t > 0.75f) (1f - t) / 0.25f else 1f
                // Thrown up, pulled down: in units of a phone screen at least.
                val unit = maxOf(size.height, size.width * 1.6f)
                val originY = size.height * 0.35f
                for (bit in bits) {
                    val x = size.width * bit.startX + unit * (bit.vx * t * 0.5f + 0.015f * sin(bit.sway + t * 12f))
                    val y = originY + unit * (bit.vy * t * 0.75f + 1.1f * t * t)
                    val s = bit.size * density
                    rotate(bit.spin * t, Offset(x, y)) {
                        val color = bit.color.copy(alpha = fade)
                        when (bit.shape) {
                            0 -> drawRect(color, Offset(x - s / 2, y - s / 2), Size(s, s))
                            1 -> drawRect(color, Offset(x - s / 4, y - s), Size(s / 2, s * 2))
                            else -> drawPath(star(Offset(x, y), s * 0.9f), color)
                        }
                    }
                }
            }
        }
    }

/** The colours of a celebration: the app's own, bright on any page. */
val CelebrationColors = listOf(Arcade.Coral, Arcade.Yellow, Arcade.Cobalt, Color(0xFF6FDB8F), Color(0xFF8EA0FF), Arcade.Cyan)

private class ConfettiBit(
    val startX: Float,
    val vx: Float,
    val vy: Float,
    val spin: Float,
    val sway: Float,
    val size: Float,
    val shape: Int,
    val color: Color,
)

private fun star(center: Offset, radius: Float): Path {
    val inner = radius * 0.32f
    return Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
}

private const val APPEAR_MS = 320
private const val APPEAR_STEP_MS = 50
private const val COUNT_MS = 900
private const val CONFETTI_MS = 2_400
