package app.notchess.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ArtBuilder
import app.notchess.ui.art.ArtPicture
import app.notchess.ui.art.ArtTones
import app.notchess.ui.art.RisingPicture
import app.notchess.ui.art.Scene
import app.notchess.ui.art.rememberArtTime
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.WorldColors
import kotlin.math.roundToInt

/**
 * A screen under its [scene]: the title over the scene's sky, [onBack] before it and
 * [action] after it, then the [content]. As the content scrolls up, the scene folds away
 * and leaves the title; it opens again at the top.
 */
@Composable
internal fun ScenePage(
    scene: Scene,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    /** Under the title, in place of [subtitle]. */
    detail: (@Composable () -> Unit)? = null,
    cast: Scene.Cast = Scene.Cast(),
    onBack: (() -> Unit)? = null,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val top = WindowInsets.statusBars.getTop(density)
        // On a short screen the scene leaves more room to the content.
        val open = with(density) { (TITLE_HEIGHT + if (maxHeight < 620.dp) 76.dp else 104.dp).roundToPx() + top }
        val folded = with(density) { TITLE_HEIGHT.roundToPx() + top }
        // The scene begins just under the title, whose last line may stand over its clouds.
        val sky = with(density) { folded - 10.dp.toPx() }
        val fold = remember(open, folded) { SceneFold((open - folded).toFloat()) }
        val width = with(density) { maxWidth.toPx() }
        Column(Modifier.fillMaxSize().nestedScroll(fold)) {
            val palette = Arcade.palette
            val skyColor = ArtTones.sky(scene.colors, palette)
            Box(
                Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val height = (open - fold.folded).roundToInt()
                        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                        layout(placeable.width, height) { placeable.place(0, 0) }
                    }
                    .clipToBounds()
                    .drawBehind { drawRect(lerp(skyColor, palette.page, fold.fraction)) },
            ) {
                key(scene) { RisingPicture(
                    subject = scene to cast,
                    colors = scene.colors,
                    palette = palette,
                    time = rememberArtTime(),
                    width = width,
                    height = open.toFloat(),
                    scrolled = { fold.folded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(Alignment.Top, unbounded = true)
                        .height(with(density) { open.toDp() })
                        .graphicsLayer {
                            translationY = -fold.folded
                            alpha = (1f - fold.fraction * 1.3f).coerceIn(0f, 1f)
                        },
                ) { scene.picture(width, open.toFloat(), sky, palette, cast) } }
                Row(
                    Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .height(TITLE_HEIGHT)
                        .padding(start = if (onBack != null) 16.dp else 20.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (onBack != null) RoundIconButton(ActionIcon.PREVIOUS, tr("Back", "Retour"), onBack)
                    Column(Modifier.weight(1f)) {
                        Text(title, style = ArcadeType.Headline, color = Arcade.Text)
                        if (detail != null) detail() else if (subtitle != null) Text(subtitle, style = ArcadeType.Caption, color = Arcade.TextSoft, maxLines = 2)
                    }
                    action()
                }
            }
            content()
        }
    }
}

/** How much of a scene is folded away by the scroll of the content below it, in pixels, up to [most]. */
@Stable
private class SceneFold(private val most: Float) : NestedScrollConnection {
    var folded by mutableFloatStateOf(0f)
        private set

    val fraction: Float get() = if (most > 0f) folded / most else 0f

    private fun foldBy(amount: Float): Float {
        val before = folded
        folded = (folded + amount).coerceIn(0f, most)
        return folded - before
    }

    // Going down the page, the scene folds first; going up, it opens once the content is at its top.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0f) Offset(0f, -foldBy(-available.y)) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0f) Offset(0f, -foldBy(-available.y)) else Offset.Zero
}

private val TITLE_HEIGHT = 68.dp

/** A small living picture on a card, in the colours of world [world]. */
@Composable
internal fun Emblem(world: Int, modifier: Modifier = Modifier, size: Dp = 56.dp, picture: ArtBuilder.() -> Unit) {
    val colors = WorldColors.of(world)
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(ArtTones.sky(colors, Arcade.palette)),
    ) { ArtPicture(colors, Arcade.palette, Modifier.fillMaxSize(), picture) }
}
