package app.notchess.ui.board

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/*
 * Where things go on a board so that none hides another: the arrow from one square to the
 * next, and the badge, in whichever corner of its square the arrows leave free. Lengths
 * are in squares.
 */

/** How wide a badge is. */
internal const val BADGE_SIZE = 0.72f

/** How far a badge's centre is from its square's, each way; a little farther where the board's edge leaves less room. */
private val BADGE_REACHES = listOf(0.4f, 0.52f, 0.65f)

/** An arrow between the centres [a] and [b] of two squares [sq] wide: where it starts, how long it is, how wide at each point. */
internal class ArrowTrack(a: Offset, b: Offset, private val sq: Float) {
    private val whole = hypot(b.x - a.x, b.y - a.y)
    val ux = if (whole > 0f) (b.x - a.x) / whole else 0f
    val uy = if (whole > 0f) (b.y - a.y) / whole else 0f
    private val start = Offset(a.x + ux * sq * 0.3f, a.y + uy * sq * 0.3f)
    val length = max(0f, whole - sq * 0.46f)

    /** The point [along] the arrow, [aside] of it. */
    fun at(along: Float, aside: Float) = Offset(start.x + ux * along - uy * aside, start.y + uy * along + ux * aside)

    /** The head's length once the arrow is [flown] long. */
    fun head(flown: Float = length) = min(sq * 0.5f, flown * 0.62f)

    /** How far a disc of radius [r] around [center] goes over the arrow; negative when it is clear of it. */
    fun covered(center: Offset, r: Float): Float {
        if (length <= 0f) return -Float.MAX_VALUE
        val head = head()
        var most = -Float.MAX_VALUE
        for (i in 0..SAMPLES) {
            val along = length * i / SAMPLES
            val left = length - along
            val half = if (left < head) WING * left else sq * (0.03f + 0.085f * along / length)
            val p = at(along, 0f)
            most = max(most, r + half - hypot(p.x - center.x, p.y - center.y))
        }
        return most
    }

    companion object {
        /** The head's half width for its length. */
        const val WING = 0.64f
        private const val SAMPLES = 48
    }
}

/**
 * The centre of a badge on the square at [square] (its top left corner, [sq] wide) of a
 * board [board] wide: its top right corner, or the first one round it that is clear of
 * the [arrows] and of the badges already [placed], or else the one that hides the least.
 */
internal fun badgeCenter(square: Offset, sq: Float, board: Float, arrows: List<ArrowTrack>, placed: List<Offset>): Offset {
    val r = sq * BADGE_SIZE / 2
    val center = Offset(square.x + sq / 2, square.y + sq / 2)
    val corners = BADGE_REACHES.flatMap { reach ->
        listOf(1f to -1f, -1f to -1f, 1f to 1f, -1f to 1f).map { (dx, dy) ->
            Offset(
                (center.x + dx * sq * reach).coerceIn(r, board - r),
                (center.y + dy * sq * reach).coerceIn(r, board - r),
            )
        }
    }
    fun hidden(corner: Offset): Float {
        val byArrows = arrows.sumOf { max(0f, it.covered(corner, r)).toDouble() }
        val byBadges = placed.sumOf { max(0f, 2 * r - hypot(it.x - corner.x, it.y - corner.y)).toDouble() }
        return (byArrows + byBadges).toFloat()
    }
    return corners.minBy(::hidden)
}
