package app.notchess.ui.art

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.JourneyPalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * What floats beside the journey's path: small islands with a piece and a few things of
 * their world, and, further back, clouds and lost squares of the board.
 */

/**
 * An island of world [number] carrying [piece], drawn around the middle of its ground:
 * about 120 units wide, from 85 above it to 45 below, [unit] pixels each.
 */
internal fun vignette(number: Int, piece: ArtPiece, colors: WorldColors, unit: Float, palette: JourneyPalette): Art =
    ArtBuilder(unit, 0f, 0f, ArtTones.of(colors, palette)).apply {
        val haze = tones.sky
        group(motion = { t -> dx = u(4f) * wave(t, 1) }) {
            puff(-34f, 33f, 40f, haze)
            puff(36f, 25f, 34f, haze)
        }
        group(motion = { t -> dy = u(2.6f) * wave(t, 4) }) { islandOf(number, piece, PieceTones(tones)) }
        group(motion = { t -> dx = u(5f) * wave(t, 1, 0.4f) }) { puff(-6f, 42f, 46f, lerp(haze, tones.ground, 0.45f)) }
    }.build()

/** World [number]'s island itself, its ground around (0, 0). */
private fun ArtBuilder.islandOf(number: Int, piece: ArtPiece, colors: PieceTones) {
    island()
    Belongings[(number - 1).mod(Belongings.size)]()
    // The piece's shade on the ground.
    oval(lerp(tones.near, tones.dark, 0.3f), 5f, 0.6f, 19f, 3f)
    at(2f, 1f, 0.62f) { piece(piece, colors) }
}

/** The rock under the ground, and the grass over it. */
private fun ArtBuilder.island() {
    val lit = if (tones.isNight) lerp(tones.mid, tones.base, 0.3f) else tones.mid
    val shaded = if (tones.isNight) lerp(tones.near, tones.shade, 0.35f) else tones.near
    poly(lit, -46f, 2f, 46f, 2f, 33f, 15f, 20f, 18f, 11f, 33f, 3f, 25f, -6f, 38f, -16f, 22f, -29f, 18f)
    poly(shaded, 6f, 2f, 46f, 2f, 33f, 15f, 20f, 18f, 11f, 33f, 3f, 25f, -6f, 38f, -1f, 20f)
    poly(lerp(lit, tones.light, 0.4f), -38f, 5f, -20f, 5f, -24f, 12f, -31f, 10f)
    shape(if (tones.isNight) lerp(tones.near, tones.light, 0.42f) else tones.near) {
        move(-50f, 1f)
        curve(-40f, -5f, 40f, -5f, 50f, 1f)
        curve(46f, 7f, 38f, 4f, 32f, 8f)
        curve(26f, 5f, 18f, 6f, 12f, 10f)
        curve(4f, 5f, -6f, 6f, -14f, 9f)
        curve(-20f, 5f, -30f, 6f, -36f, 8f)
        curve(-42f, 5f, -47f, 6f, -50f, 1f)
        close()
    }
}

/** What the islands of each world carry besides their piece. */
private val Belongings: List<ArtBuilder.() -> Unit> = listOf(
    { tree(-32f, 0f, 30f, tones.base, tones.shade); cottage(32f, 0f, 24f, smoke = true) },
    { tower(-30f, 0f, 12f, 24f, roof = 14f, flag = true); pine(33f, 1f, 27f, tones.base, tones.shade) },
    { pine(-34f, 1f, 40f, tones.base, tones.shade); pine(-22f, 0f, 26f, tones.base, tones.shade); pine(34f, 1f, 32f, tones.base, tones.shade) },
    { palm(-30f, 1f, 42f, -0.12f, tones.base); box(tones.shade, 33f, 0f, 14f, 10f, 1.5f); box(tones.light, 33f, -6.4f, 14f, 1.6f); box(tones.base, 27f, 1f, 8f, 7f, 1f) },
    { palm(-30f, 1f, 44f, -0.14f, tones.base); pyramidStone(33f, 1f) },
    { cypress(-34f, 1f, 40f, tones.base, tones.shade); cypress(-24f, 0f, 28f, tones.base, tones.shade); cypress(34f, 1f, 34f, tones.base, tones.shade) },
    { pine(-32f, 1f, 32f, tones.base, tones.shade); glints(24f, -48f, 24f, 14f, 5, 71, tones.light, 4f) },
    { brazier(-32f, 0f); brazier(34f, 1f) },
    { poly(tones.light, -42f, 1f, -38f, -20f, -26f, -20f, -22f, 1f); poly(tones.shade, -30f, -20f, -26f, -20f, -22f, 1f, -30f, 1f); flag(33f, 0f, 20f) },
    { flag(-32f, 0f, 24f); tree(34f, 1f, 28f, tones.base, tones.shade) },
    { shard(-34f, 2f, 13f, 34f, -5f); shard(-24f, 3f, 8f, 18f, 3f); shard(33f, 2f, 12f, 28f, 6f); glints(0f, -44f, 40f, 24f, 6, 72, tones.light, 4f) },
    { snowPine(-33f, 1f, 36f); snowPine(33f, 1f, 28f) },
    { lantern(33f, 1f); bonsai(-32f, 1f) },
    { iceTooth(-34f, 1f, 20f, 30f); iceTooth(33f, 1f, 16f, 20f) },
    { bookPile(-32f, 0f); bookPile(34f, 1f) },
    { for ((x, s) in listOf(-40f to 26f, -33f to 36f, -26f to 22f, 30f to 30f, 37f to 22f)) weed(x, 2f, s, tones.base) },
    { brazier(-32f, 0f); palm(33f, 1f, 38f, 0.12f, tones.base) },
    { gear(-34f, -9f, 13f, 10, 2, tones.shade, tones.near); gear(35f, -6f, 10f, 8, -3, tones.base, tones.near) },
    { tower(-31f, 0f, 9f, 26f, roof = 14f, flag = true); tower(33f, 1f, 9f, 18f, roof = 12f) },
    { tile(-34f, -26f, 9f, tones.light, tones.shade, tones.dark); tile(35f, -40f, 7f, tones.base, tones.shade, tones.dark); flag(33f, 1f, 18f) },
)

private fun ArtBuilder.pyramidStone(x: Float, y: Float) {
    poly(tones.light, x - 13f, y, x + 1f, y - 18f, x + 4f, y)
    poly(tones.shade, x + 1f, y - 18f, x + 13f, y, x + 4f, y)
}

private fun ArtBuilder.brazier(x: Float, y: Float) {
    box(tones.dark, x, y, 3f, 12f)
    box(tones.dark, x, y, 10f, 2.4f, 1f)
    poly(tones.shade, x - 8f, y - 17f, x + 8f, y - 17f, x + 4f, y - 10f, x - 4f, y - 10f)
    flame(x, y - 16f, 17f, phase = x * 0.01f)
}

private fun ArtBuilder.shard(x: Float, y: Float, cw: Float, ch: Float, lean: Float) {
    val tx = x + lean
    val shoulder = y - ch + cw * 0.7f
    poly(tones.base, x - cw / 2, y, tx - cw / 2, shoulder, tx, y - ch, tx + cw / 2, shoulder, x + cw / 2, y)
    poly(tones.gleam, x - cw / 2, y, tx - cw / 2, shoulder, tx, y - ch, tx - cw * 0.1f, shoulder + cw * 0.2f, x - cw * 0.12f, y)
    poly(tones.shade, tx, y - ch, tx + cw / 2, shoulder, x + cw / 2, y, x + cw * 0.18f, y, tx + cw * 0.2f, shoulder + cw * 0.2f)
}

private fun ArtBuilder.snowPine(x: Float, y: Float, s: Float) = pine(x, y, s, tones.base, tones.shade, if (tones.isNight) tones.disc else Color.White)

private fun ArtBuilder.lantern(x: Float, y: Float) {
    box(tones.shade, x, y, 12f, 3f, 1f)
    box(tones.base, x, y - 3f, 5f, 10f)
    box(tones.shade, x, y - 13f, 12f, 2f, 1f)
    box(tones.warm, x, y - 15f, 8f, 7f)
    box(tones.dark, x, y - 15f, 1f, 7f)
    poly(tones.shade, x - 9f, y - 21f, x, y - 29f, x + 9f, y - 21f)
}

private fun ArtBuilder.bonsai(x: Float, y: Float) {
    shape(tones.dark) {
        move(x - 3f, y)
        curve(x - 1f, y - 10f, x - 8f, y - 14f, x - 5f, y - 24f)
        line(x - 1f, y - 24f)
        curve(x - 3f, y - 15f, x + 3f, y - 11f, x + 3f, y)
        close()
    }
    group(x, y, motion = { t -> turn = 1.2f * wave(t, 4) }) {
        shape(tones.base) {
            oval(x - 9f, y - 24f, 10f, 6.4f)
            oval(x + 4f, y - 30f, 12f, 8f)
        }
        shape(tones.light) {
            oval(x - 11f, y - 26f, 6f, 3.4f)
            oval(x + 2f, y - 33f, 8f, 4f)
        }
    }
}

private fun ArtBuilder.iceTooth(x: Float, y: Float, cw: Float, ch: Float) {
    poly(tones.gleam, x - cw / 2, y, x - cw * 0.3f, y - ch * 0.5f, x, y - ch, x + cw * 0.34f, y - ch * 0.4f, x + cw / 2, y)
    poly(tones.light, x, y - ch, x + cw * 0.34f, y - ch * 0.4f, x + cw / 2, y, x + cw * 0.12f, y, x + cw * 0.1f, y - ch * 0.4f)
}

private fun ArtBuilder.bookPile(x: Float, y: Float) {
    for ((i, book) in listOf(Triple(0f, 24f, tones.shade), Triple(-1.6f, 20f, tones.base), Triple(1f, 17f, tones.light)).withIndex()) {
        val (dx, bw, tone) = book
        val top = y - i * 6f
        box(tone, x + dx, top, bw, 5.6f, 1.4f)
        box(tones.gleam, x + dx + 1.4f, top - 1.3f, bw - 2.8f, 3f)
    }
}

/**
 * What floats behind the path over an area of [w] by [h] units: stars by night, clouds,
 * squares of the board where nothing is [taken]; at the foot, the clouds of [nextSky].
 */
internal fun mapSky(number: Int, colors: WorldColors, unit: Float, w: Float, h: Float, palette: JourneyPalette, nextSky: Color?, taken: (Offset) -> Boolean): Art =
    ArtBuilder(unit, w, h, ArtTones.of(colors, palette)).apply {
        val random = Random(number * 31)
        if (tones.isNight) {
            repeat((h / 36f).toInt()) { i ->
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h
                val phase = random.nextFloat()
                group(x, y, motion = { t -> alpha = 0.32f + 0.28f * wave(t, 5, phase) }) {
                    if (i % 5 == 0) sparkle(tones.disc, x, y, 5f) else oval(tones.disc, x, y, 1f + random.nextFloat() * 0.6f)
                }
            }
        }
        val haze = lerp(tones.ground, tones.sky, if (tones.isNight) 0.75f else 0.8f)
        // One cloud and two squares for each stretch of the path.
        val step = 104f
        var top = 0f
        while (top < h - step) {
            val phase = random.nextFloat()
            val s = 54f + random.nextFloat() * 34f
            val x = if (random.nextBoolean()) random.nextFloat() * w * 0.3f else w * (0.7f + random.nextFloat() * 0.3f)
            val y = top + 20f + random.nextFloat() * step * 0.7f
            group(motion = { t -> dx = u(9f) * wave(t, 1, phase) }) { puff(x, y, s, haze) }
            repeat(2) { i ->
                val at = Offset(12f + random.nextFloat() * (w - 24f), top + random.nextFloat() * step)
                val size = 7f + random.nextFloat() * 7f
                val start = random.nextFloat()
                if (!taken(at)) {
                    group(at.x, at.y, motion = { t -> dy = u(5f) * wave(t, 3, start); turn = 9f * wave(t, 2, start) }) {
                        tile(
                            at.x, at.y, size,
                            top = if (i == 0) tones.far else lerp(tones.far, tones.ground, 0.5f),
                            left = tones.mid,
                            right = tones.near,
                        )
                    }
                }
            }
            top += step
        }
        if (nextSky != null) {
            mistBank(lerp(tones.ground, nextSky, 0.5f), h - 40f, 30f, number + 40, 0.5f)
            mistBank(nextSky, h - 26f, 28f, number + 60, 0f)
        }
    }.build()

/** Rays around ([x], [y]), [from] one radius [to] another, in [colors] by turns. */
private fun ArtBuilder.rays(x: Float, y: Float, from: Float, to: Float, count: Int, colors: List<Color>) {
    for (i in 0 until count) {
        val a = 2 * PI * i / count
        val b = PI / count * 0.46
        fun px(angle: Double, r: Float) = x + (cos(angle) * r).toFloat()
        fun py(angle: Double, r: Float) = y + (sin(angle) * r).toFloat()
        poly(colors[i % colors.size], px(a - b, from), py(a - b, from), px(a - b, to), py(a - b, to), px(a + b, to), py(a + b, to), px(a + b, from), py(a + b, from))
    }
}

/**
 * A stage cleared in world [number]: the player's [piece] on the world's island, in
 * front of its moon, between laurels; 100 units tall.
 */
internal fun ArtBuilder.medal(number: Int, piece: ArtPiece) {
    val y = 50f
    group(cx, y, motion = { t -> turn = 360f * t }) {
        rays(cx, y, 30f, 49f, 16, listOf(tones.near, lerp(tones.near, tones.mid, 0.5f)))
    }
    oval(tones.mid, cx, y, 38f)
    oval(tones.far, cx, y, 32f)
    group(motion = { t -> dx = u(2f) * wave(t, 1) }) {
        puff(cx - 20f, y + 22f, 26f, tones.mid)
        puff(cx + 22f, y + 15f, 22f, tones.mid)
    }
    laurel(cx, y, 40f, GoldTones)
    group(motion = { t -> dy = u(1.4f) * wave(t, 6) }) { at(cx, y + 14f, 0.6f) { islandOf(number, piece, GoldTones) } }
    glints(cx, y - 8f, 44f, 34f, 9, 17, tones.warm, 3.4f)
}

/** A new version leaving the ground: a rocket over the clouds; 100 units tall. */
internal fun ArtBuilder.launch() {
    stars(46, 230, bottom = 80f, always = true)
    shootingStar(cx - 90f, 12f, 0.3f)
    sun(cx + 74f, 30f, 12f)
    group(motion = { t -> dy = u(1.4f) * wave(t, 2, 0.3f) }) {
        tile(cx - 66f, 34f, 9f, tones.light, tones.shade, tones.dark)
        tile(cx - 38f, 60f, 6f, tones.base, tones.shade, tones.dark)
        tile(cx + 42f, 58f, 7f, tones.base, tones.shade, tones.dark)
    }
    mistBank(lerp(tones.sky, tones.mid, 0.6f), 74f, 22f, 8, 0.2f)
    group(cx, 46f, motion = { t -> dy = u(2.4f) * wave(t, 4); turn = 10f + 1.6f * wave(t, 3, 0.2f) }) { rocket(cx, 40f, 52f) }
    mistBank(lerp(tones.sky, tones.mid, 0.25f), 82f, 20f, 9, 0.7f)
    mist(94f)
}

/** A golden bell ringing in the sky, for the notifications; 100 units tall. */
internal fun ArtBuilder.chime() {
    stars(46, 310, bottom = 80f, always = true)
    sun(cx - 76f, 30f, 12f)
    group(motion = { t -> dy = u(1.4f) * wave(t, 2, 0.4f) }) {
        tile(cx + 68f, 36f, 9f, tones.light, tones.shade, tones.dark)
        tile(cx + 42f, 62f, 6f, tones.base, tones.shade, tones.dark)
        tile(cx - 44f, 60f, 7f, tones.base, tones.shade, tones.dark)
    }
    mistBank(lerp(tones.sky, tones.mid, 0.6f), 76f, 22f, 8, 0.6f)
    bell(cx, 21f, 56f)
    glints(cx, 50f, 46f, 26f, 8, 29, tones.warm, 3.4f)
    mistBank(lerp(tones.sky, tones.mid, 0.25f), 86f, 20f, 9, 0.1f)
    mist(95f)
}
