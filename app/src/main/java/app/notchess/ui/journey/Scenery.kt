package app.notchess.ui.journey

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import app.notchess.ui.PlayerProfile
import app.notchess.ui.art.ArtPiece
import app.notchess.ui.art.ArtTones
import app.notchess.ui.art.RisingPicture
import app.notchess.ui.art.Scene
import app.notchess.ui.art.landscape
import app.notchess.ui.art.rememberArtTime
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors

/** World [number]'s colours in its pictures: veiled while the world is closed. */
internal fun sceneColors(number: Int, open: Boolean, palette: PagePalette): WorldColors {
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

/** The player's piece in the scenes, and how far their journey is. */
internal val PlayerProfile.cast: Scene.Cast
    get() = Scene.Cast(walker(progress.currentWorld.number), progress.completed.size / Curriculum.allStages.size.toFloat())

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
internal fun skies(isOpen: (Int) -> Boolean, palette: PagePalette): List<Color> =
    Curriculum.worlds.map { ArtTones.sky(sceneColors(it.number, isOpen(it.number), palette), palette) }

/**
 * World [number]'s landscape: its layers rise into place when it comes in, then part from
 * one another as the page scrolls ([scrolled], in pixels).
 */
@Composable
internal fun Landscape(
    number: Int,
    colors: WorldColors,
    palette: PagePalette,
    time: State<Float>,
    width: Float,
    height: Float,
    scrolled: () -> Float,
    modifier: Modifier = Modifier,
) {
    val sky = ArtTones.sky(colors, palette)
    RisingPicture(number, colors, palette, time, width, height, scrolled, modifier.drawBehind { drawRect(sky) }) {
        landscape(number, colors, width, height, palette)
    }
}

/** World [number]'s landscape at the top of a screen. */
@Composable
internal fun LandscapeBanner(number: Int, height: Dp, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().height(height)) {
        Landscape(
            number = number,
            colors = WorldColors.of(number),
            palette = Arcade.palette,
            time = rememberArtTime(),
            width = with(density) { maxWidth.toPx() },
            height = with(density) { height.toPx() },
            scrolled = { 0f },
            modifier = Modifier.fillMaxSize(),
        )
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
