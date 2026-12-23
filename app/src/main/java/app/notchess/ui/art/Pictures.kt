package app.notchess.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A large picture of [subject], [width] by [height] pixels: its layers rise into place when
 * it comes in, then part from one another as the page scrolls ([scrolled], in pixels).
 */
@Composable
internal fun RisingPicture(
    subject: Any,
    colors: WorldColors,
    palette: PagePalette,
    time: State<Float>,
    width: Float,
    height: Float,
    scrolled: () -> Float,
    modifier: Modifier = Modifier,
    lay: () -> Art,
) {
    val key = PictureKey(subject, colors, palette, width.toInt(), height.toInt())
    // Laying a landscape out takes a moment: off the main thread, and kept for the next visit.
    val art by produceState(Pictures[key], key) {
        value = Pictures[key] ?: withContext(Dispatchers.Default) { lay().also { Pictures[key] = it } }
    }
    val rise = remember(subject) { Animatable(0f) }
    LaunchedEffect(rise, art != null) { if (art != null) rise.animateTo(1f, tween(RISE_MS, easing = FastOutSlowInEasing)) }
    Spacer(
        modifier.clipToBounds().drawBehind {
            art?.let { drawArt(it, time.value, scrolled(), sunk = (1f - rise.value) * size.height * 0.7f) }
        },
    )
}

private data class PictureKey(val subject: Any, val colors: WorldColors, val palette: PagePalette, val width: Int, val height: Int)

/** The last pictures laid out: going from one tab to another, or up and down the journey, shows them at once. */
private object Pictures {
    private const val KEPT = 12
    private val kept = object : LinkedHashMap<PictureKey, Art>(KEPT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<PictureKey, Art>?) = size > KEPT
    }

    @Synchronized
    operator fun get(key: PictureKey): Art? = kept[key]

    @Synchronized
    operator fun set(key: PictureKey, art: Art) {
        kept[key] = art
    }
}

private const val RISE_MS = 700
