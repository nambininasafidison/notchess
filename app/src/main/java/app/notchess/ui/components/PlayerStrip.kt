package app.notchess.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.notchess.core.Material
import app.notchess.core.PieceType
import app.notchess.core.Side
import app.notchess.core.play.ClockState
import app.notchess.core.play.MonotonicTime
import app.notchess.ui.board.PieceVectors
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import kotlinx.coroutines.delay

/** Height of a [PlayerStrip], for the room kept around the board. */
val PLAYER_STRIP_HEIGHT = 46.dp

/**
 * One player of a game, above or below the board as on chess sites: their colour, name and
 * rating, and their clock on the right when the game has one. [active]: their turn.
 */
@Composable
fun PlayerStrip(
    name: String,
    side: Side,
    modifier: Modifier = Modifier,
    rating: String? = null,
    /** A word after the name ("thinking…"), shown while it is their turn. */
    status: String? = null,
    clock: ClockState? = null,
    active: Boolean = false,
    /** The material on the board: the pieces this player is up, and "+N" when they lead. */
    material: Material? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(PLAYER_STRIP_HEIGHT)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(if (side == Side.WHITE) Arcade.BoardLight else Arcade.Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                if (side == Side.WHITE) PieceVectors.WhitePawn else PieceVectors.BlackPawn,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    name,
                    style = ArcadeType.Strong,
                    color = Arcade.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (rating != null) Text(rating, style = ArcadeType.Label, color = Arcade.Muted, maxLines = 1)
            }
            val showStatus = status != null && active
            val showMaterial = material != null && material.shows(side)
            if (showStatus || showMaterial) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showMaterial) MaterialLine(material!!, side)
                    if (showStatus) Text(status!!, style = ArcadeType.Caption, color = Arcade.CobaltLight, maxLines = 1)
                }
            }
        }
        if (clock != null) ClockFace(clock, side, active)
    }
}

/**
 * A player's time, counting down while it runs: minutes and seconds, tenths in the last ten
 * seconds; light while it runs, red when time is short.
 */
@Composable
fun ClockFace(clock: ClockState, side: Side, active: Boolean, modifier: Modifier = Modifier) {
    val running = clock.running == side
    var now by remember { mutableLongStateOf(MonotonicTime.now()) }
    LaunchedEffect(clock, running) {
        now = MonotonicTime.now()
        while (running) {
            delay(100)
            now = MonotonicTime.now()
        }
    }
    val left = clock.remaining(side, now)
    val low = left < 20_000
    val (background, ink) = when {
        running && low -> Arcade.Red to Color.White
        running -> Arcade.Text to Arcade.Ink
        low -> Arcade.Red.copy(alpha = 0.18f) to Arcade.RedLight
        else -> Arcade.Surface2 to (if (active) Arcade.Text else Arcade.TextSoft)
    }
    val text = clockText(left)
    val description = tr("Time left $text", "Temps restant $text")
    Text(
        text,
        style = ArcadeType.Title.copy(fontFeatureSettings = "tnum"),
        color = ink,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .widthIn(min = 92.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .testTag("clock-${side.name.lowercase()}")
            .semantics { contentDescription = description },
    )
}

/** "1:05:00", "4:59", "0:09.4". */
fun clockText(ms: Long): String {
    val clamped = ms.coerceAtLeast(0)
    if (clamped < 10_000) {
        val tenths = clamped / 100
        return "0:0${tenths / 10}.${tenths % 10}"
    }
    val seconds = (clamped + 999) / 1000
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}" else "$m:${s.toString().padStart(2, '0')}"
}

/** Whether [side] has anything to show: pieces up, or a lead. */
fun Material.shows(side: Side): Boolean = up(side).isNotEmpty() || lead(side) > 0

/**
 * Beside a player, as on chess sites: the opponent's pieces they are up (pieces of a kind
 * overlap), then "+N" when they lead.
 */
@Composable
fun MaterialLine(material: Material, side: Side, modifier: Modifier = Modifier) {
    val up = material.up(side)
    val lead = material.lead(side)
    if (up.isEmpty() && lead == 0) return
    val description = if (lead > 0) tr("Ahead by $lead", "$lead d'avance") else tr("Material even", "Matériel égal")
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        up.forEachIndexed { i, type ->
            // Pieces of a kind overlap; a small gap before the next kind.
            val sameNext = up.getOrNull(i + 1) == type
            Box(Modifier.width(if (sameNext) 7.dp else 17.dp), contentAlignment = Alignment.CenterStart) {
                Image(
                    pieceVector(type),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Arcade.TextSoft),
                    modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true).size(15.dp),
                )
            }
        }
        if (lead > 0) {
            Text(
                "+$lead",
                style = ArcadeType.Caption,
                color = Arcade.TextSoft,
                maxLines = 1,
                modifier = Modifier.padding(start = if (up.isEmpty()) 0.dp else 2.dp),
            )
        }
    }
}

/** A piece's outline, drawn in one colour beside the players. */
private fun pieceVector(type: PieceType) = when (type) {
    PieceType.QUEEN -> PieceVectors.WhiteQueen
    PieceType.ROOK -> PieceVectors.WhiteRook
    PieceType.BISHOP -> PieceVectors.WhiteBishop
    PieceType.KNIGHT -> PieceVectors.WhiteKnight
    PieceType.PAWN -> PieceVectors.WhitePawn
    PieceType.KING -> PieceVectors.WhiteKing
}
