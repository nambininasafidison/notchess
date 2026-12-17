package app.notchess.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notchess.core.Move
import app.notchess.core.PlayedMove
import app.notchess.core.Position
import app.notchess.core.Side
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * The earlier position the player is looking at, or the live one.
 *
 * [shown] is the index of the move the board stands after (-1: before the first move), or
 * null for the live position. Only moves already played can be shown.
 */
@Stable
class MoveBrowsing internal constructor(val shown: Int?, private val onShow: (Int?) -> Unit) {
    val active: Boolean get() = shown != null

    fun show(ply: Int?) = onShow(ply)

    /** Back to the live position. */
    fun live() = onShow(null)
}

/**
 * What the player looks at among [moveCount] moves. Forgotten as soon as a move is played or
 * taken back: the board never stays on an old position by surprise.
 */
@Composable
fun rememberMoveBrowsing(moveCount: Int): MoveBrowsing {
    var ply by rememberSaveable { mutableStateOf<Int?>(null) }
    var at by rememberSaveable { mutableStateOf(moveCount) }
    if (at != moveCount) {
        SideEffect {
            ply = null
            at = moveCount
        }
    }
    // The last move's position is the live one; nothing after it exists yet.
    val shown = ply?.takeIf { at == moveCount && it >= -1 && it < moveCount - 1 }
    return MoveBrowsing(shown) { target ->
        ply = target?.takeIf { it < moveCount - 1 }?.coerceAtLeast(-1)
        at = moveCount
    }
}

/** The position after move [ply] (-1: before the first move), or null for the live position. */
fun List<PlayedMove>.positionAfter(ply: Int?): Position? = when {
    ply == null -> null
    ply < 0 -> firstOrNull()?.before
    else -> getOrNull(ply)?.after
}

/** The move that led to the position after [ply], to highlight it on the board. */
fun List<PlayedMove>.moveAt(ply: Int): Move? = getOrNull(ply)?.move

/**
 * The moves played, in the player's notation, between ◀ and ▶ to look back at the earlier
 * positions and forward again up to the last move played. A tap on a move shows it too.
 * Only the moves scroll sideways; [emptyHint] wraps when there is no move yet.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BrowsableMoveList(
    moves: List<PlayedMove>,
    browsing: MoveBrowsing,
    emptyHint: String,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    liveLabel: String = tr("Back to the game", "Revenir à la partie"),
) {
    if (moves.isEmpty()) {
        MoveListHint(emptyHint, minHeight = height, modifier = modifier)
        return
    }
    val shown = browsing.shown
    val highlighted = shown ?: moves.lastIndex
    val show = { ply: Int -> browsing.show(ply.takeIf { it < moves.lastIndex }) }
    val scroll = rememberScrollState()
    val requester = remember { BringIntoViewRequester() }
    val notation = LocalLanguage.current.notation
    LaunchedEffect(highlighted, moves.size) {
        withFrameNanos { }
        when {
            shown == null -> scroll.animateScrollTo(scroll.maxValue)
            highlighted < 0 -> scroll.animateScrollTo(0)
            else -> requester.bringIntoView()
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .testTag("moves")
            .semantics { stateDescription = "shown=${shown ?: "live"}/${moves.size}" },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(height),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StepButton(AppIcons.Back, tr("Previous move", "Coup précédent"), enabled = shown != -1) { show(highlighted - 1) }
            Row(
                Modifier
                    .weight(1f)
                    .horizontalScroll(scroll),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                moves.forEachIndexed { i, pm ->
                    if (pm.side == Side.WHITE || i == 0) {
                        Text(
                            if (pm.side == Side.WHITE) "${pm.moveNumber}." else "${pm.moveNumber}…",
                            style = ArcadeType.BodySmall,
                            color = Arcade.Faint,
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }
                    val current = i == highlighted
                    val background = when {
                        !current -> null
                        shown == null -> Arcade.Cobalt
                        else -> Arcade.Yellow
                    }
                    Text(
                        pm.san(notation),
                        style = ArcadeType.BodySmall.copy(fontWeight = if (current) FontWeight.Bold else FontWeight.Normal),
                        color = when {
                            !current -> Arcade.TextSoft
                            shown == null -> Arcade.Text
                            else -> Arcade.OnYellow
                        },
                        modifier = Modifier
                            .then(if (current) Modifier.bringIntoViewRequester(requester) else Modifier)
                            .clip(RoundedCornerShape(8.dp))
                            .then(if (background != null) Modifier.background(background) else Modifier)
                            .clickable(role = Role.Button) { show(i) }
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            StepButton(AppIcons.ChevronRight, tr("Next move", "Coup suivant"), enabled = shown != null) { show(highlighted + 1) }
        }
        if (shown != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    tr("You're looking at an earlier position.", "Tu revois une position passée."),
                    style = ArcadeType.Caption,
                    color = Arcade.Yellow,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    Modifier
                        .heightIn(min = 32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Arcade.Surface2)
                        .clickable(role = Role.Button, onClick = browsing::live)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(liveLabel, style = ArcadeType.Label, color = Arcade.Text)
                    Icon(AppIcons.Last, contentDescription = null, tint = Arcade.TextSoft, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Arcade.Surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) Arcade.TextSoft else Arcade.Faint.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
    }
}
