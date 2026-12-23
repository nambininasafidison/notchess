package app.notchess.ui.online

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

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
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = ArcadeType.Body, color = Arcade.Faint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            }
        },
    )
}

/** A choice among a few, as a large tile (source of the games, time control, opponent with its picture). */
@Composable
fun ChoiceTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    enabled: Boolean = true,
    icon: ActionIcon? = null,
) {
    Row(
        modifier
            .heightIn(min = if (detail != null) 64.dp else 48.dp)
            .clip(RoundedCornerShape(if (detail != null) 18.dp else 14.dp))
            .background(if (selected) Arcade.CobaltSoft else Arcade.Surface2)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = if (icon != null) 14.dp else 6.dp, vertical = if (detail != null) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) ActionPicture(icon, Modifier.size(38.dp), moves = selected)
        Column(
            if (icon != null) Modifier.weight(1f) else Modifier,
            horizontalAlignment = if (icon != null) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            Text(title, style = ArcadeType.TitleSmall, color = if (selected) Arcade.Text else Arcade.TextSoft, maxLines = 1)
            if (detail != null) {
                Text(detail, style = ArcadeType.Caption, color = if (selected) Arcade.CobaltInk else Arcade.Muted, maxLines = 2)
            }
        }
    }
}

/** A short line of text after its picture, in a row: how things stand, or what went wrong. */
@Composable
fun NoticeLine(text: String, color: Color, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, icon: ActionIcon? = null) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            ActionPicture(icon, Modifier.size(24.dp), moves = true)
        } else {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        }
        Text(text, style = ArcadeType.BodySmall, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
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
