package app.notchess.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import app.notchess.ui.PlatformBackHandler
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** Where [BoardArea] puts the board: its size, and whether it spans the screen. */
@Immutable
data class BoardSlot(val size: Dp, val fullWidth: Boolean) {
    /** Square corners when the board spans the screen, as on chess sites. */
    val corner: Dp get() = if (fullWidth) 0.dp else 10.dp
}

/**
 * The middle of a board screen, between its header and its [BoardActionBar]. The board spans
 * the whole width, without side margins, and the board with what goes above and below it
 * ([content]) stands in the middle of the screen. The board never scrolls: [reserve] is the
 * height this content needs besides the board, and if the content turns out taller, the
 * board gets smaller until everything fits. What cannot fit next to the board is shown
 * without it (a card over the screen, another screen).
 */
@Composable
fun ColumnScope.BoardArea(
    reserve: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(BoardSlot) -> Unit,
) {
    BoxWithConstraints(
        modifier
            .weight(1f)
            .fillMaxWidth()
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        // The height the content really takes besides the board, once measured.
        var measured by remember { mutableStateOf(0.dp) }
        val density = LocalDensity.current
        val size = min(maxWidth, maxHeight - max(reserve, measured)).coerceAtLeast(MIN_BOARD)
        val slot = BoardSlot(size, fullWidth = size >= maxWidth)
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.CenterVertically, unbounded = true)
                .onSizeChanged { measured = with(density) { it.height.toDp() } - size },
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content(slot)
        }
    }
}

/** The smallest board drawn: below it, the content around the board is cut instead. */
private val MIN_BOARD = 160.dp

/**
 * The tools of a board screen, along the bottom: icons alone, each in an equal share of the
 * width, right on the screen, without a bar of their own. [systemInsets] keeps them above the system
 * navigation bar, unless the screen already does.
 */
@Composable
fun BoardActionBar(
    modifier: Modifier = Modifier,
    systemInsets: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (systemInsets) Modifier.navigationBarsPadding() else Modifier)
            .padding(horizontal = 8.dp)
            .height(60.dp)
            .testTag("actions"),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * One tool of a [BoardActionBar]: its icon alone, on a soft rounded pill while it is on
 * ([highlight]: a hint shown, a game replaying). [label] is what screen readers say.
 */
@Composable
fun RowScope.BoardAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    highlight: Color? = null,
) {
    val on = enabled && highlight != null
    val color = when {
        !enabled -> Arcade.Faint.copy(alpha = 0.5f)
        highlight != null -> highlight
        else -> Arcade.TextSoft
    }
    val pill by animateColorAsState(if (on) Arcade.Surface2 else Color.Transparent, label = "action")
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(width = 64.dp, height = 44.dp)
                .clip(CircleShape)
                .background(pill)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        }
    }
}

/**
 * A tool said in words alone, in the middle of the bottom of a board screen ("skip this
 * puzzle", "I don't know"): for what a lone icon would not make clear.
 */
@Composable
fun BoardTextAction(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(60.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = ArcadeType.Strong,
            color = if (enabled) Arcade.TextSoft else Arcade.Faint.copy(alpha = 0.5f),
            maxLines = 1,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 10.dp),
        )
    }
}

/** Previous and next through the moves already played, never past the last one. */
@Composable
fun RowScope.BrowseActions(browsing: MoveBrowsing) {
    BoardAction(tr("Previous", "Précédent"), AppIcons.Back, browsing::back, enabled = browsing.canGoBack)
    BoardAction(tr("Next", "Suivant"), AppIcons.ChevronRight, browsing::forward, enabled = browsing.canGoForward)
}

/** "Options" in a [BoardActionBar]: what is used less often (resign, take back, flip…) waits in an [OptionsSheet]. */
@Composable
fun RowScope.OptionsAction(onClick: () -> Unit, enabled: Boolean = true) {
    BoardAction(tr("Options", "Options"), AppIcons.Menu, onClick, enabled = enabled)
}

/** One choice of an [OptionsSheet]; [danger] is for what ends the game. */
@Immutable
class BoardOption(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val danger: Boolean = false,
)

/**
 * The options of a board screen, in a card over the middle of the screen. Choosing one closes
 * the card first; a tap outside it or Back closes it too.
 */
@Composable
fun OptionsSheet(options: List<BoardOption>, onDismiss: () -> Unit) {
    PlatformBackHandler(enabled = true, onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = 40.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Arcade.Surface)
                // Taps inside the card stay inside.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(vertical = 10.dp)
                .testTag("options"),
        ) {
            for (option in options) OptionRow(option, onDismiss)
        }
    }
}

@Composable
private fun OptionRow(option: BoardOption, onDismiss: () -> Unit) {
    val color = when {
        !option.enabled -> Arcade.Faint.copy(alpha = 0.6f)
        option.danger -> Arcade.RedLight
        else -> Arcade.Text
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(enabled = option.enabled, role = Role.Button) {
                onDismiss()
                option.onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(option.label, style = ArcadeType.Strong, color = color, maxLines = 1)
    }
}

/**
 * A card over a board screen, for what does not fit next to the board (the end of a game, a
 * confirmation, a choice): the screen dims behind it and the board stays as it was. A tap
 * outside, Back or the close button ([closable]) calls [onDismiss]; with null, the card stays
 * until it is no longer shown.
 */
@Composable
fun BoardOverlay(
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** A close button above the card, for a card that is only read (the end of a game). */
    closable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    PlatformBackHandler(enabled = onDismiss != null) { onDismiss?.invoke() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                // Taps inside the card stay inside.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (closable && onDismiss != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    RoundIconButton(AppIcons.Close, tr("Close", "Fermer"), onDismiss)
                }
            }
            content()
        }
    }
}

/** The way on, as a large button at the end of a [BoardActionBar]: the next move, the summary… */
@Composable
fun RowScope.BoardPrimaryAction(label: String, onClick: () -> Unit, weight: Float = 1f, enabled: Boolean = true) {
    Box(
        Modifier
            .weight(weight)
            .fillMaxHeight()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        ArcadeButton(label, onClick, Modifier.fillMaxWidth(), enabled = enabled, height = 44.dp)
    }
}
