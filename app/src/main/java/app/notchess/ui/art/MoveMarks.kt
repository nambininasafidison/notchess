package app.notchess.ui.art

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.notchess.core.coach.MoveQuality
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * What a move is worth, by the signs and colours every player knows: "!!", "!", the star,
 * the thumb, the tick, the book, "?!", "?", the cross and "??", in relief on a round medal.
 * 100 units square.
 */

/** The mark of a move, on the board's corner of a square and beside the move elsewhere. */
enum class MoveMark(internal val face: Color, internal val draw: ArtBuilder.(MarkTones) -> Unit) {
    BRILLIANT(Color(0xFF12B5C9), { medal(it) { signs(it, Color.White, 0.98f, EXCLAIM, EXCLAIM) } }),
    GREAT(Color(0xFF4A82F0), { medal(it) { signs(it, Color.White, 1.08f, EXCLAIM) } }),
    BEST(Color(0xFF3BB04A), { medal(it) { whiteStar(it) } }),
    EXCELLENT(Color(0xFF3BB04A), { medal(it) { thumb(it) } }),
    GOOD(Color(0xFF73A883), { medal(it) { check(it) } }),
    BOOK(Color(0xFFA9774A), { medal(it) { openBook(it) } }),
    INACCURACY(Color(0xFFF7BC1E), { medal(it) { signs(it, Color(0xFF3A2503), 0.94f, ASK, EXCLAIM) } }),
    MISTAKE(Color(0xFFFF8A2B), { medal(it) { signs(it, Color.White, 1.08f, ASK) } }),
    MISS(Color(0xFFEE5B7E), { medal(it) { crossed(it) } }),
    BLUNDER(Color(0xFFE8323C), { medal(it) { signs(it, Color.White, 0.94f, ASK, ASK) } }),

    /** The answer to a position: found, or not this one. */
    RIGHT(Color(0xFF3BB04A), { medal(it) { check(it) } }),
    WRONG(Color(0xFFE8323C), { medal(it) { crossed(it) } }),
    ;

    /** The mark [size] pixels wide; with a [rim], in a white edge that parts it from the pieces. */
    internal fun picture(size: Float, rim: Boolean): Art =
        ArtBuilder(size / 100f, 100f, 100f, neutral).apply { draw(MarkTones(face, rim)) }.build()

    companion object {
        private val neutral = ArtTones.of(WorldColors.of(1), PagePalette.LIGHT)

        fun of(quality: MoveQuality): MoveMark = when (quality) {
            MoveQuality.BRILLIANT -> BRILLIANT
            MoveQuality.GREAT -> GREAT
            MoveQuality.BEST -> BEST
            MoveQuality.EXCELLENT -> EXCELLENT
            MoveQuality.GOOD -> GOOD
            MoveQuality.BOOK -> BOOK
            MoveQuality.INACCURACY -> INACCURACY
            MoveQuality.MISTAKE -> MISTAKE
            MoveQuality.MISS -> MISS
            MoveQuality.BLUNDER -> BLUNDER
        }
    }
}

/** The tones of a mark, from its [face]. */
internal class MarkTones(val face: Color, val rim: Boolean) {
    val gleam = lerp(face, Color.White, 0.72f)
    val light = lerp(face, Color.White, 0.28f)
    val shade = lerp(face, Color(0xFF14082A), 0.2f)
    val dark = lerp(face, Color(0xFF14082A), 0.5f)
}

/** [mark] beside a move, in a list or on a card. */
@Composable
fun MoveMarkPicture(mark: MoveMark, modifier: Modifier = Modifier, description: String? = null) {
    Spacer(
        modifier
            .semantics { if (description != null) contentDescription = description }
            .drawWithCache {
                val art = mark.picture(size.minDimension, rim = false)
                onDrawBehind { drawArt(art, 1f) }
            },
    )
}

/** Draws [mark] on a board, [size] wide around [center]; it springs up as [shown] goes from 0 to 1. */
internal fun DrawScope.drawMoveMark(art: Art, center: Offset, size: Float, shown: Float) {
    if (shown <= 0f) return
    val scale = springing(shown).coerceAtLeast(0.01f)
    withTransform({
        translate(center.x - size / 2, center.y - size / 2)
        scale(scale, scale, pivot = Offset(size / 2, size / 2))
    }) { drawArt(art, 1f) }
}

// --- The medal ---------------------------------------------------------------------------

/** A round medal: its rim on a board, its edge below, its shaded face, then the lit one, under [sign]. */
private fun ArtBuilder.medal(tones: MarkTones, sign: ArtBuilder.() -> Unit) {
    val k = if (tones.rim) 0.84f else 1f
    group(50f, 50f, motion = { _ -> scaleX = k; scaleY = k }) {
        if (tones.rim) {
            oval(Color(0x59000000), 50f, 55f, 56f)
            oval(Color.White, 50f, 50f, 56f)
        }
        oval(tones.dark, 50f, 52f, 47f)
        oval(tones.shade, 50f, 49f, 47f)
        oval(tones.face, 48.6f, 47.4f, 43.4f)
        // The light on its top left.
        shape(tones.light) {
            val steps = 16
            fun a(i: Int) = (176f + 92f * i / steps) * PI / 180
            for (i in 0..steps) {
                val x = 48.6f + 41f * cos(a(i)).toFloat()
                val y = 47.4f + 41f * sin(a(i)).toFloat()
                if (i == 0) move(x, y) else line(x, y)
            }
            for (i in steps downTo 0) {
                val r = 41f - 6f * sin(PI * i / steps).toFloat()
                line(48.6f + r * cos(a(i)).toFloat(), 47.4f + r * sin(a(i)).toFloat())
            }
            close()
        }
        sign()
    }
}

// --- Signs -------------------------------------------------------------------------------

private const val EXCLAIM = '!'
private const val ASK = '?'

/** One or two signs, [k] times their size, in [ink] over their shadow. */
private fun ArtBuilder.signs(tones: MarkTones, ink: Color, k: Float, vararg marks: Char) {
    val widths = marks.map { (if (it == ASK) 42f else 19f) * k * (if (marks.size > 1) 0.78f else 1f) }
    val gap = 5f
    fun row(color: Color, dy: Float) {
        var left = 50f - (widths.sum() + gap * (marks.size - 1)) / 2
        for ((i, mark) in marks.withIndex()) {
            at(left + widths[i] / 2, 50f + dy, k * (if (marks.size > 1) 0.86f else 1f)) { if (mark == ASK) ask(color, marks.size > 1) else exclaim(color) }
            left += widths[i] + gap
        }
    }
    if (ink == Color.White) row(tones.dark, 4f)
    row(ink, 0f)
}

/** An exclamation mark around (0, 0), 64 units tall. */
private fun ArtBuilder.exclaim(color: Color) = shape(color) {
    rounded(-9f, -33f, 7f, 9f, -33f, 7f, 6f, 11f, 4f, -6f, 11f, 4f)
    oval(0f, 24f, 8.6f)
}

/** A question mark around (0, 0), 64 units tall; [narrow] beside another sign. */
private fun ArtBuilder.ask(color: Color, narrow: Boolean) = shape(color) {
    val k = if (narrow) 0.9f else 1f
    move(-21f * k, -13f)
    curve(-22f * k, -41f, 23f * k, -43f, 22.5f * k, -14f)
    curve(22f * k, 2f, 7.6f, 0f, 7.6f, 11f)
    line(-7.6f, 11f)
    curve(-8f, -6f, 7.6f * k, -5f, 7.6f * k, -14f)
    curve(7.6f * k, -25f, -7f * k, -25f, -7f * k, -12f)
    curve(-8f * k, -6f, -21f * k, -7f, -21f * k, -13f)
    close()
    oval(0f, 24f, 8.6f)
}

private fun ArtBuilder.whiteStar(tones: MarkTones) {
    fun one(color: Color, dy: Float) = shape(color) {
        val xyr = FloatArray(30)
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) 34f else 16f
            val a = PI * i / 5 - PI / 2
            xyr[i * 3] = 50f + r * cos(a).toFloat()
            xyr[i * 3 + 1] = 49.5f + dy + r * sin(a).toFloat()
            xyr[i * 3 + 2] = if (i % 2 == 0) 5f else 2f
        }
        rounded(*xyr)
    }
    one(tones.dark, 4f)
    one(Color.White, 0f)
}

private fun ArtBuilder.check(tones: MarkTones) = group(50f, 50f, motion = { _ -> scaleX = 0.78f; scaleY = 0.78f; dy = -u(2f) }) { tick(Color.White, tones.dark) }

private fun ArtBuilder.crossed(tones: MarkTones) {
    for ((dy, color) in listOf(4f to tones.dark, 0f to Color.White)) for (turned in listOf(45f, -45f)) {
        group(50f, 48.5f, motion = { _ -> turn = turned; this.dy = u(dy) }) { box(color, 50f, 81.5f, 15f, 66f, 6f) }
    }
}

private fun ArtBuilder.thumb(tones: MarkTones) {
    fun hand(color: Color, dy: Float) = shape(color) {
        rounded(19f, 44f + dy, 4f, 33f, 44f + dy, 4f, 33f, 77f + dy, 4f, 19f, 77f + dy, 4f)
        rounded(37f, 47f + dy, 3f, 47f, 33f + dy, 4f, 49f, 15f + dy, 5f, 62f, 15f + dy, 9f, 64f, 32f + dy, 5f, 61f, 41f + dy, 2f, 82f, 41f + dy, 9f, 76f, 77f + dy, 10f, 44f, 77f + dy, 4f, 37f, 73f + dy, 3f)
    }
    hand(tones.dark, 4f)
    hand(Color.White, 0f)
}

private fun ArtBuilder.openBook(tones: MarkTones) {
    fun page(side: Float, color: Color, dy: Float) = shape(color) {
        move(50f + side * 2f, 32f + dy)
        curve(50f + side * 12f, 23f + dy, 50f + side * 24f, 22f + dy, 50f + side * 32f, 25f + dy)
        line(50f + side * 32f, 69f + dy)
        curve(50f + side * 24f, 66f + dy, 50f + side * 12f, 67f + dy, 50f + side * 2f, 76f + dy)
        close()
    }
    for (side in listOf(-1f, 1f)) page(side, tones.dark, 4f)
    page(-1f, Color.White, 0f)
    page(1f, tones.gleam, 0f)
    for (side in listOf(-1f, 1f)) for (i in 0 until 2) {
        val y = 41f + 13f * i
        shape(if (side < 0) tones.light else tones.face) { rounded(50f + side * 9f, y, 2f, 50f + side * 25f, y - 6f, 2f, 50f + side * 25f, y, 2f, 50f + side * 9f, y + 6f, 2f) }
    }
}
