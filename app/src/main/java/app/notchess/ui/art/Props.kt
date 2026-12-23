package app.notchess.ui.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * What the landscapes are made of: sky, land, water, plants, buildings, and the small
 * things that move. Everything stands on its (x, y) and is lit from the left.
 */

// --- Sky ---------------------------------------------------------------------------------

/** The sun, or the moon by night, in two flat rings. */
internal fun ArtBuilder.sun(x: Float, y: Float, r: Float, depth: Float = 0.6f) = group(x, y, depth) {
    group(x, y, motion = { t -> scaleX = 1f + 0.03f * wave(t, 3); scaleY = scaleX }) { oval(lerp(tones.sky, tones.halo, 0.5f), x, y, r * 2.1f) }
    group(x, y, motion = { t -> scaleX = 1f + 0.03f * wave(t, 3, 0.25f); scaleY = scaleX }) { oval(tones.halo, x, y, r * 1.5f) }
    oval(tones.disc, x, y, r)
    if (tones.isNight) {
        val spot = lerp(tones.disc, tones.halo, 0.28f)
        oval(spot, x - r * 0.3f, y - r * 0.25f, r * 0.2f)
        oval(spot, x + r * 0.32f, y + r * 0.12f, r * 0.28f)
        oval(spot, x - r * 0.18f, y + r * 0.45f, r * 0.13f)
    }
}

/** Stars by night, each twinkling in its turn; nothing by day unless [always]. */
internal fun ArtBuilder.stars(count: Int, seed: Int, bottom: Float = 55f, always: Boolean = false) {
    if (!tones.isNight && !always) return
    val random = Random(seed)
    val tone = if (tones.isNight) tones.disc else tones.light
    group(depth = 0.7f) {
        repeat(count) { i ->
            val x = random.nextFloat() * w
            val y = random.nextFloat() * bottom
            val phase = random.nextFloat()
            val cycles = 2 + random.nextInt(4)
            val big = i % 7 == 0
            group(x, y, motion = { t -> alpha = 0.55f + 0.4f * wave(t, cycles, phase) }) {
                if (big) sparkle(tone, x, y, 2.4f) else oval(tone, x, y, 0.35f + random.nextFloat() * 0.4f)
            }
        }
    }
}

/** A four-pointed star. */
internal fun ArtBuilder.sparkle(color: Color, x: Float, y: Float, r: Float) = shape(color) {
    val k = r * 0.14f
    move(x, y - r)
    curve(x + k, y - k, x + k, y - k, x + r, y)
    curve(x + k, y + k, x + k, y + k, x, y + r)
    curve(x - k, y + k, x - k, y + k, x - r, y)
    curve(x - k, y - k, x - k, y - k, x, y - r)
    close()
}

/** A star that shoots across the sky once in a while. */
internal fun ArtBuilder.shootingStar(x: Float, y: Float, phase: Float) {
    val far = u(46f)
    group(x, y, motion = { t ->
        val p = ((t + phase) % 1f) * 9f
        alpha = if (p < 1f) sin(PI * p).toFloat() else 0f
        dx = far * p.coerceAtMost(1f)
        dy = far * 0.42f * p.coerceAtMost(1f)
    }) {
        poly(tones.disc, x, y, x - 15f, y - 6.9f, x - 0.4f, y - 1f)
        oval(tones.disc, x, y - 0.4f, 0.9f)
    }
}

/** A cloud with a flat foot, [s] units wide, going across the picture and back in on the other side. */
internal fun ArtBuilder.cloud(x: Float, y: Float, s: Float, color: Color = tones.cloud, depth: Float = 0.45f, laps: Int = 1) {
    val span = u(w + s * 1.4f)
    val start = u(x + s * 0.7f)
    group(depth = depth, motion = { t ->
        // [laps] trips over the loop, wrapping past the edges.
        dx = (start + t * laps * span) % span - start
    }) { puff(x, y, s, color) }
}

/** The shape of a cloud, its foot at [y]. */
internal fun ArtBuilder.puff(x: Float, y: Float, s: Float, color: Color) = shape(color) {
    box(x, y, s, s * 0.17f, s * 0.085f)
    oval(x - s * 0.2f, y - s * 0.15f, s * 0.14f)
    oval(x + s * 0.02f, y - s * 0.22f, s * 0.19f)
    oval(x + s * 0.24f, y - s * 0.12f, s * 0.125f)
}

/** Birds gliding across, their wings beating. */
internal fun ArtBuilder.birds(x: Float, y: Float, count: Int = 3, color: Color = tones.shade, size: Float = 4f) {
    val span = u(w + 60f)
    val start = u(x + 30f)
    group(depth = 0.3f, motion = { t ->
        dx = (start + t * span) % span - start
        dy = u(2.4f) * wave(t, 3)
    }) {
        repeat(count) { i ->
            val bx = x - i * size * 2.1f + (i % 2) * 2f
            val by = y + (i % 2) * size * 1.2f + i * 0.8f
            group(bx, by, motion = { t -> scaleY = 0.62f + 0.38f * wave(t, 22, i * 0.21f) }) { wings(bx, by, size, color) }
        }
    }
}

private fun ArtBuilder.wings(x: Float, y: Float, s: Float, color: Color) = shape(color) {
    move(x - s, y - s * 0.45f)
    curve(x - s * 0.6f, y - s * 0.75f, x - s * 0.15f, y - s * 0.45f, x, y)
    curve(x + s * 0.15f, y - s * 0.45f, x + s * 0.6f, y - s * 0.75f, x + s, y - s * 0.45f)
    curve(x + s * 0.55f, y - s * 0.45f, x + s * 0.2f, y - s * 0.1f, x, y + s * 0.28f)
    curve(x - s * 0.2f, y - s * 0.1f, x - s * 0.55f, y - s * 0.45f, x - s, y - s * 0.45f)
    close()
}

// --- Land --------------------------------------------------------------------------------

/** A line of rolling hills across the whole width, down to the foot of the picture. */
internal fun ArtBuilder.hills(color: Color, y: Float, swell: Float, waves: Float, phase: Float, depth: Float = 0f) = group(depth = depth) {
    shape(color) {
        fun at(x: Float) = hillAt(x, y, swell, waves, phase)
        move(-4f, h + 60f)
        line(-4f, at(-4f))
        val step = 8f
        var x = -4f
        while (x < w + 4f) {
            // Straight steps short enough to read as a curve, eased by their slopes.
            val next = x + step
            val slopeA = (at(x + 0.5f) - at(x - 0.5f)) * step / 3
            val slopeB = (at(next + 0.5f) - at(next - 0.5f)) * step / 3
            curve(x + step / 3, at(x) + slopeA, next - step / 3, at(next) - slopeB, next, at(next))
            x = next
        }
        line(x, h + 60f)
        close()
    }
}

/** The height of such a hill at [x], to stand something on it. */
internal fun ArtBuilder.hillAt(x: Float, y: Float, swell: Float, waves: Float, phase: Float): Float {
    val a = (x - cx) / 100f * waves
    return y - swell * (sin(a + phase) * 0.7f + sin(a * 2.3f + phase * 1.7f) * 0.3f)
}

/** A mountain with its shaded side, and snow on its top when [snow]. */
internal fun ArtBuilder.mountain(x: Float, y: Float, mw: Float, mh: Float, lit: Color, shaded: Color, snow: Color? = null) {
    val top = y - mh
    poly(lit, x - mw / 2, y, x, top, x + mw / 2, y)
    poly(shaded, x, top, x + mw / 2, y, x + mw * 0.06f, y, x - mw * 0.05f, y - mh * 0.42f, x + mw * 0.05f, y - mh * 0.66f)
    if (snow != null) {
        val s = 0.3f
        poly(
            snow,
            x, top, x + mw / 2 * s, top + mh * s, x + mw * 0.07f, top + mh * s * 0.72f, x + mw * 0.01f, top + mh * s * 1.12f,
            x - mw * 0.06f, top + mh * s * 0.74f, x - mw / 2 * s, top + mh * s,
        )
    }
}

/** A square of the board seen in perspective, [s] half its width, floating at ([x], [y]). */
internal fun ArtBuilder.tile(x: Float, y: Float, s: Float, top: Color, left: Color, right: Color) {
    poly(top, x - s, y, x, y - s * 0.5f, x + s, y, x, y + s * 0.5f)
    poly(left, x - s, y, x, y + s * 0.5f, x, y + s * 0.8f, x - s, y + s * 0.3f)
    poly(right, x, y + s * 0.5f, x + s, y, x + s, y + s * 0.3f, x, y + s * 0.8f)
}

/** Banks of mist at the foot of the picture, in the colour of the page it stands on. */
internal fun ArtBuilder.mist(y: Float = 92f) {
    mistBank(lerp(tones.ground, tones.cloud, if (tones.isNight) 0.5f else 0.55f), y - 4.5f, 17f, 5, 0.5f)
    mistBank(tones.ground, y, 15f, 3, 0f)
}

/** A bank of clouds across the whole width in [color], its top around [y], [s] the size of its billows. */
internal fun ArtBuilder.mistBank(color: Color, y: Float, s: Float, seed: Int, phase: Float) {
    group(motion = { t -> dx = u(5f) * wave(t, 1, phase) }) {
        shape(color) {
            val random = Random(seed)
            var x = -16f
            while (x < w + 16f) {
                val r = s * (0.5f + random.nextFloat() * 0.45f)
                oval(x, y + s * 0.55f, r, r * 0.8f)
                x += r * 1.15f
            }
            box(cx, h + 80f, w + 60f, h + 80f - y - s * 0.4f)
        }
    }
}

// --- Water -------------------------------------------------------------------------------

/** A sheet of water from [y] down, with glints sliding on it. */
internal fun ArtBuilder.water(y: Float, seed: Int, color: Color = tones.mid, glint: Color = lerp(tones.mid, tones.halo, 0.55f), depth: Float = 0f) = group(depth = depth) {
    box(color, cx, h + 60f, w + 40f, h + 60f - y)
    val random = Random(seed)
    repeat((w / 11f).toInt()) { i ->
        val gy = y + 3f + random.nextFloat() * (h - y - 6f)
        val gx = random.nextFloat() * w
        val gw = 5f + random.nextFloat() * 12f * (0.5f + (gy - y) / (h - y))
        val phase = random.nextFloat()
        val shift = u(4f + random.nextFloat() * 5f)
        group(gx, gy, motion = { t ->
            dx = shift * wave(t, 2 + i % 3, phase)
            scaleX = 0.8f + 0.2f * wave(t, 3, phase)
            alpha = 0.7f + 0.3f * wave(t, 2, phase + 0.3f)
        }) { box(glint, gx, gy, gw, 1.1f, 0.55f) }
    }
}

// --- Plants ------------------------------------------------------------------------------

/** A round tree. */
internal fun ArtBuilder.tree(x: Float, y: Float, s: Float, leaf: Color = tones.near, shaded: Color = tones.front, trunk: Color = tones.dark) {
    box(trunk, x, y, s * 0.1f, s * 0.5f)
    group(x, y, motion = { t -> turn = 1.3f * wave(t, 4, x * 0.013f) }) {
        oval(leaf, x, y - s * 0.66f, s * 0.31f, s * 0.35f)
        shape(shaded) {
            move(x + s * 0.06f, y - s * 1.0f)
            curve(x + s * 0.24f, y - s * 0.97f, x + s * 0.31f, y - s * 0.83f, x + s * 0.31f, y - s * 0.66f)
            curve(x + s * 0.31f, y - s * 0.46f, x + s * 0.17f, y - s * 0.31f, x, y - s * 0.31f)
            curve(x + s * 0.12f, y - s * 0.45f, x + s * 0.2f, y - s * 0.75f, x + s * 0.06f, y - s * 1.0f)
            close()
        }
    }
}

/** A pine in three storeys. */
internal fun ArtBuilder.pine(x: Float, y: Float, s: Float, lit: Color = tones.near, shaded: Color = tones.front, snow: Color? = null) {
    box(if (lit == tones.front) tones.dark else shaded, x, y, s * 0.08f, s * 0.2f)
    group(x, y, motion = { t -> turn = 0.9f * wave(t, 4, x * 0.017f) }) {
        for (i in 0 until 3) {
            val foot = y - s * (0.12f + i * 0.25f)
            val wide = s * (0.27f - i * 0.055f)
            val top = foot - s * 0.42f
            poly(lit, x - wide, foot, x, top, x + wide, foot)
            poly(shaded, x, top, x + wide, foot, x - wide * 0.12f, foot)
            if (snow != null) poly(snow, x, top, x + wide * 0.42f, top + (foot - top) * 0.42f, x + wide * 0.1f, top + (foot - top) * 0.34f, x - wide * 0.16f, top + (foot - top) * 0.46f, x - wide * 0.42f, top + (foot - top) * 0.42f)
        }
    }
}

/** A tall narrow cypress. */
internal fun ArtBuilder.cypress(x: Float, y: Float, s: Float, lit: Color = tones.near, shaded: Color = tones.front) = group(x, y, motion = { t -> turn = 1.1f * wave(t, 4, x * 0.01f) }) {
    fun side(color: Color, k: Float) = shape(color) {
        move(x, y - s)
        curve(x + s * 0.14f * k, y - s * 0.7f, x + s * 0.2f * k, y - s * 0.1f, x, y)
        close()
    }
    side(lit, -1f)
    side(shaded, 1f)
}

/** A palm tree, its leaves moving in the wind. */
internal fun ArtBuilder.palm(x: Float, y: Float, s: Float, lean: Float = 0.12f, leaf: Color = tones.near, trunk: Color = tones.shade) {
    val tx = x + s * lean
    val ty = y - s * 0.72f
    shape(trunk) {
        move(x - s * 0.035f, y)
        curve(x, y - s * 0.3f, tx - s * 0.06f, ty + s * 0.2f, tx - s * 0.02f, ty)
        line(tx + s * 0.025f, ty)
        curve(tx - s * 0.01f, ty + s * 0.25f, x + s * 0.05f, y - s * 0.3f, x + s * 0.045f, y)
        close()
    }
    for (i in 0 until 6) {
        val angle = -PI * (0.02f + i * 0.192f)
        val ex = tx + (cos(angle) * s * 0.4f).toFloat()
        val ey = ty + (sin(angle) * s * 0.24f).toFloat() + s * 0.1f
        group(tx, ty, motion = { t -> turn = 3f * wave(t, 5, i * 0.13f) }) {
            shape(leaf) {
                val mx = (tx + ex) / 2
                val my = minOf(ty, ey) - s * 0.13f
                move(tx, ty)
                curve(mx, my, mx, my, ex, ey)
                curve(mx, my + s * 0.12f, mx, my + s * 0.12f, tx, ty)
                close()
            }
        }
    }
}

/** Weed waving under water. */
internal fun ArtBuilder.weed(x: Float, y: Float, s: Float, color: Color) = group(x, y, motion = { t -> turn = 5f * wave(t, 4, x * 0.021f) }) {
    shape(color) {
        move(x - s * 0.05f, y)
        curve(x - s * 0.22f, y - s * 0.3f, x + s * 0.16f, y - s * 0.55f, x - s * 0.02f, y - s)
        curve(x + s * 0.28f, y - s * 0.6f, x - s * 0.06f, y - s * 0.3f, x + s * 0.07f, y)
        close()
    }
}

// --- Buildings ---------------------------------------------------------------------------

/** A wall [bw] by [bh] with its shaded side. */
internal fun ArtBuilder.wall(x: Float, y: Float, bw: Float, bh: Float, lit: Color = tones.base, shaded: Color = tones.shade, side: Float = 0.36f) {
    box(lit, x, y, bw, bh)
    box(shaded, x + bw / 2 - bw * side / 2, y, bw * side, bh)
}

/** A window: lit up by night, dark by day; rounded at the top. */
internal fun ArtBuilder.window(x: Float, y: Float, ww: Float, wh: Float, lit: Boolean = true) {
    val outline: ArtPath.() -> Unit = {
        move(x - ww / 2, y)
        line(x - ww / 2, y - wh + ww / 2)
        curve(x - ww / 2, y - wh, x + ww / 2, y - wh, x + ww / 2, y - wh + ww / 2)
        line(x + ww / 2, y)
        close()
    }
    if (tones.isNight && lit) {
        group(motion = { t -> alpha = 0.88f + 0.12f * wave(t, 7, x * 0.07f + y * 0.03f) }) { shape(tones.warm, outline) }
    } else {
        shape(tones.dark, outline)
    }
}

/** A pointed roof standing on ([x], [y]). */
internal fun ArtBuilder.spire(x: Float, y: Float, sw: Float, sh: Float, lit: Color = tones.shade, shaded: Color = tones.dark) {
    poly(lit, x - sw / 2, y, x, y - sh, x + sw / 2, y)
    poly(shaded, x, y - sh, x + sw / 2, y, x + sw * 0.08f, y)
}

/** Battlements along the top of a wall. */
internal fun ArtBuilder.battlements(x: Float, y: Float, bw: Float, count: Int, bh: Float, lit: Color = tones.base, shaded: Color = tones.shade, side: Float = 0.36f) {
    val step = bw / (count * 2 - 1)
    for (i in 0 until count) {
        val bx = x - bw / 2 + step * (i * 2 + 0.5f)
        box(if (bx > x + bw * (0.5f - side)) shaded else lit, bx, y, step, bh)
    }
}

/** A castle's tower: a rook, with a roof when [roof] is not zero and a flag when [flag]. */
internal fun ArtBuilder.tower(x: Float, y: Float, tw: Float, th: Float, roof: Float = 0f, flag: Boolean = false, lit: Color = tones.base, shaded: Color = tones.shade) {
    wall(x, y, tw, th, lit, shaded)
    val cap = tw * 1.24f
    poly(lit, x - tw / 2, y - th, x - cap / 2, y - th - tw * 0.16f, x + cap / 2, y - th - tw * 0.16f, x + tw / 2, y - th)
    poly(shaded, x + tw * 0.14f, y - th, x + cap * 0.14f, y - th - tw * 0.16f, x + cap / 2, y - th - tw * 0.16f, x + tw / 2, y - th)
    val top = y - th - tw * 0.16f
    wall(x, top, cap, tw * 0.2f, lit, shaded)
    if (roof > 0f) {
        spire(x, top - tw * 0.2f, cap * 1.06f, roof)
        if (flag) flag(x, top - tw * 0.2f - roof, tw * 0.75f)
    } else {
        battlements(x, top - tw * 0.2f, cap, 4, tw * 0.2f, lit, shaded)
        if (flag) flag(x, top - tw * 0.2f, tw * 0.95f)
    }
    window(x - tw * 0.06f, y - th * 0.52f, tw * 0.2f, tw * 0.42f)
}

/** A flag flying from a pole standing on ([x], [y]). */
internal fun ArtBuilder.flag(x: Float, y: Float, s: Float, color: Color = tones.warm) {
    box(tones.dark, x, y, s * 0.09f, s * 1.25f)
    val top = y - s * 1.25f
    group(x, top, motion = { t -> scaleX = 0.88f + 0.12f * wave(t, 14, x * 0.03f); turn = 3f * wave(t, 9, x * 0.05f) }) {
        shape(color) {
            move(x, top)
            curve(x + s * 0.3f, top - s * 0.14f, x + s * 0.5f, top + s * 0.16f, x + s * 0.95f, top + s * 0.06f)
            line(x + s * 0.72f, top + s * 0.27f)
            line(x + s * 0.95f, top + s * 0.5f)
            curve(x + s * 0.5f, top + s * 0.6f, x + s * 0.3f, top + s * 0.32f, x, top + s * 0.48f)
            close()
        }
    }
}

/** A cottage with a pitched roof and a chimney. */
internal fun ArtBuilder.cottage(x: Float, y: Float, s: Float, smoke: Boolean = false) {
    if (smoke) smoke(x + s * 0.24f, y - s * 0.98f, s * 0.42f)
    box(tones.shade, x + s * 0.24f, y - s * 0.55f, s * 0.13f, s * 0.42f)
    wall(x, y, s * 0.86f, s * 0.5f, tones.gleam, tones.light)
    poly(tones.shade, x - s * 0.52f, y - s * 0.47f, x - s * 0.26f, y - s * 0.86f, x + s * 0.26f, y - s * 0.86f, x + s * 0.52f, y - s * 0.47f)
    poly(tones.dark, x + s * 0.26f, y - s * 0.86f, x + s * 0.52f, y - s * 0.47f, x + s * 0.14f, y - s * 0.47f)
    window(x - s * 0.2f, y - s * 0.13f, s * 0.15f, s * 0.22f)
    box(tones.dark, x + s * 0.05f, y, s * 0.16f, s * 0.3f, s * 0.05f)
}

/** Puffs of smoke rising from ([x], [y]) and thinning out. */
internal fun ArtBuilder.smoke(x: Float, y: Float, s: Float, color: Color = tones.cloud, puffs: Int = 4) {
    val rise = u(s * 3.4f)
    repeat(puffs) { i ->
        group(x, y, motion = { t ->
            val p = (t * 4 + i / puffs.toFloat()) % 1f
            dy = -rise * p
            dx = rise * 0.32f * p * p
            scaleX = 0.35f + p * 0.9f
            scaleY = scaleX
            alpha = if (p < 0.12f) p / 0.12f else 1f - (p - 0.12f) / 0.88f
        }) { oval(color, x, y, s * 0.5f) }
    }
}

/** A flame dancing on ([x], [y]). */
internal fun ArtBuilder.flame(x: Float, y: Float, s: Float, phase: Float = 0f) {
    fun tongue(color: Color, k: Float, cycles: Int) = group(x, y, motion = { t ->
        scaleY = 0.9f + 0.14f * wave(t, cycles, phase)
        turn = 5f * wave(t, cycles - 3, phase + 0.2f)
    }) {
        shape(color) {
            move(x, y)
            curve(x - s * 0.42f * k, y - s * 0.1f * k, x - s * 0.3f * k, y - s * 0.5f * k, x - s * 0.04f, y - s * k)
            curve(x + s * 0.08f * k, y - s * 0.7f * k, x + s * 0.42f * k, y - s * 0.4f * k, x, y)
            close()
        }
    }
    tongue(tones.ember, 1f, 17)
    tongue(tones.warm, 0.64f, 23)
}

/** Light things carried by the air: [count] of them drawn by [content], falling when [rise] is negative. */
internal fun ArtBuilder.drift(count: Int, seed: Int, rise: Float, sway: Float, top: Float, bottom: Float, spin: Float = 0f, content: ArtBuilder.(Float, Float, Random) -> Unit) {
    val random = Random(seed)
    repeat(count) {
        val x = random.nextFloat() * w
        val phase = random.nextFloat()
        val cycles = 1 + random.nextInt(3)
        val span = u(bottom - top)
        val swing = u(sway)
        val y = if (rise > 0) bottom else top
        group(x, y, motion = { t ->
            val p = (t * cycles + phase) % 1f
            dy = if (rise > 0) -span * p else span * p
            dx = swing * wave(t, cycles * 2, phase)
            turn = spin * 360f * p
            alpha = (minOf(p, 1f - p) * 8f).coerceAtMost(1f)
        }) { content(x, y, random) }
    }
}

/** Glints that come and go around ([x], [y]). */
internal fun ArtBuilder.glints(x: Float, y: Float, rx: Float, ry: Float, count: Int, seed: Int, color: Color = tones.gleam, size: Float = 3f) {
    val random = Random(seed)
    repeat(count) { i ->
        val gx = x + (random.nextFloat() * 2 - 1) * rx
        val gy = y + (random.nextFloat() * 2 - 1) * ry
        val r = size * (0.6f + random.nextFloat() * 0.6f)
        group(gx, gy, motion = { t ->
            val glow = (wave(t, 5, i / count.toFloat()) + 1f) / 2f
            alpha = glow
            scaleX = 0.4f + 0.6f * glow
            scaleY = scaleX
            turn = 30f * glow
        }) { sparkle(color, gx, gy, r) }
    }
}

/** A toothed wheel turning [turns] times over the loop. */
internal fun ArtBuilder.gear(x: Float, y: Float, r: Float, teeth: Int, turns: Int, color: Color, hub: Color, phase: Float = 0f) = group(x, y, motion = { t -> turn = 360f * turns * t + phase }) {
    shape(color) {
        for (i in 0 until teeth) {
            val step = 2 * PI / teeth
            fun p(k: Double, rr: Float): Pair<Float, Float> = x + (cos(step * (i + k)) * rr).toFloat() to y + (sin(step * (i + k)) * rr).toFloat()
            val points = listOf(p(0.0, r * 0.84f), p(0.12, r), p(0.4, r), p(0.52, r * 0.84f))
            for ((n, q) in points.withIndex()) if (i == 0 && n == 0) move(q.first, q.second) else line(q.first, q.second)
        }
        close()
    }
    oval(hub, x, y, r * 0.62f)
    shape(color) {
        for (i in 0 until 5) {
            val a = i * 2 * PI / 5
            oval(x + (cos(a) * r * 0.4f).toFloat(), y + (sin(a) * r * 0.4f).toFloat(), r * 0.13f)
        }
        oval(x, y, r * 0.16f)
    }
}

/** A piece of the game as a monument, on ([x], [y]). */
internal fun ArtBuilder.statue(piece: ArtPiece, x: Float, y: Float, size: Float, plinth: Boolean = true, colors: PieceTones = PieceTones(tones)) {
    val foot = if (plinth) size * 0.16f else 0f
    if (plinth) {
        wall(x, y, size * 0.86f, foot * 0.55f, tones.light, tones.shade)
        wall(x, y - foot * 0.55f, size * 0.74f, foot * 0.5f, tones.gleam, tones.base)
    }
    at(x, y - foot, size / 100f) { piece(piece, colors) }
}

/** A rocket pointing up, its middle at ([x], [y]), [s] tall without its flame. */
internal fun ArtBuilder.rocket(x: Float, y: Float, s: Float) {
    for (k in listOf(-1f, 1f)) {
        poly(if (k < 0) tones.base else tones.dark, x + k * s * 0.14f, y + s * 0.12f, x + k * s * 0.34f, y + s * 0.42f, x + k * s * 0.12f, y + s * 0.34f)
    }
    fun fire(color: Color, k: Float, cycles: Int) = group(x, y + s * 0.34f, motion = { t -> scaleY = 0.86f + 0.2f * wave(t, cycles) }) {
        shape(color) {
            move(x - s * 0.1f * k, y + s * 0.34f)
            curve(x - s * 0.12f * k, y + s * 0.34f + s * 0.22f * k, x - s * 0.02f, y + s * 0.34f + s * 0.26f * k, x, y + s * 0.34f + s * 0.48f * k)
            curve(x + s * 0.02f, y + s * 0.34f + s * 0.26f * k, x + s * 0.12f * k, y + s * 0.34f + s * 0.22f * k, x + s * 0.1f * k, y + s * 0.34f)
            close()
        }
    }
    fire(tones.ember, 1f, 37)
    fire(tones.warm, 0.62f, 43)
    fun hull(color: Color, k: Float) = shape(color) {
        move(x, y - s * 0.56f)
        curve(x + s * 0.24f * k, y - s * 0.3f, x + s * 0.22f * k, y + s * 0.12f, x + s * 0.13f * k, y + s * 0.36f)
        line(x, y + s * 0.36f)
        close()
    }
    hull(tones.gleam, -1f)
    hull(tones.light, 1f)
    hull(tones.gleam, 0.4f)
    shape(tones.base) {
        move(x, y - s * 0.56f)
        curve(x + s * 0.09f, y - s * 0.46f, x + s * 0.13f, y - s * 0.38f, x + s * 0.155f, y - s * 0.28f)
        line(x - s * 0.155f, y - s * 0.28f)
        curve(x - s * 0.13f, y - s * 0.38f, x - s * 0.09f, y - s * 0.46f, x, y - s * 0.56f)
        close()
    }
    oval(tones.shade, x, y - s * 0.1f, s * 0.085f)
    oval(tones.halo, x, y - s * 0.1f, s * 0.058f)
    box(tones.shade, x, y + s * 0.44f, s * 0.04f, s * 0.34f)
}

/** A golden bell hung at ([x], [y]), [s] tall: it rings for a moment, then comes to rest. */
internal fun ArtBuilder.bell(x: Float, y: Float, s: Float) {
    fun ring(t: Float, reach: Float): Float {
        val moment = (t * BELL_RINGS) % 1f
        return reach * sin(2 * PI * 6 * moment).toFloat() * (1f - moment) * (1f - moment)
    }
    val gold = GoldTones
    // The clapper swings further than the bell.
    group(x, y, motion = { t -> turn = ring(t, 25f) }) { oval(gold.shade, x, y + s * 0.88f, s * 0.1f) }
    group(x, y, motion = { t -> turn = ring(t, 16f) }) {
        oval(gold.shade, x, y + s * 0.03f, s * 0.085f)
        oval(tones.sky, x, y + s * 0.03f, s * 0.04f)
        fun side(color: Color, k: Float) = shape(color) {
            move(x, y + s * 0.08f)
            curve(x + s * 0.3f * k, y + s * 0.08f, x + s * 0.25f * k, y + s * 0.46f, x + s * 0.31f * k, y + s * 0.64f)
            curve(x + s * 0.34f * k, y + s * 0.73f, x + s * 0.43f * k, y + s * 0.74f, x + s * 0.43f * k, y + s * 0.82f)
            line(x, y + s * 0.82f)
            close()
        }
        side(gold.light, -1f)
        side(gold.base, 1f)
        side(gold.base, -0.62f)
        side(gold.shade, 0.99f)
        side(gold.base, 0.66f)
        // The rim.
        box(gold.shade, x, y + s * 0.88f, s * 0.92f, s * 0.09f, s * 0.045f)
        box(gold.light, x - s * 0.2f, y + s * 0.85f, s * 0.44f, s * 0.032f, s * 0.016f)
        shape(gold.gleam) {
            move(x - s * 0.13f, y + s * 0.2f)
            curve(x - s * 0.2f, y + s * 0.3f, x - s * 0.19f, y + s * 0.46f, x - s * 0.24f, y + s * 0.6f)
            curve(x - s * 0.2f, y + s * 0.6f, x - s * 0.18f, y + s * 0.6f, x - s * 0.17f, y + s * 0.6f)
            curve(x - s * 0.13f, y + s * 0.46f, x - s * 0.14f, y + s * 0.3f, x - s * 0.13f, y + s * 0.2f)
            close()
        }
    }
}

/** How often a bell rings in one loop of the clock. */
private const val BELL_RINGS = 6

/** A laurel leaf from ([x], [y]) towards [angle], in radians. */
private fun ArtBuilder.leaf(color: Color, x: Float, y: Float, length: Float, angle: Double) = shape(color) {
    val ux = cos(angle).toFloat() * length
    val uy = sin(angle).toFloat() * length
    move(x, y)
    curve(x + ux * 0.3f - uy * 0.3f, y + uy * 0.3f + ux * 0.3f, x + ux * 0.75f - uy * 0.22f, y + uy * 0.75f + ux * 0.22f, x + ux, y + uy)
    curve(x + ux * 0.75f + uy * 0.22f, y + uy * 0.75f - ux * 0.22f, x + ux * 0.3f + uy * 0.3f, y + uy * 0.3f - ux * 0.3f, x, y)
    close()
}

/** Two laurel branches around ([x], [y]), open at the top; from the bottom up, their leaves are [leaf] for the [gilded] share, then [rest]. */
internal fun ArtBuilder.laurel(x: Float, y: Float, r: Float, leaf: PieceTones, gilded: Float = 1f, rest: PieceTones = leaf) {
    val gold = (gilded * 2 * LAUREL_LEAVES).roundToInt()
    for (side in listOf(-1.0, 1.0)) {
        group(x, y + r, motion = { t -> turn = side.toFloat() * 1.6f * wave(t, 4) }) {
            for (i in 0 until LAUREL_LEAVES) {
                // From the bottom, up along the circle.
                val a = PI / 2 + side * (0.2 + i * 0.3)
                val lx = x + (cos(a) * r).toFloat()
                val ly = y + (sin(a) * r).toFloat()
                val along = a + side * PI / 2
                val length = r * (0.36f - 0.018f * i)
                val tones = if (2 * i + (if (side < 0) 0 else 1) < gold) leaf else rest
                leaf(if (side < 0) tones.base else tones.shade, lx, ly, length, along - side * 0.62)
                leaf(if (side < 0) tones.light else tones.base, lx, ly, length, along + side * 0.5)
            }
        }
    }
}

private const val LAUREL_LEAVES = 7
