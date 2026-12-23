package app.notchess.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.random.Random

/**
 * What the app's screens stand on: the page, and far behind their cards and their boards a
 * sky in the colour of world [world], clouds and lost squares drifting by, stars at night.
 */
@Composable
internal fun Backdrop(world: Int, modifier: Modifier = Modifier) {
    val palette = Arcade.palette
    val time = rememberArtTime(BACKDROP_TICKS)
    Spacer(modifier.fillMaxSize().drawBehind { drawRect(palette.page) })
    key(world, palette) {
        val shown = remember { Animatable(0f) }
        LaunchedEffect(Unit) { shown.animateTo(1f, tween(600)) }
        Spacer(
            modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shown.value }
                .drawWithCache {
                    val unit = size.width / 100f
                    val art = quietSky(world, unit, 100f, size.height / unit, palette)
                    onDrawBehind { drawArt(art, time.value) }
                },
        )
    }
}

private fun quietSky(world: Int, unit: Float, w: Float, h: Float, palette: PagePalette): Art =
    ArtBuilder(unit, w, h, ArtTones.of(WorldColors.of(world), palette)).apply {
        val random = Random(world * 53)
        val haze = lerp(tones.ground, tones.sky, if (tones.isNight) 0.62f else 0.75f)
        if (tones.isNight) {
            repeat((h / 7f).toInt()) { i ->
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h
                val phase = random.nextFloat()
                group(x, y, motion = { t -> alpha = 0.3f + 0.26f * wave(t, 5, phase) }) {
                    if (i % 6 == 0) sparkle(tones.disc, x, y, 1.6f) else oval(tones.disc, x, y, 0.28f + random.nextFloat() * 0.22f)
                }
            }
        }
        // Nothing under the title, nor under the tools and the tabs along the bottom.
        var top = 6f
        var left = random.nextBoolean()
        while (top < h - 34f) {
            val s = 26f + random.nextFloat() * 16f
            val x = if (left) random.nextFloat() * 26f else w - random.nextFloat() * 26f
            val y = top + 12f
            val phase = random.nextFloat()
            group(motion = { t -> dx = u(4f) * wave(t, 1, phase) }) { puff(x, y, s, haze) }
            // A square on the other side.
            val tx = if (left) w - 6f - random.nextFloat() * 12f else 6f + random.nextFloat() * 12f
            val ty = top + 6f + random.nextFloat() * 18f
            val size = 3f + random.nextFloat() * 2.4f
            group(tx, ty, motion = { t -> dy = u(1.8f) * wave(t, 3, phase); turn = 9f * wave(t, 2, phase) }) {
                tile(
                    tx, ty, size,
                    top = lerp(tones.ground, tones.far, if (tones.isNight) 0.5f else 0.42f),
                    left = lerp(tones.ground, tones.mid, if (tones.isNight) 0.6f else 0.45f),
                    right = lerp(tones.ground, if (tones.isNight) tones.near else tones.mid, if (tones.isNight) 0.85f else 0.65f),
                )
            }
            left = !left
            top += 30f
        }
    }.build()

/** The far sky moves slowly: ten pictures a second are enough, whatever is played in front of it. */
private const val BACKDROP_TICKS = 240
