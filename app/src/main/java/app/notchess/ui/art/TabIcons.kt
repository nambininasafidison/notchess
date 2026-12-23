package app.notchess.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/*
 * The icons of the tabs: small pictures of what each tab is for, in the colours of its
 * scene with a gold piece or mark in each. They are 100 units square and stay still, but
 * for a short move of their own when their tab is chosen.
 */

/** A tab's icon, in the colours of world [world]. [draw] ends its move, and rests, at time 1. */
internal enum class TabIcon(val world: Int, private val draw: ArtBuilder.() -> Unit) {
    JOURNEY(8, { world() }),
    PLAY(1, { swords() }),
    TACTICS(6, { puzzle() }),
    REVIEWS(3, { comingBack() }),
    COACH(7, { progress() }),
    ;

    /** The same bright tones on the light page and on the night. */
    fun picture(size: Float): Art =
        ArtBuilder(size / 100f, 100f, 100f, ArtTones.of(WorldColors.of(world), PagePalette.LIGHT)).apply(draw).build()
}

/** Draws [icon]; it plays its move each time it becomes [active], not when it first shows. */
@Composable
internal fun TabPicture(icon: TabIcon, modifier: Modifier = Modifier, active: Boolean = false) {
    val time = remember { Animatable(1f) }
    var wasActive by remember { mutableStateOf(active) }
    LaunchedEffect(active) {
        if (active && !wasActive) {
            time.snapTo(0f)
            time.animateTo(1f, tween(MOVE_MS, easing = LinearEasing))
        } else if (!active) {
            time.snapTo(1f)
        }
        wasActive = active
    }
    Spacer(
        modifier.drawWithCache {
            val art = icon.picture(size.minDimension)
            onDrawBehind { drawArt(art, time.value) }
        },
    )
}

private const val MOVE_MS = 760

// --- Moves, from time 0 to their rest at 1 -------------------------------------------------

/** The part of the move between [from] and [to], from 0 to 1. */
private fun part(time: Float, from: Float, to: Float): Float = ((time - from) / (to - from)).coerceIn(0f, 1f)

private fun slow(p: Float): Float = 1f - (1f - p).pow(3)

/** Up to 1 with a little overshoot. */
private fun spring(p: Float): Float = 1f + 2.2f * (p - 1f).pow(3) + 1.2f * (p - 1f).pow(2)

// --- The icons ---------------------------------------------------------------------------

/** A world of the journey: an island in the sky, its path up to a tower to take. */
private fun ArtBuilder.world() {
    group(motion = { t -> dy = u(6f) * sin(2 * PI * t).toFloat() * (1f - t) }) {
        // The rock under the land, lit from the left.
        poly(tones.dark, 9f, 66f, 91f, 66f, 80f, 80f, 68f, 84f, 58f, 99f, 47f, 88f, 33f, 91f, 24f, 78f, 14f, 75f)
        poly(tones.shade, 9f, 66f, 56f, 66f, 52f, 84f, 47f, 88f, 33f, 91f, 24f, 78f, 14f, 75f)
        oval(tones.shade, 50f, 66f, 45f, 14f)
        oval(tones.base, 50f, 63f, 45f, 14f)
        oval(tones.light, 43f, 60.5f, 33f, 8.6f)
        // The path.
        shape(GoldTones.gleam) {
            move(30f, 76.4f)
            curve(26f, 69f, 40f, 68.5f, 46f, 66f)
            curve(50f, 64f, 50f, 62f, 52f, 60f)
            line(62f, 60f)
            curve(61f, 66f, 58f, 69f, 52f, 71f)
            curve(46f, 73f, 42f, 73f, 42f, 77.4f)
            close()
        }
        for ((x, k) in listOf(20f to 1f, 85f to 0.8f)) {
            oval(tones.dark, x, 62f, 6f * k, 2f * k)
            oval(tones.shade, x, 50f, 8f * k, 11f * k)
            oval(tones.light, x - 1.6f, 48.6f, 5.4f * k, 8f * k)
        }
        // The flag goes up its mast once the tower is taken.
        box(tones.dark, 57f, 14f, 2.6f, 14f, 1f)
        group(motion = { t -> dy = u(12f) * (1f - spring(part(t, 0.35f, 0.85f))) }) { poly(tones.ember, 58f, 0f, 83f, 7f, 58f, 14f) }
        oval(tones.dark, 58f, 62f, 20f, 5f)
        at(57f, 63f, 0.55f) { piece(ArtPiece.ROOK, GoldTones) }
    }
}

/** Two swords crossed: a game is a duel. */
private fun ArtBuilder.swords() {
    // They draw apart, then clash.
    fun apart(t: Float): Float = 24f * sin(PI * part(t, 0f, 0.5f)).toFloat() - 5f * sin(PI * part(t, 0.5f, 0.75f)).toFloat()
    for (side in listOf(1f, -1f)) {
        group(50f, 49f, motion = { t -> turn = side * (45f + apart(t)) }) { sword(50f, 49f, lit = -side) }
    }
    group(50f, 49f, motion = { t ->
        val p = part(t, 0.46f, 0.86f)
        alpha = if (p <= 0f || p >= 1f) 0f else 1f - p * p
        scaleX = 0.5f + 0.9f * slow(p)
        scaleY = scaleX
        turn = 30f * p
    }) {
        shape(GoldTones.gleam) {
            for (i in 0 until 16) {
                val r = if (i % 2 == 0) 25f else 9f
                val x = 50f + r * cos(i * PI / 8).toFloat()
                val y = 49f + r * sin(i * PI / 8).toFloat()
                if (i == 0) move(x, y) else line(x, y)
            }
            close()
        }
    }
}

/** A sword pointing up, crossed by another at ([x], [y]); its [lit] side is the left (-1) or the right (1) one. */
private fun ArtBuilder.sword(x: Float, y: Float, lit: Float) {
    val tip = y - 61f
    val guard = y + 27f
    // The blade: its edge, its two faces and the groove between them.
    poly(tones.dark, x, tip - 3f, x + 10f, tip + 12f, x + 10f, guard, x - 10f, guard, x - 10f, tip + 12f)
    poly(tones.base, x, tip + 1f, x + 7.6f, tip + 12.6f, x + 7.6f, guard, x - 7.6f, guard, x - 7.6f, tip + 12.6f)
    poly(tones.gleam, x, tip + 1f, x, guard, x + 7.6f * lit, guard, x + 7.6f * lit, tip + 12.6f)
    box(tones.light, x, guard, 3.6f, 62f, 1.8f)
    // The grip and its bands, the pommel, the guard and its jewel.
    box(GoldTones.dark, x, guard + 21f, 9f, 20f, 2f)
    for (i in 0..1) box(GoldTones.shade, x, guard + 11.5f + 5.5f * i, 9f, 2.4f, 1f)
    oval(GoldTones.shade, x, guard + 23f, 8f)
    oval(GoldTones.base, x + 1.2f * lit, guard + 22.2f, 6f)
    box(GoldTones.shade, x, guard + 6f, 40f, 12f, 6f)
    box(GoldTones.base, x + 0.8f * lit, guard + 4.2f, 37f, 8.6f, 4.3f)
    oval(tones.ember, x, guard, 4.2f)
}

/** The last piece of a puzzle, about to fall into place. */
private fun ArtBuilder.puzzle() {
    jigsaw(tones.base, tones.shade, 3f, 45f, 51f, top = 1, right = -1, bottom = 0, left = 0)
    box(tones.light, 15.5f, 62f, 10f, 10f, 3.6f)
    group(74f, 30f, motion = { t ->
        val away = 1f - spring(part(t, 0.25f, 0.8f))
        val back = slow(part(t, 0f, 0.25f)) * if (t < 0.25f) 1f else 0f
        val k = if (t < 0.25f) back else away
        dx = u(8f) * k
        dy = -u(8f) * k
        turn = 13f + 16f * k
    }) {
        jigsaw(GoldTones.base, GoldTones.shade, 51f, 5f, 45f, top = 0, right = 0, bottom = 1, left = 1)
        box(GoldTones.gleam, 62f, 20.5f, 9f, 9f, 3.4f)
    }
}

/** A piece of a jigsaw, [s] wide from ([x], [y]), on its shaded edge: each side is flat (0), or has a knob (1) or a hole (-1). */
private fun ArtBuilder.jigsaw(face: Color, edge: Color, x: Float, y: Float, s: Float, top: Int, right: Int, bottom: Int, left: Int) {
    fun outline(dx: Float, dy: Float): ArtPath.() -> Unit = {
        val round = 0.09f
        var first = true
        // Along (ux, uy) from (ax, ay), the outside on the left.
        fun side(ax: Float, ay: Float, ux: Float, uy: Float, knob: Int) {
            fun px(t: Float, out: Float) = dx + ax + (ux * t + uy * out * knob) * s
            fun py(t: Float, out: Float) = dy + ay + (uy * t - ux * out * knob) * s
            if (first) move(px(round, 0f), py(round, 0f)) else curve(px(round * 0.4f, 0f), py(round * 0.4f, 0f), px(round * 0.4f, 0f), py(round * 0.4f, 0f), px(round, 0f), py(round, 0f))
            first = false
            if (knob != 0) {
                line(px(0.34f, 0f), py(0.34f, 0f))
                curve(px(0.44f, 0f), py(0.44f, 0f), px(0.43f, 0.07f), py(0.43f, 0.07f), px(0.39f, 0.12f), py(0.39f, 0.12f))
                curve(px(0.32f, 0.21f), py(0.32f, 0.21f), px(0.38f, 0.31f), py(0.38f, 0.31f), px(0.5f, 0.31f), py(0.5f, 0.31f))
                curve(px(0.62f, 0.31f), py(0.62f, 0.31f), px(0.68f, 0.21f), py(0.68f, 0.21f), px(0.61f, 0.12f), py(0.61f, 0.12f))
                curve(px(0.57f, 0.07f), py(0.57f, 0.07f), px(0.56f, 0f), py(0.56f, 0f), px(0.66f, 0f), py(0.66f, 0f))
            }
            line(px(1f - round, 0f), py(1f - round, 0f))
        }
        side(x, y, 1f, 0f, top)
        side(x + s, y, 0f, 1f, right)
        side(x + s, y + s, -1f, 0f, bottom)
        side(x, y + s, 0f, -1f, left)
        close()
    }
    shape(edge, outline(2.6f, 4.6f))
    shape(face, outline(0f, 0f))
}

/** A position that comes back: a pawn in an arrow going round. */
private fun ArtBuilder.comingBack() {
    group(50f, 52f, motion = { t -> turn = -360f * slow(part(t, 0f, 0.9f)) }) {
        // The arrow's edge stays below it all the way round.
        returning(tones.shade)
    }
    group(motion = { _ -> dy = -u(3.4f); dx = -u(1.2f) }) {
        group(50f, 52f, motion = { t -> turn = -360f * slow(part(t, 0f, 0.9f)) }) { returning(tones.base) }
    }
    group(50f, 75f, motion = { t -> dy = -u(8f) * sin(PI * part(t, 0.45f, 0.9f)).toFloat() }) {
        at(49.4f, 75f, 0.52f) { piece(ArtPiece.PAWN, GoldTones) }
    }
}

/** An arrow almost all the way round (50, 52), back to where it left. */
private fun ArtBuilder.returning(color: Color) = shape(color) {
    val inner = 32f
    val outer = 44f
    val tip = -132f
    val tail = 176f
    fun x(r: Float, degrees: Float) = 50f + r * cos(degrees * PI / 180).toFloat()
    fun y(r: Float, degrees: Float) = 52f + r * sin(degrees * PI / 180).toFloat()
    val steps = 44
    fun angle(i: Int) = tip + (tail - tip) * i / steps
    // The head, then the outer side, the round tail, and back along the inner side.
    move(x(38f, tip - 40f), y(38f, tip - 40f))
    line(x(56f, tip), y(56f, tip))
    for (i in 0..steps) line(x(outer, angle(i)), y(outer, angle(i)))
    curve(x(outer, tail + 9f), y(outer, tail + 9f), x(inner, tail + 12f), y(inner, tail + 12f), x(inner, tail), y(inner, tail))
    for (i in steps downTo 0) line(x(inner, angle(i)), y(inner, angle(i)))
    line(x(20f, tip), y(20f, tip))
    close()
}

/** Steps going up, and the king at the top. */
private fun ArtBuilder.progress() {
    val steps = listOf(16f to 19f, 46f to 31f, 78f to 43f)
    fun grown(t: Float, i: Int) = spring(part(t, i * 0.12f, i * 0.12f + 0.42f)).coerceAtLeast(0.02f)
    for ((i, step) in steps.withIndex()) {
        val (x, high) = step
        group(x, 97f, motion = { t -> scaleY = grown(t, i) }) {
            box(tones.shade, x + 1.4f, 97f, 27f, high, 5.5f)
            box(if (i == 0) tones.light else tones.base, x - 1.2f, 97f, 23.6f, high, 5.5f)
        }
    }
    group(77f, 55f, motion = { t ->
        // Carried up by its step, then a jump of joy.
        dy = u(43f) * (1f - grown(t, 2)) - u(9f) * sin(PI * part(t, 0.66f, 1f)).toFloat()
    }) { at(77f, 55f, 0.54f) { piece(ArtPiece.KING, GoldTones) } }
}
