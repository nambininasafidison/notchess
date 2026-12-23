package app.notchess.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.ArtBuilder
import app.notchess.ui.art.ArtPicture
import app.notchess.ui.art.ArtPiece
import app.notchess.ui.art.ArtTones
import app.notchess.ui.art.setback
import app.notchess.ui.art.triumph
import app.notchess.ui.art.truce
import app.notchess.ui.art.vista
import app.notchess.ui.art.world
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.WorldColors

/** What a game came to, for its picture. */
internal enum class GameEnding(val world: Int) {
    WIN(4), LOSS(1), DRAW(3);

    fun draw(builder: ArtBuilder, piece: ArtPiece) = with(builder) {
        // The title stands on the left.
        val x = maxOf(cx, w - 58f)
        when (this@GameEnding) {
            WIN -> triumph(piece, x)
            LOSS -> setback(piece, x)
            DRAW -> truce(x)
        }
    }

    companion object {
        /** From the player's score: 1, 0 or one half. */
        fun of(score: Double): GameEnding = when (score) {
            1.0 -> WIN
            0.0 -> LOSS
            else -> DRAW
        }
    }
}

/** At the top of a [Panel], up to its edges: the end of the game in a picture, [title] and [detail] over its sky. */
@Composable
internal fun EndingHeader(ending: GameEnding, title: String, color: Color, detail: String? = null, piece: ArtPiece = ArtPiece.KING) {
    PanelPicture(ending.world, 112.dp, { ending.draw(this, piece) }) {
        Column(Modifier.fillMaxWidth(0.62f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = ArcadeType.Headline, color = color)
            if (detail != null) Text(detail, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
        }
    }
}

/** At the top of a [Panel]: what is asked or what happened, [title] and [detail], beside its [icon] in the open country of its world. */
@Composable
internal fun MomentHeader(icon: ActionIcon, title: String, detail: String? = null, height: Dp = 120.dp) {
    PanelPicture(icon.world, height, { vista(w - 54f) }) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth(0.64f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = ArcadeType.TitleSmall, color = Arcade.Text)
                if (detail != null) Text(detail, style = ArcadeType.BodySmall, color = Arcade.TextSoft)
            }
            ActionPicture(icon, Modifier.align(Alignment.CenterEnd).offset(x = -(height * 0.54f - 36.dp - PANEL_SIDE)).size(72.dp), moves = true)
        }
    }
}

/** A picture at the top of a [Panel], [height] tall, up to its edges and melting into it; [content] over it. */
@Composable
internal fun PanelPicture(world: Int, height: Dp, picture: ArtBuilder.() -> Unit, content: @Composable () -> Unit = {}) {
    val colors = WorldColors.of(world)
    // The picture stands on the panel rather than on the page.
    val palette = Arcade.palette.let { it.copy(page = it.surface) }
    Box(
        Modifier
            .layout { measurable, constraints ->
                val side = PANEL_SIDE.roundToPx()
                val top = PANEL_TOP.roundToPx()
                val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + 2 * side, maxWidth = constraints.maxWidth + 2 * side))
                layout(constraints.maxWidth, placeable.height - top) { placeable.place(-side, -top) }
            }
            .height(height)
            .background(ArtTones.sky(colors, palette)),
        contentAlignment = Alignment.TopStart,
    ) {
        ArtPicture(colors, palette, Modifier.fillMaxSize(), picture)
        Box(Modifier.padding(horizontal = PANEL_SIDE, vertical = PANEL_TOP)) { content() }
    }
}
