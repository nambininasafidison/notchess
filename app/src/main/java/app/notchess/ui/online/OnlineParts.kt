package app.notchess.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Icons of the online screens, drawn like [app.notchess.ui.components.AppIcons]. */
object OnlineIcons {
    /** A globe: playing online. */
    val Globe by lazy {
        stroke(
            "globe",
            "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z",
            "M3 12h18",
            "M12 3c2.6 2.6 3.8 5.6 3.8 9s-1.2 6.4-3.8 9c-2.6-2.6-3.8-5.6-3.8-9s1.2-6.4 3.8-9z",
        )
    }

    /** An arrow into a tray: importing games. */
    val Import by lazy { stroke("import", "M12 3v12", "M7 10l5 5 5-5", "M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4") }

    /** Half a disc: a draw. */
    val Draw by lazy { stroke("draw", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0z", "M12 3v18", "M7.5 7.5v9M5 10v4") }

    private fun stroke(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            for (d in paths) {
                addPath(
                    pathData = addPathNodes(d),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}

/** A one-line text field for a chess.com or Lichess username. */
@Composable
fun UsernameField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDone: () -> Unit = {},
) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filterNot { it.isWhitespace() }.take(30)) },
        enabled = enabled,
        singleLine = true,
        textStyle = ArcadeType.Strong.copy(color = Arcade.Text),
        cursorBrush = SolidColor(Arcade.Coral),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .fillMaxWidth()
            .testTag("username"),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(shape)
                    .background(Arcade.Surface2)
                    .border(1.dp, Arcade.Line, shape)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = ArcadeType.Body, color = Arcade.Faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            }
        },
    )
}

/** A choice among a few, as a large tile (source of the games, time control, rated or casual). */
@Composable
fun ChoiceTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .height(if (detail != null) 60.dp else 48.dp)
            .clip(shape)
            .background(if (selected) Arcade.CobaltDeep else Arcade.Surface2)
            .border(if (selected) 2.dp else 1.dp, if (selected) Arcade.Cobalt else Arcade.Line, shape)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = ArcadeType.TitleSmall, color = if (selected) Arcade.Text else Arcade.TextSoft, maxLines = 1)
        if (detail != null) {
            Text(detail, style = ArcadeType.Caption, color = if (selected) Arcade.CobaltLight else Arcade.Muted, maxLines = 1)
        }
    }
}

/** Square icon badge, as on the "Play" cards. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color = Arcade.CobaltLight, background: Color = Arcade.Surface2) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** A short line of text with an icon, in a row (status lines, errors). */
@Composable
fun NoticeLine(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Text(text, style = ArcadeType.BodySmall, color = color)
    }
}

/**
 * Two buttons side by side when both labels fit, one above the other otherwise
 * (long French labels on a small phone). The buttons fill the width they are given.
 */
@Composable
fun ButtonPair(first: @Composable () -> Unit, second: @Composable () -> Unit, spacing: Dp = 10.dp) {
    Layout(content = { first(); second() }) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val width = constraints.maxWidth
        val half = (width - gap) / 2
        val fits = measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= half }
        if (fits) {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(half)) }
            layout(width, placeables.maxOf { it.height }) {
                placeables[0].place(0, 0)
                placeables[1].place(half + gap, 0)
            }
        } else {
            val placeables = measurables.map { it.measure(Constraints.fixedWidth(width)) }
            layout(width, placeables.sumOf { it.height } + gap) {
                placeables[0].place(0, 0)
                placeables[1].place(0, placeables[0].height + gap)
            }
        }
    }
}
