package app.notchess.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/*
 * Small pictures that make one short move, from time 0 to their rest at 1, and then stay
 * still: icons and diagrams cost nothing once they have played.
 */

/**
 * A square picture in [tones], 100 units a side, that plays its move the first time all of
 * it is on the screen.
 */
@Composable
internal fun MovingPicture(tones: ArtTones, modifier: Modifier = Modifier, moves: Boolean = true, content: ArtBuilder.() -> Unit) {
    val time = remember { Animatable(if (moves) 0f else 1f) }
    var seen by remember { mutableStateOf(!moves) }
    LaunchedEffect(seen) { if (seen && time.value < 1f) time.animateTo(1f, tween(MOVE_MS, easing = LinearEasing)) }
    Spacer(
        modifier
            .onGloballyPositioned { if (!seen && it.boundsInWindow().height >= it.size.height * 0.9f) seen = true }
            .drawWithCache {
                val art = ArtBuilder(size.minDimension / 100f, 100f, 100f, tones).apply(content).build()
                onDrawBehind { drawArt(art, time.value) }
            },
    )
}

private const val MOVE_MS = 1_000

/** The part of the move between [from] and [to], from 0 to 1. */
internal fun part(time: Float, from: Float, to: Float): Float = ((time - from) / (to - from)).coerceIn(0f, 1f)

/** Fast, then slower and slower. */
internal fun slowing(p: Float): Float = 1f - (1f - p).pow(3)

/** Up to 1 with a little overshoot. */
internal fun springing(p: Float): Float = 1f + 2.2f * (p - 1f).pow(3) + 1.2f * (p - 1f).pow(2)

/** A ring around ([x], [y]), from [inner] to [outer]. */
internal fun ArtBuilder.ring(color: Color, x: Float, y: Float, inner: Float, outer: Float) = shape(color) {
    val steps = 40
    fun px(r: Float, i: Int) = x + r * cos(2 * PI * i / steps).toFloat()
    fun py(r: Float, i: Int) = y + r * sin(2 * PI * i / steps).toFloat()
    move(px(outer, 0), py(outer, 0))
    for (i in 1..steps) line(px(outer, i), py(outer, i))
    for (i in steps downTo 0) line(px(inner, i), py(inner, i))
    close()
}

/** A star of [points] points around ([x], [y]), from [inner] to [outer]. */
internal fun ArtBuilder.star(color: Color, x: Float, y: Float, inner: Float, outer: Float, points: Int = 5) = shape(color) {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = PI * i / points - PI / 2
        val px = x + r * cos(a).toFloat()
        val py = y + r * sin(a).toFloat()
        if (i == 0) move(px, py) else line(px, py)
    }
    close()
}
