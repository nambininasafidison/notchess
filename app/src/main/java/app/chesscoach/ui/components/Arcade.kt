package app.chesscoach.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.chesscoach.ui.theme.Arcade
import app.chesscoach.ui.theme.ArcadeType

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
    border: Color? = null,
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
        if (border != null) face = face.border(2.dp, border, shape)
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
    icon: ImageVector? = null,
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
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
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
    icon: ImageVector? = null,
    height: Dp = 48.dp,
) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(Arcade.Surface2)
            .border(1.dp, Arcade.Line, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Arcade.TextSoft, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = ArcadeType.Strong, color = Arcade.Text, maxLines = 1)
    }
}

/** Round navigation button (back, close). */
@Composable
fun RoundIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Arcade.Surface)
            .clickable(role = Role.Button, onClick = onClick)
            .semanticsLabel(contentDescription),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Arcade.TextSoft, modifier = Modifier.size(20.dp))
    }
}

/** Content card on a "surface" background. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Arcade.Surface)
            .then(if (accent != null) Modifier.topAccent(accent) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** Small rounded label. */
@Composable
fun Chip(text: String, modifier: Modifier = Modifier, color: Color = Arcade.CobaltDeep, contentColor: Color = Color(0xFFC7D0FF), dot: Color? = null) {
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
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = Arcade.Cobalt) {
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Arcade.Surface2),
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

/** Number with a no-break space as thousands separator ("1 184"). */
fun formatNumber(value: Int): String {
    val digits = kotlin.math.abs(value).toString()
    // Regular no-break space: the Unbounded font has no thin space.
    val grouped = digits.reversed().chunked(3).joinToString("\u00A0").reversed()
    return if (value < 0) "−$grouped" else grouped
}
