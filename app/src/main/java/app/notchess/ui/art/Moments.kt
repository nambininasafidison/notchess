package app.notchess.ui.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/*
 * The moments between two moves: the options of a game, a question, a wait. Each is 100
 * units tall and stands at [x], on the right of the words, or in the middle.
 */

private fun lap(time: Float, times: Int, phase: Float = 0f): Float = (time * times + phase).let { it - floor(it) }

private fun smooth(p: Float): Float = p * p * (3f - 2f * p)

/** Open country under a bright disc: the ground of a question, whose own picture stands on it. */
internal fun ArtBuilder.vista(x: Float = cx) {
    stars(30, 611)
    oval(tones.far, x, 47f, 44f)
    oval(tones.halo, x, 47f, 36f)
    hills(tones.far, 84f, 5f, 2.2f, 0.7f)
    hills(tones.mid, 91f, 3.4f, 1.7f, 2f)
    glints(x, 44f, 50f, 34f, 7, 61, tones.warm, 3.6f)
    mist(97f)
}

/** The game waits: two kings on either side of the clock. */
internal fun ArtBuilder.interlude(x: Float = maxOf(cx, w - 92f)) {
    stars(34, 621)
    cloud(x + 58f, 20f, 22f, laps = 2)
    oval(tones.far, x, 50f, 46f)
    oval(tones.halo, x, 50f, 38f)
    hills(tones.far, 82f, 5f, 2.2f, 0.7f)
    hills(tones.mid, 88f, 3.4f, 1.7f, 2f)
    gameClock(x, 93f, 54f)
    for (side in listOf(-1f, 1f)) {
        val px = x + side * 50f
        oval(lerp(tones.mid, tones.dark, 0.3f), px, 93.4f, 13f, 2.2f)
        group(px, 93f, motion = { t -> turn = side * 3f * wave(t, 3, side * 0.2f) }) {
            statue(if (side < 0) ArtPiece.KING else ArtPiece.QUEEN, px, 93f, 58f, plinth = false, colors = if (side < 0) GoldTones else PieceTones(tones))
        }
    }
    mist(98f)
}

/** A clock for two, [cw] wide, standing on [y]: one side runs, then the other. */
private fun ArtBuilder.gameClock(x: Float, y: Float, cw: Float) {
    val h = cw * 0.62f
    val r = cw * 0.19f
    val dial = y - h * 0.5f
    /** Which side runs: -1 or 1, going over in a short move. */
    fun side(t: Float): Float {
        val p = lap(t, 4)
        return if (p < 0.5f) 1f - 2f * smooth((p / 0.05f).coerceAtMost(1f)) else -1f + 2f * smooth(((p - 0.5f) / 0.05f).coerceAtMost(1f))
    }
    group(x, y - h, motion = { t -> turn = 7f * side(t) }) {
        for (s in listOf(-1f, 1f)) box(tones.dark, x + s * cw * 0.24f, y - h - 0.5f, cw * 0.1f, 6f, 2f)
        box(tones.dark, x, y - h - 4f, cw * 0.72f, 4.6f, 2.3f)
        box(tones.warm, x, y - h - 5f, cw * 0.72f, 3.4f, 1.7f)
    }
    for (s in listOf(-1f, 1f)) box(tones.dark, x + s * cw * 0.36f, y + 1f, cw * 0.14f, 5f, 2f)
    box(tones.dark, x, y - 1f, cw, h, 8f)
    box(tones.shade, x, y - 3f, cw, h - 2f, 8f)
    box(tones.base, x - 1f, y - 4.4f, cw - 3f, h - 4.6f, 7f)
    box(tones.light, x - cw * 0.1f, y - h + 5.6f, cw * 0.6f, 2f, 1f)
    for (s in listOf(-1f, 1f)) {
        val dx = x + s * cw * 0.24f
        oval(tones.dark, dx, dial + 1f, r + 1.6f)
        oval(tones.gleam, dx, dial, r)
        for (i in 0 until 12) {
            val a = i * PI / 6
            oval(tones.shade, dx + (cos(a) * r * 0.78f).toFloat(), dial + (sin(a) * r * 0.78f).toFloat(), if (i % 3 == 0) 0.95f else 0.5f)
        }
        // Only the hand of the side to move goes round.
        group(dx, dial, motion = { t ->
            val p = lap(t, 4)
            val mine = if (s < 0) p.coerceAtMost(0.5f) * 2f else (p - 0.5f).coerceAtLeast(0f) * 2f
            turn = 360f * floor(mine * 12f) / 12f
        }) { box(tones.ember, dx, dial + 1f, 1.8f, r * 0.8f, 0.9f) }
        box(tones.dark, dx, dial + 0.8f, 1.8f, r * 0.5f, 0.9f)
        oval(tones.dark, dx, dial, 1.7f)
    }
}

/** Waiting for someone: the player's pawn beside the sand, and who may come on the other side. */
internal fun ArtBuilder.rendezvous(x: Float = cx) {
    stars(34, 631)
    cloud(x - 88f, 30f, 26f)
    cloud(x + 84f, 22f, 24f, laps = 2)
    oval(tones.far, x, 48f, 44f)
    oval(tones.halo, x, 48f, 36f)
    hills(tones.far, 82f, 5f, 2.2f, 0.7f)
    hills(tones.mid, 89f, 3.4f, 1.7f, 2f)
    hourglass(x, 55f, 74f)
    fun shadow(px: Float) = oval(lerp(tones.mid, tones.dark, 0.3f), px, 93.4f, 12f, 2.1f)
    shadow(x - 54f)
    group(x - 54f, 93f, motion = { t -> dy = -u(5f) * sin(PI * (lap(t, 9) / 0.25f).coerceAtMost(1f)).toFloat() }) {
        statue(ArtPiece.PAWN, x - 54f, 93f, 48f, plinth = false, colors = GoldTones)
    }
    shadow(x + 54f)
    val guests = listOf(ArtPiece.KNIGHT, ArtPiece.ROOK, ArtPiece.BISHOP, ArtPiece.QUEEN)
    for ((i, guest) in guests.withIndex()) {
        group(x + 54f, 93f, motion = { t ->
            val p = lap(t, 3, -i / guests.size.toFloat()) * guests.size
            alpha = if (p >= 1f) 0f else (minOf(p, 1f - p) * 5f).coerceAtMost(1f)
            dx = u(8f) * (1f - smooth((p * 4f).coerceAtMost(1f)))
        }) { statue(guest, x + 54f, 93f, 56f, plinth = false) }
    }
    mist(98f)
}

/** Games being read: a magnifier goes over the boards. */
internal fun ArtBuilder.inspection(x: Float = cx) {
    stars(34, 641)
    cloud(x - 96f, 26f, 24f)
    cloud(x + 92f, 20f, 22f, laps = 2)
    hills(tones.far, 80f, 5f, 2.2f, 0.7f)
    hills(tones.mid, 88f, 3.4f, 1.7f, 2f)
    for ((i, dx) in listOf(-62f, 0f, 62f).withIndex()) {
        group(x + dx, 86f, motion = { t -> turn = (i - 1) * 4f + 1.4f * wave(t, 3, i * 0.3f) }) { positionCard(x + dx, 58f, 21f) }
    }
    val px = x
    group(px, 52f, motion = { t ->
        dx = u(62f) * wave(t, 3)
        dy = u(5f) * wave(t, 6, 0.25f)
        turn = 5f * wave(t, 3, 0.25f)
    }) {
        group(px, 52f, motion = { _ -> turn = -42f }) {
            box(tones.dark, px, 98f, 8.4f, 26f, 4.2f)
            box(GoldTones.base, px - 1f, 96f, 6f, 23f, 3f)
        }
        oval(tones.dark, px, 53f, 24f)
        ring(GoldTones.base, px, 52f, 19f, 24f)
        ring(GoldTones.light, px, 51.4f, 21f, 23f)
        oval(lerp(tones.halo, Color.White, if (tones.isNight) 0.25f else 0.6f), px, 52f, 19f)
        at(px + 0.4f, 65f, 0.27f) { piece(ArtPiece.KNIGHT, GoldTones) }
    }
    mist(97f)
}

/** Something loads: a pawn goes up its file, square after square, and becomes a queen; as wide as it is tall, or wider. */
internal fun ArtBuilder.promotion() {
    val step = 29f
    val first = cx - 1.5f * step
    for (i in 0 until 4) {
        val x = first + i * step
        box(tones.dark, x, 97f, step, 11f)
        box(if (i % 2 == 0) tones.base else tones.gleam, x, 92f, step, 10f)
        box(if (i % 2 == 0) tones.light else Color.White, x, 84f, step, 2f)
    }
    val ground = 87f
    fun hops(p: Float) = (0 until 3).sumOf { i -> smooth(((p - 0.1f - i * 0.15f) / 0.12f).coerceIn(0f, 1f)).toDouble() }.toFloat()
    group(first, ground, motion = { t ->
        val p = lap(t, LOADS)
        val gone = hops(p)
        dx = u(step) * gone
        dy = -u(17f) * sin(PI * (gone - floor(gone))).toFloat()
        alpha = if (p < 0.58f) (p * 14f).coerceAtMost(1f) else 0f
    }) { statue(ArtPiece.PAWN, first, ground, 46f, plinth = false, colors = GoldTones) }
    val last = first + 3 * step
    group(last, ground, motion = { t ->
        val p = lap(t, LOADS)
        val grown = springing(((p - 0.58f) / 0.12f).coerceIn(0f, 1f)).coerceAtLeast(0.01f)
        scaleX = 0.6f + 0.4f * grown
        scaleY = scaleX
        alpha = if (p < 0.58f) 0f else ((1f - p) * 14f).coerceAtMost(1f)
    }) {
        statue(ArtPiece.QUEEN, last, ground, 66f, plinth = false, colors = GoldTones)
        for ((dx, dy, r) in listOf(Triple(-17f, -56f, 7f), Triple(16f, -40f, 5f), Triple(13f, -68f, 5.5f))) sparkle(tones.warm, last + dx, ground + dy, r)
    }
}

/** How many times the pawn goes up in one loop. */
private const val LOADS = 9
