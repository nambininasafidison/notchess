package app.notchess.ui.journey

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.core.course.Curriculum
import app.notchess.ui.art.Art
import app.notchess.ui.art.ArtPiece
import app.notchess.ui.art.ArtTones
import app.notchess.ui.art.drawArt
import app.notchess.ui.art.landscape
import app.notchess.ui.art.rememberArtTime
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.JourneyPalette
import app.notchess.ui.theme.WorldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** World [number]'s colours in its pictures: veiled while the world is closed. */
internal fun sceneColors(number: Int, open: Boolean, palette: JourneyPalette): WorldColors {
    val colors = WorldColors.of(number)
    return if (open) colors else ArtTones.veiled(colors, palette)
}

/** The piece that walks the journey for the player: it grows with the worlds. */
internal fun walker(number: Int): ArtPiece = when {
    number <= 4 -> ArtPiece.PAWN
    number <= 8 -> ArtPiece.KNIGHT
    number <= 12 -> ArtPiece.BISHOP
    number <= 16 -> ArtPiece.ROOK
    number <= 19 -> ArtPiece.QUEEN
    else -> ArtPiece.KING
}

/**
 * Where the journey's list stands, for what is drawn from it: a world's banner is the
 * item 2n, its map the item 2n + 1. Read while drawing only.
 */
internal class JourneyScroll(private val list: LazyListState, private val skies: List<Color>) {

    /**
     * The sky at the top of the screen: the visible world's, turning into the next one's
     * while its banner pushes the current one out.
     */
    fun sky(): Color {
        val index = (list.firstVisibleItemIndex / 2).coerceIn(skies.indices)
        val next = skies.getOrNull(index + 1) ?: return skies[index]
        val banner = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == 2 * (index + 1) } ?: return skies[index]
        val left = banner.offset.toFloat() / banner.size.coerceAtLeast(1)
        return lerp(next, skies[index], left.coerceIn(0f, 1f))
    }

    /** The sky behind world [index]'s banner: its own until it reaches the top. */
    fun bannerSky(index: Int): Color = if (list.firstVisibleItemIndex / 2 == index) sky() else skies[index]

    fun nextSky(index: Int): Color? = skies.getOrNull(index + 1)

    /** How far, in pixels, world [index]'s map has gone up under its banner. */
    fun under(index: Int): Float {
        val items = list.layoutInfo.visibleItemsInfo
        val map = items.firstOrNull { it.index == 2 * index + 1 } ?: return 0f
        val banner = items.firstOrNull { it.index == 2 * index }?.size ?: 0
        return (banner - map.offset).toFloat().coerceAtLeast(0f)
    }

    /** Whether the stretch from [top] to [bottom] of world [index]'s map is on the screen. */
    fun shows(index: Int, top: Float, bottom: Float): Boolean {
        val info = list.layoutInfo
        val map = info.visibleItemsInfo.firstOrNull { it.index == 2 * index + 1 } ?: return true
        return map.offset + bottom >= info.viewportStartOffset && map.offset + top <= info.viewportEndOffset
    }
}

/** The skies of all the worlds, in order. */
internal fun skies(isOpen: (Int) -> Boolean, palette: JourneyPalette): List<Color> =
    Curriculum.worlds.map { ArtTones.sky(sceneColors(it.number, isOpen(it.number), palette), palette) }

/**
 * World [number]'s landscape: its layers rise into place when it comes in, then part from
 * one another as the page scrolls ([scrolled], in pixels).
 */
@Composable
internal fun Landscape(
    number: Int,
    colors: WorldColors,
    palette: JourneyPalette,
    time: State<Float>,
    width: Float,
    height: Float,
    scrolled: () -> Float,
    modifier: Modifier = Modifier,
) {
    val key = PictureKey(number, colors, palette.isLight, width.toInt(), height.toInt())
    // Laying a landscape out takes a moment: off the main thread, and kept for the next visit.
    val art by produceState(Pictures[key], key) {
        value = Pictures[key] ?: withContext(Dispatchers.Default) {
            landscape(number, colors, width, height, palette).also { Pictures[key] = it }
        }
    }
    val rise = remember(number) { Animatable(0f) }
    LaunchedEffect(art != null) { if (art != null) rise.animateTo(1f, tween(RISE_MS, easing = FastOutSlowInEasing)) }
    val sky = ArtTones.sky(colors, palette)
    Spacer(
        modifier.clipToBounds().drawBehind {
            drawRect(sky)
            art?.let { drawArt(it, time.value, scrolled(), sunk = (1f - rise.value) * size.height * 0.7f) }
        },
    )
}

/** World [number]'s landscape at the top of a night screen, over [palette]'s page. */
@Composable
internal fun LandscapeBanner(number: Int, height: Dp, modifier: Modifier = Modifier, palette: JourneyPalette = NightPalette) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().height(height)) {
        Landscape(
            number = number,
            colors = WorldColors.of(number),
            palette = palette,
            time = rememberArtTime(),
            width = with(density) { maxWidth.toPx() },
            height = with(density) { height.toPx() },
            scrolled = { 0f },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** The journey's night colours on the page of the app's other screens. */
internal val NightPalette = JourneyPalette.DARK.copy(page = Arcade.Background)

private data class PictureKey(val number: Int, val colors: WorldColors, val isLight: Boolean, val width: Int, val height: Int)

/** The last landscapes laid out: going back to the journey, or up and down it, shows them at once. */
private object Pictures {
    private const val KEPT = 6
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

/** The clouds a banner stands on: they hang below it over the map. */
internal fun DrawScope.drawCloudEdge(color: Color) {
    drawRect(color)
    val middle = size.height - 3.dp.toPx()
    var x = 0f
    var i = 0
    while (x < size.width + 30.dp.toPx()) {
        val rx = CloudEdge[i % CloudEdge.size].dp.toPx()
        val ry = rx * 0.6f
        drawOval(color, topLeft = Offset(x - rx, middle - ry), size = Size(rx * 2, ry * 2))
        x += rx * 0.8f + CloudEdge[(i + 1) % CloudEdge.size].dp.toPx() * 0.8f
        i++
    }
}

/** Half widths of the billows of a cloud's edge, by turns. */
private val CloudEdge = listOf(20, 28, 16, 24, 32, 18, 26)

private const val RISE_MS = 700
