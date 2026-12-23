package app.notchess.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * "Arcade" surface: a colored face resting on a solid shadow.
 * When pressed, the face sinks into its shadow.
 */
@Composable
fun ArcadeSurface(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    color: Color,
    shadow: Color,
    shape: Shape,
    depth: Dp = 6.dp,
    contentDescription: String? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateDpAsState(if (pressed && onClick != null) depth else 0.dp, tween(70), label = "press")
    Box(modifier.padding(bottom = depth)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = depth)
                .clip(shape)
                .background(shadow),
        )
        var face = Modifier
            .offset(y = press)
            .clip(shape)
            .background(color)
        if (onClick != null) {
            face = face.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
        }
        if (contentDescription != null) {
            face = face.then(Modifier.semanticsLabel(contentDescription))
        }
        Box(face, contentAlignment = Alignment.Center) { content() }
    }
}

/** Primary button: large, colored, with its shadow. */
@Composable
fun ArcadeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ActionIcon? = null,
    color: Color = Arcade.Coral,
    shadow: Color = Arcade.CoralShadow,
    contentColor: Color = Arcade.OnCoral,
    enabled: Boolean = true,
    height: Dp = 52.dp,
) {
    val face = if (enabled) color else Arcade.Surface2
    val ink = if (enabled) contentColor else Arcade.Faint
    ArcadeSurface(
        onClick = if (enabled) onClick else null,
        modifier = modifier,
        color = face,
        shadow = if (enabled) shadow else Arcade.LockedShadow,
        shape = RoundedCornerShape(16.dp),
        depth = 4.dp,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                ActionPicture(icon, Modifier.size(24.dp), enabled = enabled, on = face.takeIf { enabled })
                Spacer(Modifier.width(9.dp))
            }
            Text(text, style = ArcadeType.Strong, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Secondary, understated button. */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ActionIcon? = null,
    height: Dp = 48.dp,
    color: Color = Arcade.Surface2,
    contentColor: Color = Arcade.Text,
) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            ActionPicture(icon, Modifier.size(24.dp), on = color.takeIf { contentColor == Color.White && color != Arcade.Surface2 })
            Spacer(Modifier.width(9.dp))
        }
        Text(text, style = ArcadeType.Strong, color = contentColor, maxLines = 1)
    }
}

/** Round navigation button (back, close). */
@Composable
fun RoundIconButton(
    icon: ActionIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Arcade.Surface,
) {
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .clickable(role = Role.Button, onClick = onClick)
            .semanticsLabel(contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        ActionPicture(icon, Modifier.size(24.dp))
    }
}

/** Content card on a "surface" background. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Arcade.Surface)
            .padding(horizontal = PANEL_SIDE, vertical = PANEL_TOP),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** The room around a [Panel]'s content. */
internal val PANEL_SIDE = 16.dp
internal val PANEL_TOP = 14.dp

/** Small rounded label. */
@Composable
fun Chip(text: String, modifier: Modifier = Modifier, color: Color = Arcade.CobaltSoft, contentColor: Color = Arcade.Text, dot: Color? = null) {
    Row(
        modifier
            .height(30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(color)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot != null) Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(dot))
        Text(text, style = ArcadeType.Label, color = contentColor, maxLines = 1)
    }
}

/** Rounded progress bar. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = Arcade.Cobalt, track: Color = Arcade.Surface2) {
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
    }
}

/** Number with thousands grouped for the current language ("1,184" / "1 184"). */
@Composable
@ReadOnlyComposable
fun formatNumber(value: Int): String = LocalLanguage.current.formatNumber(value)

/** The name of a part of a page, beside its picture. */
@Composable
fun SectionLabel(icon: ActionIcon, text: String, modifier: Modifier = Modifier, color: Color = Arcade.CobaltInk) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        ActionPicture(icon, Modifier.size(24.dp))
        Text(text, style = ArcadeType.Label, color = color)
    }
}

/** What a list or a page has to say when it has nothing to show, beside a picture. */
@Composable
fun PictureNote(icon: ActionIcon, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Arcade.Surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ActionPicture(icon, Modifier.size(42.dp), moves = true)
        Text(text, style = ArcadeType.BodySmall, color = Arcade.TextSoft, modifier = Modifier.weight(1f))
    }
}
