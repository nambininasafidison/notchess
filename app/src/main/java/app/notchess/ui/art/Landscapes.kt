package app.notchess.ui.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * The journey's twenty places, one per world, each telling what the world is about.
 * All are laid out 100 units tall, around the middle of whatever width there is, and
 * stand in the mist of the page below them.
 */

/** The landscape of world [number], in [colors], for an area of [width] by [height] pixels. */
internal fun landscape(number: Int, colors: WorldColors, width: Float, height: Float, palette: PagePalette): Art {
    val unit = height / 100f
    val tones = ArtTones.of(colors, palette)
    return ArtBuilder(unit, width / unit, 100f, tones).apply {
        place(number)
        mist()
    }.build()
}

/** The place of world [number], without the mist at its foot. */
internal fun ArtBuilder.place(number: Int) = Landscapes[(number - 1).mod(Landscapes.size)]()

private val Landscapes: List<ArtBuilder.() -> Unit> = listOf(
    ArtBuilder::village, ArtBuilder::castle, ArtBuilder::forest, ArtBuilder::harbour, ArtBuilder::desert,
    ArtBuilder::valley, ArtBuilder::observatory, ArtBuilder::volcano, ArtBuilder::canyon, ArtBuilder::city,
    ArtBuilder::crystals, ArtBuilder::snowWall, ArtBuilder::pagoda, ArtBuilder::ice, ArtBuilder::library,
    ArtBuilder::deepSea, ArtBuilder::temple, ArtBuilder::factory, ArtBuilder::skyPalace, ArtBuilder::space,
)

/** 1 · The basics: a village at the foot of the hills, and its windmill. */
private fun ArtBuilder.village() {
    stars(34, 1)
    sun(cx + 62f, 26f, 10f)
    cloud(cx - 60f, 26f, 34f)
    cloud(cx + 96f, 18f, 26f, laps = 2)
    group(depth = 0.34f) {
        mountain(cx - 74f, 76f, 92f, 42f, tones.far, lerp(tones.far, tones.mid, 0.5f), tones.cloud)
        mountain(cx + 104f, 76f, 110f, 48f, tones.far, lerp(tones.far, tones.mid, 0.5f), tones.cloud)
        mountain(cx + 26f, 76f, 78f, 30f, tones.far, lerp(tones.far, tones.mid, 0.5f))
    }
    birds(cx - 20f, 34f)
    hills(tones.mid, 66f, 7f, 2.2f, 0.4f, depth = 0.22f)
    // A field in squares, like a board laid on the hill.
    group(depth = 0.22f) {
        val left = cx + 24f
        for (row in 0 until 4) for (col in 0 until 6) {
            if ((row + col) % 2 == 0) continue
            fun px(c: Int, r: Float) = left + c * (10f + r * 1.6f) - r * 5f
            fun py(r: Float) = 67f + r * 3.1f
            val r = row.toFloat()
            poly(lerp(tones.mid, tones.near, 0.55f), px(col, r), py(r), px(col + 1, r), py(r), px(col + 1, r + 1), py(r + 1), px(col, r + 1), py(r + 1))
        }
    }
    hills(tones.near, 79f, 6f, 1.7f, 2.6f, depth = 0.1f)
    group(depth = 0.1f) {
        val y = hillAt(cx - 58f, 79f, 6f, 1.7f, 2.6f) + 2f
        windmill(cx - 58f, y, 40f)
        for ((dx, s) in listOf(-128f to 18f, -104f to 14f, -88f to 16f, 118f to 18f, 134f to 14f, 160f to 17f)) {
            tree(cx + dx, hillAt(cx + dx, 79f, 6f, 1.7f, 2.6f) + 1f, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
        }
        cottage(cx - 22f, hillAt(cx - 22f, 79f, 6f, 1.7f, 2.6f) + 2.5f, 19f, smoke = true)
        cottage(cx + 2f, hillAt(cx + 2f, 79f, 6f, 1.7f, 2.6f) + 3.5f, 15f)
        cottage(cx + 88f, hillAt(cx + 88f, 79f, 6f, 1.7f, 2.6f) + 2f, 17f, smoke = true)
        statue(ArtPiece.PAWN, cx + 44f, hillAt(cx + 44f, 79f, 6f, 1.7f, 2.6f) + 4f, 34f)
        tree(cx + 66f, hillAt(cx + 66f, 79f, 6f, 1.7f, 2.6f) + 2f, 15f, tones.front, lerp(tones.front, tones.dark, 0.5f))
    }
}

private fun ArtBuilder.windmill(x: Float, y: Float, s: Float) {
    poly(tones.gleam, x - s * 0.2f, y, x - s * 0.13f, y - s * 0.72f, x + s * 0.13f, y - s * 0.72f, x + s * 0.2f, y)
    poly(tones.light, x + s * 0.05f, y, x + s * 0.03f, y - s * 0.72f, x + s * 0.13f, y - s * 0.72f, x + s * 0.2f, y)
    shape(tones.shade) {
        move(x - s * 0.16f, y - s * 0.71f)
        curve(x - s * 0.14f, y - s * 0.94f, x + s * 0.14f, y - s * 0.94f, x + s * 0.16f, y - s * 0.71f)
        close()
    }
    window(x - s * 0.02f, y - s * 0.4f, s * 0.08f, s * 0.13f)
    box(tones.dark, x - s * 0.01f, y, s * 0.12f, s * 0.2f, s * 0.05f)
    val hx = x
    val hy = y - s * 0.74f
    group(hx, hy, motion = { t -> turn = 360f * 3 * t }) {
        for (i in 0 until 4) {
            val a = i * PI / 2 + 0.3
            val ux = cos(a).toFloat()
            val uy = sin(a).toFloat()
            fun q(along: Float, across: Float) = floatArrayOf(hx + ux * along * s - uy * across * s, hy + uy * along * s + ux * across * s)
            shape(tones.dark) {
                poly(*q(0f, -0.012f), *q(0.52f, -0.012f), *q(0.52f, 0.012f), *q(0f, 0.012f))
            }
            shape(tones.base) { poly(*q(0.1f, 0.012f), *q(0.52f, 0.012f), *q(0.52f, 0.13f), *q(0.13f, 0.1f)) }
        }
        oval(tones.dark, hx, hy, s * 0.04f)
    }
}

/** 2 · Basic checkmates: a castle to take. */
private fun ArtBuilder.castle() {
    stars(34, 2)
    sun(cx - 58f, 28f, 11f)
    cloud(cx + 70f, 22f, 32f)
    cloud(cx - 90f, 40f, 24f, laps = 2)
    group(depth = 0.34f) {
        mountain(cx - 100f, 78f, 100f, 44f, tones.far, lerp(tones.far, tones.mid, 0.45f), tones.cloud)
        mountain(cx + 92f, 78f, 120f, 52f, tones.far, lerp(tones.far, tones.mid, 0.45f), tones.cloud)
    }
    birds(cx + 40f, 30f)
    hills(tones.mid, 72f, 5f, 2.4f, 1.2f, depth = 0.22f)
    group(depth = 0.22f) {
        for ((dx, s) in listOf(-150f to 22f, -132f to 28f, -114f to 20f, 112f to 24f, 130f to 30f, 150f to 22f)) {
            pine(cx + dx, 76f, s, lerp(tones.mid, tones.near, 0.6f), tones.near)
        }
    }
    hills(tones.near, 82f, 4f, 1.4f, 1.9f, depth = 0.08f)
    group(depth = 0.08f) {
        val y = 82f
        tower(cx - 20f, y, 12f, 46f, roof = 16f, flag = true)
        tower(cx + 22f, y, 11f, 38f, roof = 14f)
        wall(cx, y, 44f, 30f, tones.light, tones.base)
        battlements(cx, y - 30f, 44f, 6, 4f, tones.light, tones.base)
        tower(cx, y - 16f, 15f, 36f, flag = true, lit = tones.base, shaded = tones.shade)
        tower(cx - 40f, y + 2f, 15f, 32f, flag = true)
        tower(cx + 40f, y + 2f, 15f, 32f, flag = true)
        wall(cx - 30f, y + 2f, 12f, 19f, tones.light, tones.light)
        wall(cx + 30f, y + 2f, 12f, 19f, tones.base, tones.base)
        // The gate and its road.
        shape(tones.dark) {
            move(cx - 7f, y + 3f)
            line(cx - 7f, y - 9f)
            curve(cx - 7f, y - 19f, cx + 7f, y - 19f, cx + 7f, y - 9f)
            line(cx + 7f, y + 3f)
            close()
        }
        for (i in -1..1) box(tones.shade, cx + i * 3.6f, y + 3f, 0.9f, 15f)
        window(cx - 14f, y - 12f, 3f, 6f)
        window(cx + 14f, y - 12f, 3f, 6f)
        for ((dx, s) in listOf(-76f to 22f, -62f to 17f, -92f to 18f, 64f to 18f, 78f to 24f, 94f to 18f)) {
            pine(cx + dx, y + 3f, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
        }
    }
}

/** 3 · Basic tactics: the knight of the deep forest. */
private fun ArtBuilder.forest() {
    stars(26, 3, bottom = 40f)
    sun(cx, 34f, 17f)
    group(depth = 0.36f) {
        val random = Random(33)
        var x = -6f
        while (x < w + 8f) {
            pine(x, 74f, 26f + random.nextFloat() * 14f, tones.far, lerp(tones.far, tones.mid, 0.45f))
            x += 9f + random.nextFloat() * 5f
        }
        box(tones.far, cx, 110f, w + 20f, 38f)
    }
    birds(cx - 50f, 22f)
    group(depth = 0.24f) {
        val random = Random(34)
        var x = -4f
        while (x < w + 8f) {
            // A clearing in the middle.
            if (x < cx - 34f || x > cx + 34f) pine(x, 84f, 34f + random.nextFloat() * 16f, tones.mid, lerp(tones.mid, tones.near, 0.6f))
            x += 13f + random.nextFloat() * 6f
        }
    }
    hills(tones.near, 83f, 4f, 1.6f, 0.6f, depth = 0.1f)
    group(depth = 0.1f) {
        // The rock, then the knight.
        poly(tones.shade, cx - 26f, 90f, cx - 20f, 76f, cx - 6f, 70f, cx + 16f, 71f, cx + 26f, 80f, cx + 30f, 90f)
        poly(tones.base, cx - 26f, 90f, cx - 20f, 76f, cx - 6f, 70f, cx + 4f, 71f, cx - 2f, 80f, cx + 2f, 90f)
        poly(tones.light, cx - 20f, 76f, cx - 6f, 70f, cx + 16f, 71f, cx + 4f, 74f)
        statue(ArtPiece.KNIGHT, cx - 1f, 73f, 47f, plinth = false)
        for ((dx, s) in listOf(-92f to 48f, -70f to 40f, -52f to 26f, 54f to 28f, 74f to 44f, 96f to 38f, -118f to 40f, 120f to 46f)) {
            pine(cx + dx, 94f, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
        }
    }
    // Fireflies.
    val glow = if (tones.isNight) tones.warm else tones.gleam
    val random = Random(35)
    repeat(16) { i ->
        val x = cx + (random.nextFloat() - 0.5f) * 170f
        val y = 46f + random.nextFloat() * 36f
        val phase = random.nextFloat()
        group(x, y, motion = { t ->
            dx = u(6f) * wave(t, 2 + i % 2, phase)
            dy = u(4f) * wave(t, 3, phase + 0.3f)
            alpha = (0.5f + 0.5f * wave(t, 6, phase)).coerceIn(0f, 1f)
        }) { oval(glow, x, y, 0.9f) }
    }
}

/** 4 · Openings: ships leaving the harbour. */
private fun ArtBuilder.harbour() {
    stars(34, 4)
    sun(cx + 6f, 44f, 13f)
    cloud(cx - 84f, 22f, 32f)
    cloud(cx + 78f, 28f, 26f, laps = 2)
    birds(cx + 24f, 24f, 4)
    group(depth = 0.3f) {
        mountain(cx + 120f, 64f, 90f, 24f, tones.far, lerp(tones.far, tones.mid, 0.45f))
        mountain(cx - 120f, 64f, 80f, 20f, tones.far, lerp(tones.far, tones.mid, 0.45f))
    }
    water(62f, 41, depth = 0.24f)
    ship(cx + 6f, 68f, 18f, 0.2f, tones.base, tones.light)
    ship(cx + 52f, 80f, 44f, 0f, tones.shade, tones.gleam)
    // The cliff, its lighthouse and the beam that sweeps the sea.
    val lx = cx - 58f
    group(lx, 33f, motion = { t -> scaleX = wave(t, 2); alpha = 0.55f }) {
        poly(tones.disc.copy(alpha = if (tones.isNight) 0.28f else 0.5f), lx, 32f, lx + 150f, 14f, lx + 150f, 44f, lx, 35f)
    }
    group(depth = 0.06f) {
        poly(tones.near, lx - 120f, 110f, lx - 120f, 74f, lx - 60f, 71f, lx + 13f, 71f, lx + 19f, 77f, lx + 16f, 86f, lx + 24f, 110f)
        poly(tones.front, lx + 13f, 71f, lx + 19f, 77f, lx + 16f, 86f, lx + 24f, 110f, lx + 2f, 110f, lx + 6f, 88f, lx + 3f, 79f)
        poly(tones.gleam, lx - 7f, 71f, lx - 4.6f, 40f, lx + 4.6f, 40f, lx + 7f, 71f)
        for (i in 0 until 3) {
            val y = 66f - i * 10f
            fun half(at: Float) = 4.6f + (at - 40f) / 31f * 2.4f
            poly(tones.base, lx - half(y), y, lx - half(y - 5f), y - 5f, lx + half(y - 5f), y - 5f, lx + half(y), y)
        }
        poly(tones.shade.copy(alpha = 0.45f), lx + 2f, 71f, lx + 1.4f, 40f, lx + 4.6f, 40f, lx + 7f, 71f)
        box(tones.dark, lx, 40f, 12f, 1.6f)
        box(tones.warm, lx, 38.4f, 6f, 6f)
        box(tones.dark, lx, 38.4f, 0.8f, 6f)
        spire(lx, 32.6f, 9f, 6f)
        cottage(lx - 24f, 71f, 14f)
        for ((dx, s) in listOf(-44f to 14f, -58f to 17f, -74f to 13f)) tree(lx + dx, 72f, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
    }
}

private fun ArtBuilder.ship(x: Float, y: Float, s: Float, phase: Float, hull: Color, sail: Color) = group(x, y, motion = { t ->
    dy = u(s * 0.035f) * wave(t, 4, phase)
    dx = u(s * 0.12f) * wave(t, 1, phase)
    turn = 1.8f * wave(t, 4, phase + 0.25f)
}) {
    box(tones.dark, x - s * 0.02f, y - s * 0.12f, s * 0.03f, s * 0.92f)
    box(tones.dark, x + s * 0.27f, y - s * 0.12f, s * 0.025f, s * 0.66f)
    fun sail(sx: Float, top: Float, bottom: Float, wide: Float) {
        shape(sail) {
            move(x + sx - wide * 0.42f, y - top)
            line(x + sx + wide * 0.42f, y - top)
            curve(x + sx + wide * 0.72f, y - (top + bottom) / 2, x + sx + wide * 0.68f, y - bottom - (top - bottom) * 0.2f, x + sx + wide * 0.5f, y - bottom)
            line(x + sx - wide * 0.5f, y - bottom)
            curve(x + sx - wide * 0.3f, y - bottom - (top - bottom) * 0.3f, x + sx - wide * 0.3f, y - (top + bottom) / 2, x + sx - wide * 0.42f, y - top)
            close()
        }
        shape(tones.light) {
            move(x + sx + wide * 0.14f, y - top)
            line(x + sx + wide * 0.42f, y - top)
            curve(x + sx + wide * 0.72f, y - (top + bottom) / 2, x + sx + wide * 0.68f, y - bottom - (top - bottom) * 0.2f, x + sx + wide * 0.5f, y - bottom)
            line(x + sx + wide * 0.22f, y - bottom)
            curve(x + sx + wide * 0.4f, y - bottom - (top - bottom) * 0.3f, x + sx + wide * 0.34f, y - (top + bottom) / 2, x + sx + wide * 0.14f, y - top)
            close()
        }
    }
    sail(-s * 0.02f, s * 0.98f, s * 0.64f, s * 0.36f)
    sail(-s * 0.02f, s * 0.6f, s * 0.2f, s * 0.48f)
    sail(s * 0.27f, s * 0.72f, s * 0.24f, s * 0.28f)
    poly(sail, x - s * 0.1f, y - s * 0.9f, x - s * 0.1f, y - s * 0.2f, x - s * 0.52f, y - s * 0.2f)
    flag(x - s * 0.02f, y - s * 0.98f, s * 0.14f)
    shape(hull) {
        move(x - s * 0.5f, y - s * 0.17f)
        line(x + s * 0.5f, y - s * 0.2f)
        curve(x + s * 0.46f, y - s * 0.04f, x + s * 0.4f, y + s * 0.05f, x + s * 0.3f, y + s * 0.07f)
        line(x - s * 0.3f, y + s * 0.07f)
        curve(x - s * 0.4f, y + s * 0.02f, x - s * 0.46f, y - s * 0.07f, x - s * 0.5f, y - s * 0.17f)
        close()
    }
    poly(tones.gleam, x - s * 0.47f, y - s * 0.1f, x + s * 0.475f, y - s * 0.12f, x + s * 0.465f, y - s * 0.085f, x - s * 0.455f, y - s * 0.065f)
}

/** 5 · Essential endgames: few things left on a wide desert. */
private fun ArtBuilder.desert() {
    stars(40, 5)
    sun(cx - 30f, 42f, 19f)
    cloud(cx + 80f, 20f, 26f)
    group(depth = 0.32f) {
        pyramid(cx + 58f, 76f, 74f, 42f, tones.far, tones.mid)
        pyramid(cx + 98f, 77f, 50f, 27f, tones.far, tones.mid)
        pyramid(cx - 106f, 77f, 64f, 34f, tones.far, tones.mid)
    }
    birds(cx + 6f, 20f, 2)
    dunes(tones.mid, lerp(tones.mid, tones.near, 0.45f), 76f, 9f, 0.2f, 0.2f)
    // An oasis.
    group(depth = 0.12f) {
        palm(cx - 66f, 82f, 40f, 0.14f, tones.front, tones.front)
        palm(cx - 76f, 82f, 30f, -0.16f, tones.front, tones.front)
    }
    dunes(tones.near, lerp(tones.near, tones.front, 0.5f), 83f, 7f, 2.4f, 0.1f)
    group(depth = 0.1f) { statue(ArtPiece.KING, cx + 14f, 87f, 52f, plinth = false) }
    group(depth = 0.1f) {
        // The king's long shadow on the sand.
        poly(tones.front.copy(alpha = 0.5f), cx + 26f, 86.4f, cx + 92f, 90f, cx + 90f, 92f, cx + 14f, 88f)
    }
}

private fun ArtBuilder.pyramid(x: Float, y: Float, pw: Float, ph: Float, lit: Color, shaded: Color) {
    poly(lit, x - pw / 2, y, x + pw * 0.06f, y - ph, x + pw * 0.2f, y)
    poly(shaded, x + pw * 0.06f, y - ph, x + pw / 2, y, x + pw * 0.2f, y)
}

private fun ArtBuilder.dunes(lit: Color, shaded: Color, y: Float, swell: Float, phase: Float, depth: Float) {
    hills(lit, y, swell, 1.5f, phase, depth)
    group(depth = depth) {
        // The lee side of each crest.
        val step = 100f / 1.5f * (2 * PI).toFloat()
        var crest = cx + (PI.toFloat() / 2 - phase) * 100f / 1.5f - step * 3
        while (crest < w + step) {
            val top = hillAt(crest, y, swell, 1.5f, phase)
            shape(shaded) {
                move(crest, top)
                curve(crest + 14f, top + 8f, crest + 2f, top + 16f, crest + 26f, h + 40f)
                line(crest + 120f, h + 40f)
                curve(crest + 90f, hillAt(crest + 90f, y, swell, 1.5f, phase) + 10f, crest + 40f, hillAt(crest + 40f, y, swell, 1.5f, phase) + 0.6f, crest, top)
                close()
            }
            crest += step
        }
    }
}

/** 6 · Strategy: the whole valley seen from above, its aqueduct and its balloons. */
private fun ArtBuilder.valley() {
    stars(30, 6)
    sun(cx + 70f, 24f, 9f)
    cloud(cx - 30f, 18f, 28f)
    group(depth = 0.36f) {
        mountain(cx - 60f, 78f, 130f, 54f, tones.far, lerp(tones.far, tones.mid, 0.45f), tones.cloud)
        mountain(cx + 66f, 78f, 120f, 44f, tones.far, lerp(tones.far, tones.mid, 0.45f), tones.cloud)
        mountain(cx + 150f, 78f, 90f, 50f, tones.far, lerp(tones.far, tones.mid, 0.45f), tones.cloud)
    }
    hills(tones.mid, 74f, 6f, 1.9f, 3.4f, depth = 0.24f)
    // The aqueduct, two rows of arches.
    group(depth = 0.2f) {
        val y = 86f
        val top = 56f
        box(tones.base, cx, top + 4f, w + 20f, 4f)
        box(tones.light, cx, top + 1.4f, w + 20f, 1.4f)
        var x = cx - 16f * (w / 32f + 1).toInt()
        while (x < w + 16f) {
            shape(tones.base) {
                move(x - 8f, top + 3f)
                line(x + 8f, top + 3f)
                line(x + 8f, y)
                line(x + 5.8f, y)
                line(x + 5.8f, top + 14f)
                curve(x + 5.8f, top + 5f, x - 5.8f, top + 5f, x - 5.8f, top + 14f)
                line(x - 5.8f, y)
                line(x - 8f, y)
                close()
            }
            poly(tones.shade, x + 6.9f, top + 4f, x + 8f, top + 4f, x + 8f, y, x + 6.9f, y)
            x += 16f
        }
    }
    hills(tones.near, 83f, 5f, 1.5f, 0.9f, depth = 0.08f)
    group(depth = 0.08f) {
        for ((dx, s) in listOf(-120f to 26f, -106f to 32f, -92f to 24f, -46f to 20f, 40f to 22f, 98f to 26f, 112f to 34f, 128f to 26f)) {
            cypress(cx + dx, hillAt(cx + dx, 83f, 5f, 1.5f, 0.9f) + 2f, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
        }
    }
    balloon(cx - 40f, 34f, 30f, 0f)
    balloon(cx + 34f, 26f, 20f, 0.4f)
    balloon(cx + 100f, 40f, 16f, 0.7f)
}

internal fun ArtBuilder.balloon(x: Float, y: Float, s: Float, phase: Float) = group(x, y + s * 0.5f, depth = 0.05f, motion = { t ->
    dy = u(s * 0.12f) * wave(t, 2, phase)
    dx = u(s * 0.16f) * wave(t, 1, phase + 0.2f)
    turn = 2f * wave(t, 2, phase + 0.3f)
}) {
    fun gore(color: Color, a: Float, b: Float) = shape(color) {
        move(x, y - s * 0.5f)
        curve(x + a * s * 1.33f, y - s * 0.5f, x + a * s * 1.2f, y + s * 0.12f, x + a * s * 0.3f, y + s * 0.42f)
        line(x + b * s * 0.3f, y + s * 0.42f)
        curve(x + b * s * 1.2f, y + s * 0.12f, x + b * s * 1.33f, y - s * 0.5f, x, y - s * 0.5f)
        close()
    }
    gore(tones.base, -0.5f, 0.5f)
    gore(tones.gleam, -0.36f, -0.14f)
    gore(tones.shade, 0.3f, 0.5f)
    gore(tones.light, 0.06f, 0.24f)
    poly(tones.dark, x - s * 0.13f, y + s * 0.42f, x - s * 0.11f, y + s * 0.42f, x - s * 0.07f, y + s * 0.58f, x - s * 0.09f, y + s * 0.58f)
    poly(tones.dark, x + s * 0.13f, y + s * 0.42f, x + s * 0.11f, y + s * 0.42f, x + s * 0.07f, y + s * 0.58f, x + s * 0.09f, y + s * 0.58f)
    box(tones.dark, x, y + s * 0.7f, s * 0.2f, s * 0.13f, s * 0.03f)
}

/** 7 · Calculation: an observatory reading far into the sky. */
private fun ArtBuilder.observatory() {
    stars(60, 7, bottom = 66f, always = true)
    shootingStar(cx - 74f, 12f, 0.15f)
    shootingStar(cx + 30f, 8f, 0.62f)
    sun(cx - 66f, 26f, 8f)
    // A constellation shaped like a knight's jump.
    group(depth = 0.7f) {
        val dots = listOf(46f to 18f, 60f to 12f, 74f to 6f, 82f to 21f)
        for ((a, b) in dots.zipWithNext()) {
            val (ax, ay) = a
            val (bx, by) = b
            val len = kotlin.math.hypot(bx - ax, by - ay)
            val nx = -(by - ay) / len * 0.22f
            val ny = (bx - ax) / len * 0.22f
            poly(tones.light.copy(alpha = 0.6f), cx + ax + nx, ay + ny, cx + bx + nx, by + ny, cx + bx - nx, by - ny, cx + ax - nx, ay - ny)
        }
        dots.forEachIndexed { i, (x, y) ->
            group(cx + x, y, motion = { t -> scaleX = 1f + 0.3f * wave(t, 4, i * 0.2f); scaleY = scaleX }) { sparkle(if (tones.isNight) tones.disc else tones.base, cx + x, y, 3.4f) }
        }
    }
    group(depth = 0.34f) {
        mountain(cx - 96f, 80f, 120f, 40f, tones.far, lerp(tones.far, tones.mid, 0.45f))
        mountain(cx + 108f, 80f, 130f, 46f, tones.far, lerp(tones.far, tones.mid, 0.45f))
    }
    hills(tones.mid, 78f, 7f, 1.8f, 1.4f, depth = 0.2f)
    group(depth = 0.08f) {
        // The hill it stands on, and the way up.
        shape(tones.near) {
            move(cx - 120f, 120f)
            curve(cx - 60f, 92f, cx - 44f, 74f, cx - 14f, 73f)
            line(cx + 18f, 73f)
            curve(cx + 48f, 75f, cx + 70f, 94f, cx + 130f, 120f)
            close()
        }
        wall(cx - 26f, 76f, 22f, 13f, tones.light, tones.base)
        battlements(cx - 26f, 63f, 22f, 4, 2.4f, tones.light, tones.base)
        window(cx - 32f, 73f, 3f, 5.6f)
        window(cx - 24f, 73f, 3f, 5.6f)
        wall(cx + 2f, 76f, 34f, 22f, tones.gleam, tones.light)
        box(tones.base, cx + 2f, 55.4f, 37f, 2.4f)
        // The telescope turns slowly in the dome.
        val hx = cx + 4f
        val hy = 46f
        group(hx, hy, motion = { t -> turn = 7f * wave(t, 1) }) {
            poly(tones.dark, hx - 1f, hy - 1.4f, hx + 23f, hy - 25.6f, hx + 28f, hy - 20.6f, hx + 4f, hy + 3.6f)
            poly(tones.shade, hx + 21.4f, hy - 28f, hx + 24.6f, hy - 31.2f, hx + 33.4f, hy - 22.2f, hx + 30f, hy - 19f)
        }
        shape(tones.base) {
            move(cx - 15f, 53f)
            curve(cx - 15f, 30f, cx + 19f, 30f, cx + 19f, 53f)
            close()
        }
        shape(tones.shade) {
            move(cx + 8f, 36.6f)
            curve(cx + 15f, 39f, cx + 19f, 45f, cx + 19f, 53f)
            line(cx + 9f, 53f)
            curve(cx + 11f, 46f, cx + 11f, 41f, cx + 8f, 36.6f)
            close()
        }
        shape(tones.light) {
            move(cx - 12f, 53f)
            curve(cx - 12f, 44f, cx - 8f, 39f, cx - 3f, 37f)
            curve(cx - 7f, 41f, cx - 8.4f, 46f, cx - 8.4f, 53f)
            close()
        }
        window(cx - 7f, 72f, 3.6f, 8f)
        window(cx + 3f, 72f, 3.6f, 8f)
        window(cx + 13f, 72f, 3.6f, 8f)
        for ((dx, s) in listOf(-74f to 22f, -62f to 28f, 50f to 24f, 64f to 30f, 80f to 22f)) {
            pine(cx + dx, 96f - 0.1f * s, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
        }
    }
}

/** 8 · Attacking the king: a fortress under a volcano. */
private fun ArtBuilder.volcano() {
    stars(26, 8, bottom = 40f)
    group(depth = 0.3f) {
        smoke(cx + 2f, 25f, 20f, tones.cloud, puffs = 5)
        smoke(cx - 6f, 27f, 14f, lerp(tones.cloud, tones.halo, 0.5f), puffs = 4)
        poly(tones.far, cx - 96f, 84f, cx - 40f, 52f, cx - 13f, 24f, cx + 15f, 24f, cx + 44f, 54f, cx + 100f, 84f)
        poly(lerp(tones.far, tones.mid, 0.55f), cx + 15f, 24f, cx + 44f, 54f, cx + 100f, 84f, cx + 14f, 84f, cx + 20f, 58f, cx + 7f, 40f)
        // Lava, glowing slowly.
        val hot = tones.ember
        oval(tones.dark, cx + 1f, 24.4f, 14f, 2.6f)
        group(cx, 24f, motion = { t -> alpha = 0.8f + 0.2f * wave(t, 6) }) {
            oval(hot, cx + 1f, 25f, 10.4f, 1.7f)
            oval(tones.warm, cx + 1f, 25.2f, 6.4f, 1f)
            shape(hot) {
                move(cx - 7f, 25f)
                curve(cx - 9f, 36f, cx - 18f, 42f, cx - 17f, 54f)
                curve(cx - 16.4f, 60f, cx - 24f, 62f, cx - 24f, 70f)
                curve(cx - 18f, 64f, cx - 12.6f, 62f, cx - 13f, 53f)
                curve(cx - 13.4f, 44f, cx - 3f, 38f, cx - 1f, 25f)
                close()
            }
            shape(hot) {
                move(cx + 5f, 25f)
                curve(cx + 8f, 34f, cx + 18f, 40f, cx + 21f, 52f)
                curve(cx + 23f, 46f, cx + 14f, 36f, cx + 10f, 25f)
                close()
            }
        }
    }
    hills(tones.mid, 78f, 6f, 2.3f, 0.2f, depth = 0.2f)
    group(depth = 0.2f) {
        for ((dx, bh) in listOf(-140f to 26f, -118f to 34f, 122f to 36f, 146f to 24f)) {
            poly(lerp(tones.mid, tones.near, 0.5f), cx + dx - 12f, 84f, cx + dx - 3f, 84f - bh, cx + dx + 4f, 84f - bh * 0.8f, cx + dx + 14f, 84f)
        }
    }
    hills(tones.near, 84f, 4f, 1.6f, 2.2f, depth = 0.08f)
    group(depth = 0.08f) {
        tower(cx - 62f, 88f, 15f, 36f, flag = true)
        tower(cx + 62f, 88f, 15f, 36f, flag = true)
        wall(cx - 40f, 88f, 30f, 17f, tones.light, tones.base)
        battlements(cx - 40f, 71f, 30f, 5, 3.4f, tones.light, tones.base)
        wall(cx + 40f, 88f, 30f, 17f, tones.light, tones.base)
        battlements(cx + 40f, 71f, 30f, 5, 3.4f, tones.light, tones.base)
        statue(ArtPiece.KING, cx, 89f, 42f)
    }
    drift(18, 81, rise = 1f, sway = 5f, top = 4f, bottom = 78f) { x, y, random -> oval(if (random.nextInt(3) == 0) tones.warm else tones.ember, x, y, 0.6f + random.nextFloat() * 0.7f) }
}

/** 9 · Advanced endgames: a narrow bridge over the canyon. */
private fun ArtBuilder.canyon() {
    stars(34, 9)
    sun(cx + 4f, 36f, 14f)
    cloud(cx - 74f, 22f, 28f)
    cloud(cx + 86f, 16f, 24f, laps = 2)
    fun mesa(x: Float, y: Float, mw: Float, mh: Float, lit: Color, shaded: Color, band: Color) {
        poly(lit, x - mw / 2, y, x - mw * 0.36f, y - mh * 0.5f, x - mw * 0.33f, y - mh, x + mw * 0.33f, y - mh, x + mw * 0.36f, y - mh * 0.5f, x + mw / 2, y)
        poly(shaded, x + mw * 0.08f, y - mh, x + mw * 0.33f, y - mh, x + mw * 0.36f, y - mh * 0.5f, x + mw / 2, y, x + mw * 0.14f, y, x + mw * 0.05f, y - mh * 0.5f)
        poly(band, x - mw * 0.345f, y - mh * 0.78f, x + mw * 0.345f, y - mh * 0.78f, x + mw * 0.35f, y - mh * 0.7f, x - mw * 0.35f, y - mh * 0.7f)
    }
    group(depth = 0.34f) {
        val band = lerp(tones.far, tones.mid, 0.3f)
        mesa(cx - 34f, 80f, 40f, 30f, tones.far, lerp(tones.far, tones.mid, 0.5f), band)
        mesa(cx + 38f, 80f, 34f, 38f, tones.far, lerp(tones.far, tones.mid, 0.5f), band)
        mesa(cx + 128f, 80f, 60f, 44f, tones.far, lerp(tones.far, tones.mid, 0.5f), band)
        mesa(cx - 128f, 80f, 60f, 40f, tones.far, lerp(tones.far, tones.mid, 0.5f), band)
    }
    // An eagle turning over the gap.
    group(cx, 40f, motion = { t ->
        dx = u(34f) * wave(t, 2)
        dy = u(7f) * wave(t, 2, 0.25f)
        scaleX = if (wave(t, 2, 0.25f) >= 0f) 1f else -1f
    }) {
        shape(tones.dark) {
            move(cx - 11f, 25f)
            curve(cx - 6f, 21f, cx - 2f, 25f, cx, 27f)
            curve(cx + 2f, 25f, cx + 6f, 21f, cx + 11f, 25f)
            curve(cx + 6f, 24.6f, cx + 4f, 27f, cx + 2f, 29f)
            line(cx + 3.6f, 33f)
            line(cx, 31f)
            line(cx - 3.6f, 33f)
            line(cx - 2f, 29f)
            curve(cx - 4f, 27f, cx - 6f, 24.6f, cx - 11f, 25f)
            close()
        }
    }
    water(86f, 91, tones.mid, depth = 0.16f)
    group(depth = 0.08f) {
        for (side in listOf(-1f, 1f)) {
            fun x(v: Float) = cx + side * v
            val lit = lerp(tones.near, tones.base, if (side < 0) 0.8f else 0.5f)
            val shaded = lerp(tones.front, tones.shade, if (side < 0) 0.8f else 0.5f)
            poly(lit, x(30f), 110f, x(36f), 78f, x(34f), 60f, x(240f), 58f, x(240f), 110f)
            poly(shaded, x(30f), 110f, x(36f), 78f, x(34f), 60f, x(48f), 60f, x(46f), 80f, x(54f), 110f)
            poly(tones.light.copy(alpha = if (side < 0) 0.5f else 0.22f), x(34f), 60f, x(240f), 58f, x(240f), 61f, x(34.4f), 63f)
            poly(shaded, x(47f), 72f, x(240f), 70f, x(240f), 74f, x(46.8f), 76f)
        }
        // The rope bridge, swinging a little.
        group(cx, 60f, motion = { t -> scaleY = 1f + 0.12f * wave(t, 3); }) {
            fun rope(y: Float, sag: Float, thick: Float, color: Color) = shape(color) {
                move(cx - 36f, y)
                curve(cx - 14f, y + sag, cx + 14f, y + sag, cx + 36f, y)
                line(cx + 36f, y + thick)
                curve(cx + 14f, y + sag + thick, cx - 14f, y + sag + thick, cx - 36f, y + thick)
                close()
            }
            rope(60f, 12f, 1.8f, tones.dark)
            rope(52f, 11f, 0.7f, tones.dark)
            for (i in -5..5) {
                val k = i / 6f
                val sag = 0.75f * (1 - k * k)
                box(tones.dark, cx + i * 6f, 61f + 12f * sag, 0.5f, 8.6f + sag)
            }
        }
        for (side in listOf(-1f, 1f)) {
            box(tones.dark, cx + side * 36f, 61f, 1.6f, 11f)
            box(tones.dark, cx + side * 39f, 61f, 1.6f, 11f)
        }
        statue(ArtPiece.ROOK, cx - 68f, 61f, 32f, plinth = false)
        statue(ArtPiece.KING, cx + 64f, 61f, 36f, plinth = false)
    }
}

/** 10 · The complete player: the tournament's town, the evening of the final. */
private fun ArtBuilder.city() {
    stars(30, 10)
    // Fireworks.
    fun burst(x: Float, y: Float, r: Float, phase: Float, color: Color) {
        for (i in 0 until 12) {
            val a = i * PI / 6
            val ux = cos(a).toFloat()
            val uy = sin(a).toFloat()
            val far = u(r)
            group(x, y, motion = { t ->
                val p = (t * 4 + phase) % 1f
                val out = 1f - (1f - p) * (1f - p) * (1f - p)
                dx = ux * far * out
                dy = uy * far * out + far * 0.25f * p * p
                alpha = if (p < 0.05f) 0f else ((1f - p) * 1.4f).coerceAtMost(1f)
                scaleX = 1f - p * 0.6f
                scaleY = scaleX
            }) { oval(color, x, y, 1.1f) }
        }
    }
    burst(cx - 56f, 22f, 17f, 0f, tones.warm)
    burst(cx + 50f, 16f, 14f, 0.35f, tones.base)
    burst(cx + 4f, 14f, 11f, 0.68f, if (tones.isNight) tones.gleam else tones.warm)
    val random = Random(100)
    group(depth = 0.36f) {
        var x = -6f
        while (x < w + 10f) {
            val bw = 10f + random.nextFloat() * 9f
            val bh = 24f + random.nextFloat() * 26f
            box(tones.far, x, 90f, bw, bh)
            if (random.nextInt(3) == 0) spire(x, 90f - bh, bw * 0.8f, 9f, tones.far, tones.far)
            x += bw * 0.96f
        }
    }
    group(depth = 0.22f) {
        var x = -2f
        while (x < w + 10f) {
            val bw = 12f + random.nextFloat() * 10f
            val bh = 16f + random.nextFloat() * 22f
            wall(x, 92f, bw, bh, tones.mid, lerp(tones.mid, tones.near, 0.6f))
            if (tones.isNight) {
                for (row in 0 until (bh / 6f).toInt()) for (col in 0 until 3) if (random.nextInt(3) == 0) {
                    box(tones.warm.copy(alpha = 0.7f), x - bw * 0.3f + col * bw * 0.26f, 92f - bh + 5f + row * 6f, 1.6f, 2.4f)
                }
            }
            x += bw * 1.02f
        }
    }
    hills(tones.near, 85f, 3f, 1.2f, 0.4f, depth = 0.08f)
    group(depth = 0.08f) {
        // The hall of the final: steps, columns, a pediment, and the queen above.
        val y = 88f
        statue(ArtPiece.QUEEN, cx, y - 42.4f, 28f, plinth = false)
        box(tones.gleam, cx, y - 39f, 22f, 3.6f)
        poly(tones.light, cx - 36f, y - 32f, cx, y - 43f, cx + 36f, y - 32f)
        poly(tones.base, cx, y - 43f, cx + 36f, y - 32f, cx + 6f, y - 32f)
        box(tones.gleam, cx, y - 28f, 74f, 4f)
        box(tones.shade, cx, y - 4f, 64f, 24f)
        for (i in -3..3) {
            box(tones.gleam, cx + i * 10f, y - 4f, 5f, 24f)
            box(tones.light, cx + i * 10f + 1.6f, y - 4f, 1.8f, 24f)
            box(tones.gleam, cx + i * 10f, y - 26f, 6.6f, 2f)
        }
        if (tones.isNight) for (i in -3..2) box(tones.warm, cx + i * 10f + 5f, y - 4f, 2.6f, 14f, 1.3f)
        box(tones.light, cx, y - 2f, 76f, 2.2f)
        box(tones.base, cx, y + 0.4f, 84f, 2.4f)
        flag(cx - 34f, y - 32f, 9f)
        flag(cx + 34f, y - 32f, 9f)
        for ((dx, s) in listOf(-64f to 18f, -78f to 15f, 62f to 18f, 78f to 15f, -110f to 18f, 112f to 18f)) tree(cx + dx, y + 1f, s, tones.front, lerp(tones.front, tones.dark, 0.5f))
        // A lantern line from the hall to the trees.
        for (side in listOf(-1f, 1f)) for (i in 0 until 5) {
            val k = i / 4f
            val lx = cx + side * (40f + 26f * k)
            val ly = y - 26f + 10f * k + 5f * sin(PI * k).toFloat()
            group(lx, ly, motion = { t -> alpha = 0.75f + 0.25f * wave(t, 8, k) }) { oval(tones.warm, lx, ly, 1.1f) }
        }
    }
}

/** 11 · Tactical vision: crystals, where everything shines. */
private fun ArtBuilder.crystals() {
    stars(40, 11, always = true)
    sun(cx - 48f, 28f, 10f)
    fun crystal(x: Float, y: Float, cw: Float, ch: Float, lean: Float, lit: Color, face: Color, shaded: Color) {
        val tx = x + lean
        val top = y - ch
        val shoulder = top + cw * 0.72f
        poly(face, x - cw / 2, y, tx - cw / 2, shoulder, tx - cw * 0.06f, top, tx + cw / 2, shoulder + cw * 0.1f, x + cw / 2, y)
        poly(lit, x - cw / 2, y, tx - cw / 2, shoulder, tx - cw * 0.06f, top, tx - cw * 0.12f, shoulder + cw * 0.2f, x - cw * 0.12f, y)
        poly(shaded, tx - cw * 0.06f, top, tx + cw / 2, shoulder + cw * 0.1f, x + cw / 2, y, x + cw * 0.2f, y, tx + cw * 0.2f, shoulder + cw * 0.24f)
    }
    group(depth = 0.34f) {
        val shaded = lerp(tones.far, tones.mid, 0.6f)
        val face = lerp(tones.far, tones.mid, 0.25f)
        for ((dx, bh, lean) in listOf(Triple(-130f, 44f, -8f), Triple(-104f, 56f, 4f), Triple(-70f, 36f, -6f), Triple(-22f, 48f, -4f), Triple(26f, 58f, 6f), Triple(70f, 38f, 7f), Triple(104f, 52f, -4f), Triple(134f, 42f, 8f))) {
            crystal(cx + dx, 88f, 20f, bh, lean, tones.far, face, shaded)
        }
    }
    hills(tones.mid, 79f, 5f, 2f, 1.1f, depth = 0.2f)
    group(depth = 0.1f) {
        for ((dx, bh, lean) in listOf(Triple(-92f, 34f, -9f), Triple(-80f, 44f, -3f), Triple(-66f, 26f, 6f), Triple(66f, 28f, -5f), Triple(82f, 48f, 4f), Triple(98f, 32f, 10f))) {
            crystal(cx + dx, 92f, 14f, bh, lean, tones.light, tones.base, tones.shade)
        }
        hills(tones.near, 85f, 3f, 1.5f, 0.2f)
        // The heart of the cave: a queen among the tallest.
        crystal(cx - 26f, 91f, 15f, 46f, -10f, tones.light, tones.base, tones.shade)
        crystal(cx + 27f, 91f, 15f, 52f, 9f, tones.light, tones.base, tones.shade)
        statue(ArtPiece.QUEEN, cx, 89f, 50f, plinth = false, colors = PieceTones(tones.disc, tones.gleam, tones.light, tones.base, tones.shade))
        crystal(cx - 38f, 94f, 11f, 26f, -8f, tones.gleam, tones.light, tones.base)
        crystal(cx + 40f, 94f, 11f, 28f, 8f, tones.gleam, tones.light, tones.base)
        crystal(cx - 15f, 95f, 8f, 16f, -4f, tones.gleam, tones.light, tones.base)
        crystal(cx + 17f, 95f, 8f, 14f, 4f, tones.gleam, tones.light, tones.base)
    }
    glints(cx, 52f, 100f, 30f, 14, 111, if (tones.isNight) tones.disc else tones.disc, 4.2f)
    glints(cx, 60f, 60f, 26f, 6, 112, tones.warm, 3f)
}

/** 12 · Defense: a long wall in the snow. */
private fun ArtBuilder.snowWall() {
    stars(30, 12)
    sun(cx + 44f, 26f, 10f)
    val white = if (tones.isNight) lerp(tones.disc, tones.sky, 0.25f) else Color.White
    val snowShade = lerp(white, tones.far, 0.45f)
    cloud(cx - 70f, 20f, 30f)
    group(depth = 0.36f) {
        mountain(cx - 74f, 82f, 130f, 62f, tones.far, tones.mid, white)
        mountain(cx + 72f, 82f, 140f, 54f, tones.far, tones.mid, white)
        mountain(cx, 82f, 100f, 40f, tones.far, tones.mid, white)
        mountain(cx + 166f, 82f, 100f, 58f, tones.far, tones.mid, white)
    }
    hills(lerp(white, tones.far, 0.62f), 76f, 7f, 2.1f, 2.2f, depth = 0.22f)
    group(depth = 0.22f) {
        for ((dx, s) in listOf(-146f to 24f, -128f to 30f, -40f to 20f, -28f to 24f, 100f to 26f, 118f to 32f, 138f to 24f)) {
            pine(cx + dx, 80f, s, tones.near, tones.front, white)
        }
    }
    group(depth = 0.08f) {
        // The wall climbs from tower to tower.
        val towers = listOf(-190f to 74f, -112f to 84f, -44f to 76f, 34f to 84f, 104f to 72f, 190f to 80f)
        for ((a, b) in towers.zipWithNext()) {
            val steps = 8
            for (i in 0 until steps) {
                val x0 = cx + a.first + (b.first - a.first) * i / steps
                val x1 = cx + a.first + (b.first - a.first) * (i + 1) / steps
                val y = a.second + (b.second - a.second) * (i + 0.5f) / steps
                box(tones.base, (x0 + x1) / 2, y + 40f, x1 - x0 + 0.2f, 54f)
                box(tones.light, (x0 + x1) / 2, y - 13f, (x1 - x0) * 0.5f, 3f)
                box(white, (x0 + x1) / 2, y - 16f, (x1 - x0) * 0.5f, 1.2f)
            }
        }
        for ((dx, y) in towers) {
            tower(cx + dx, y + 30f, 19f, 56f, flag = dx in -60f..50f)
            box(white, cx + dx, y - 32.8f, 23f, 1.4f)
        }
    }
    hills(white, 88f, 4f, 1.6f, 0.8f, depth = 0.04f)
    group(depth = 0.04f) {
        for ((dx, s) in listOf(-84f to 26f, -70f to 20f, 68f to 22f, 82f to 28f)) pine(cx + dx, 94f, s, tones.near, tones.front, white)
        oval(snowShade, cx - 6f, 92f, 26f, 2f)
    }
    drift(34, 121, rise = -1f, sway = 6f, top = -4f, bottom = 92f) { x, y, random -> oval(white, x, y, 0.5f + random.nextFloat() * 0.8f) }
}

/** 13 · Positional play: a garden where everything is in its place. */
private fun ArtBuilder.pagoda() {
    stars(30, 13)
    sun(cx - 6f, 36f, 21f)
    cloud(cx + 84f, 24f, 28f)
    cloud(cx - 100f, 16f, 24f, laps = 2)
    group(depth = 0.36f) {
        // A volcano at rest, white at the top.
        shape(tones.far) {
            move(cx + 10f, 84f)
            curve(cx + 50f, 68f, cx + 64f, 46f, cx + 74f, 34f)
            line(cx + 88f, 34f)
            curve(cx + 98f, 46f, cx + 112f, 68f, cx + 152f, 84f)
            close()
        }
        poly(tones.cloud, cx + 74f, 34f, cx + 88f, 34f, cx + 95f, 43.6f, cx + 90f, 42f, cx + 86f, 47f, cx + 81f, 42.6f, cx + 76f, 47f, cx + 72f, 42.6f, cx + 67f, 43.4f)
    }
    birds(cx + 20f, 20f)
    hills(tones.mid, 77f, 5f, 2.1f, 0.4f, depth = 0.22f)
    water(84f, 131, lerp(tones.mid, tones.sky, 0.45f), depth = 0.1f)
    group(depth = 0.08f) {
        shape(tones.near) {
            move(cx - 200f, 120f)
            line(cx - 200f, 80f)
            curve(cx - 110f, 74f, cx - 60f, 82f, cx - 2f, 84f)
            curve(cx + 14f, 85f, cx + 16f, 90f, cx + 2f, 96f)
            line(cx + 2f, 120f)
            close()
        }
        // Four roofs, one above the other.
        val px = cx - 42f
        var y = 83f
        for (i in 0 until 4) {
            val bw = 27f - i * 4.6f
            val bh = 9.4f - i * 0.8f
            wall(px, y, bw, bh, tones.gleam, tones.light)
            for (k in -1..1) box(tones.dark, px + k * bw * 0.32f, y, 0.9f, bh)
            window(px - bw * 0.16f, y - 1.2f, 2.4f, bh * 0.6f)
            window(px + bw * 0.16f, y - 1.2f, 2.4f, bh * 0.6f)
            y -= bh
            val rw = bw * 0.94f
            fun roof(color: Color, from: Float) = shape(color) {
                move(px + rw * from, y + 0.6f)
                line(px + rw * 0.8f, y + 0.6f)
                curve(px + rw * 0.92f, y + 0.4f, px + rw, y - 1.4f, px + rw * 1.04f, y - 3.4f)
                curve(px + rw * 0.8f, y - 2f, px + rw * 0.56f, y - 3.4f, px + rw * 0.4f, y - 6.4f)
                line(px + rw * (if (from < 0) -0.4f else 0.12f), y - 6.4f)
                if (from < 0) {
                    curve(px - rw * 0.56f, y - 3.4f, px - rw * 0.8f, y - 2f, px - rw * 1.04f, y - 3.4f)
                    curve(px - rw, y - 1.4f, px - rw * 0.92f, y + 0.4f, px - rw * 0.8f, y + 0.6f)
                }
                close()
            }
            roof(tones.base, -0.8f)
            roof(tones.shade, 0.2f)
            y -= 5.4f
        }
        box(tones.dark, px, y + 1f, 1.2f, 11f)
        oval(tones.warm, px, y - 10f, 1.7f)
        // The bridge to the other bank.
        shape(tones.shade) {
            move(cx - 4f, 88f)
            curve(cx + 14f, 74f, cx + 44f, 74f, cx + 62f, 88f)
            line(cx + 57f, 88.6f)
            curve(cx + 42f, 78.6f, cx + 16f, 78.6f, cx + 1f, 88.6f)
            close()
        }
        for (i in 0 until 7) {
            val k = i / 6f
            box(tones.base, cx + 2f + 54f * k, 85.6f - 8.6f * sin(PI * k).toFloat(), 1.2f, 6.4f)
        }
        shape(tones.base) {
            move(cx + 1f, 80.4f)
            curve(cx + 16f, 68f, cx + 42f, 68f, cx + 57f, 80.4f)
            line(cx + 57f, 81.8f)
            curve(cx + 42f, 69.6f, cx + 16f, 69.6f, cx + 1f, 81.8f)
            close()
        }
        shape(tones.near) {
            move(cx + 210f, 120f)
            line(cx + 210f, 82f)
            curve(cx + 130f, 76f, cx + 90f, 83f, cx + 62f, 85f)
            curve(cx + 48f, 87f, cx + 48f, 92f, cx + 62f, 97f)
            line(cx + 62f, 120f)
            close()
        }
        statue(ArtPiece.BISHOP, cx + 76f, 86f, 28f)
        blossom(cx - 82f, 82f, 40f)
        blossom(cx + 108f, 82f, 44f)
    }
    drift(20, 132, rise = -1f, sway = 12f, top = 20f, bottom = 92f, spin = 1.5f) { x, y, random -> oval(if (random.nextBoolean()) tones.light else tones.gleam, x, y, 1.3f, 0.7f) }
}

/** A cherry tree in blossom. */
private fun ArtBuilder.blossom(x: Float, y: Float, s: Float) {
    shape(tones.dark) {
        move(x - s * 0.05f, y)
        curve(x - s * 0.02f, y - s * 0.24f, x - s * 0.14f, y - s * 0.34f, x - s * 0.24f, y - s * 0.52f)
        line(x - s * 0.19f, y - s * 0.52f)
        curve(x - s * 0.1f, y - s * 0.4f, x - s * 0.01f, y - s * 0.36f, x + s * 0.02f, y - s * 0.3f)
        curve(x + s * 0.06f, y - s * 0.42f, x + s * 0.14f, y - s * 0.5f, x + s * 0.24f, y - s * 0.6f)
        line(x + s * 0.27f, y - s * 0.56f)
        curve(x + s * 0.16f, y - s * 0.42f, x + s * 0.09f, y - s * 0.24f, x + s * 0.07f, y)
        close()
    }
    group(x, y, motion = { t -> turn = 1f * wave(t, 3, x * 0.02f) }) {
        shape(tones.base) {
            oval(x - s * 0.26f, y - s * 0.56f, s * 0.2f, s * 0.15f)
            oval(x + s * 0.28f, y - s * 0.6f, s * 0.21f, s * 0.16f)
            oval(x, y - s * 0.68f, s * 0.26f, s * 0.2f)
        }
        shape(tones.light) {
            oval(x - s * 0.3f, y - s * 0.62f, s * 0.16f, s * 0.11f)
            oval(x - s * 0.05f, y - s * 0.76f, s * 0.2f, s * 0.13f)
            oval(x + s * 0.24f, y - s * 0.67f, s * 0.15f, s * 0.1f)
        }
        shape(tones.gleam) {
            oval(x - s * 0.34f, y - s * 0.66f, s * 0.07f, s * 0.045f)
            oval(x - s * 0.1f, y - s * 0.82f, s * 0.09f, s * 0.05f)
            oval(x + s * 0.2f, y - s * 0.71f, s * 0.06f, s * 0.04f)
        }
    }
}

/** 14 · Master endgames: ice, silence, and the northern lights. */
private fun ArtBuilder.ice() {
    stars(50, 14, bottom = 50f, always = true)
    // The lights: flat ribbons folding slowly.
    group(depth = 0.6f) {
        for (i in 0 until 3) {
            val y = 14f + i * 9f
            val tone = listOf(tones.light, tones.halo, tones.base)[i].copy(alpha = if (tones.isNight) 0.34f else 0.42f)
            group(cx, y, motion = { t ->
                dy = u(3f) * wave(t, 2, i * 0.3f)
                scaleX = 1.12f + 0.1f * wave(t, 1, i * 0.27f)
                scaleY = 1f + 0.22f * wave(t, 3, i * 0.4f)
                alpha = 0.75f + 0.25f * wave(t, 2, i * 0.35f)
            }) {
                shape(tone) {
                    val left = -20f
                    val step = (w + 40f) / 4
                    move(left, y + 10f)
                    for (k in 0 until 4) {
                        val x = left + k * step
                        val up = if ((k + i) % 2 == 0) -9f else 9f
                        curve(x + step * 0.35f, y + 10f + up, x + step * 0.65f, y + 10f + up, x + step, y + 10f)
                    }
                    line(left + 4 * step, y - 4f)
                    for (k in 3 downTo 0) {
                        val x = left + k * step
                        val up = if ((k + i) % 2 == 0) -7f else 7f
                        curve(x + step * 0.65f, y - 4f + up, x + step * 0.35f, y - 4f + up, x, y - 4f)
                    }
                    close()
                }
            }
        }
    }
    val white = if (tones.isNight) lerp(tones.disc, tones.base, 0.22f) else Color.White
    fun berg(x: Float, y: Float, s: Float, lit: Color, shaded: Color) {
        poly(lit, x - s * 0.5f, y, x - s * 0.36f, y - s * 0.4f, x - s * 0.18f, y - s * 0.5f, x - s * 0.02f, y - s * 0.86f, x + s * 0.16f, y - s * 0.56f, x + s * 0.34f, y - s * 0.42f, x + s * 0.52f, y)
        poly(shaded, x - s * 0.02f, y - s * 0.86f, x + s * 0.16f, y - s * 0.56f, x + s * 0.34f, y - s * 0.42f, x + s * 0.52f, y, x + s * 0.12f, y, x + s * 0.18f, y - s * 0.24f, x + s * 0.02f, y - s * 0.42f)
    }
    group(depth = 0.34f) {
        berg(cx - 104f, 70f, 56f, tones.far, tones.mid)
        berg(cx + 20f, 70f, 40f, tones.far, tones.mid)
        berg(cx + 100f, 70f, 66f, tones.far, tones.mid)
    }
    water(68f, 141, tones.near, lerp(tones.near, tones.gleam, 0.45f), depth = 0.2f)
    group(cx - 58f, 80f, depth = 0.12f, motion = { t -> dy = u(0.8f) * wave(t, 2) }) {
        berg(cx - 58f, 80f, 48f, white, tones.light)
        poly(tones.light.copy(alpha = 0.35f), cx - 82f, 80f, cx - 33f, 80f, cx - 44f, 86f, cx - 70f, 87f)
    }
    group(cx + 84f, 78f, depth = 0.14f, motion = { t -> dy = u(0.7f) * wave(t, 2, 0.4f) }) { berg(cx + 84f, 78f, 30f, white, tones.light) }
    group(depth = 0.06f) {
        // A floe, a king and a pawn: the last two on the ice.
        poly(white, cx - 34f, 90f, cx - 22f, 85f, cx + 40f, 84f, cx + 56f, 89f, cx + 40f, 95f, cx - 20f, 96f)
        poly(tones.light, cx - 34f, 90f, cx - 20f, 96f, cx + 40f, 95f, cx + 56f, 89f, cx + 56f, 93f, cx + 40f, 100f, cx - 20f, 101f, cx - 34f, 94f)
        statue(ArtPiece.KING, cx + 6f, 91f, 48f, plinth = false)
        statue(ArtPiece.PAWN, cx + 35f, 91f, 25f, plinth = false, colors = PieceTones(tones.disc, tones.gleam, tones.gleam, tones.light, tones.shade))
    }
    drift(16, 142, rise = -1f, sway = 6f, top = 0f, bottom = 90f) { x, y, random -> oval(white, x, y, 0.4f + random.nextFloat() * 0.6f) }
}

/** 15 · Opening mastery: a country made of books. */
private fun ArtBuilder.library() {
    stars(26, 15)
    sun(cx + 66f, 26f, 10f)
    cloud(cx - 74f, 20f, 28f)
    fun spines(random: Random, x0: Float, x1: Float, y: Float, low: Float, high: Float, tonesOf: List<Color>) {
        var x = x0
        var i = 0
        while (x < x1) {
            val bw = 5f + random.nextFloat() * 6f
            val bh = low + random.nextFloat() * (high - low)
            val tone = tonesOf[i % tonesOf.size]
            box(tone, x + bw / 2, y, bw - 0.7f, bh, 0.8f)
            val band = lerp(tone, tones.gleam, 0.35f)
            box(band, x + bw / 2, y - bh * 0.76f, bw - 0.7f, 1.4f)
            box(band, x + bw / 2, y - bh * 0.16f, bw - 0.7f, 1.4f)
            x += bw
            i++
        }
    }
    group(depth = 0.34f) { spines(Random(151), -6f, w + 6f, 92f, 34f, 58f, listOf(tones.far, lerp(tones.far, tones.mid, 0.35f), lerp(tones.far, tones.mid, 0.15f))) }
    group(depth = 0.2f) {
        val palette = listOf(tones.mid, lerp(tones.mid, tones.near, 0.55f), lerp(tones.mid, tones.near, 0.25f))
        spines(Random(152), -6f, cx - 34f, 94f, 24f, 42f, palette)
        spines(Random(153), cx + 36f, w + 8f, 94f, 24f, 42f, palette)
    }
    // Pages in flight.
    val sheets = Random(154)
    repeat(7) { i ->
        val x = cx + (sheets.nextFloat() - 0.5f) * 180f
        val y = 16f + sheets.nextFloat() * 30f
        val phase = sheets.nextFloat()
        val s = 5f + sheets.nextFloat() * 3f
        group(x, y, motion = { t ->
            dx = u(14f) * wave(t, 1, phase)
            dy = u(6f) * wave(t, 2, phase)
            turn = 16f * wave(t, 2, phase + 0.2f)
            scaleX = 0.7f + 0.3f * wave(t, 4 + i % 3, phase)
        }) {
            shape(tones.gleam) {
                move(x - s * 0.7f, y - s * 0.4f)
                curve(x - s * 0.2f, y - s * 0.8f, x + s * 0.2f, y, x + s * 0.7f, y - s * 0.4f)
                line(x + s * 0.7f, y + s * 0.5f)
                curve(x + s * 0.2f, y + s * 0.9f, x - s * 0.2f, y + s * 0.1f, x - s * 0.7f, y + s * 0.5f)
                close()
            }
            box(tones.base, x, y + s * 0.02f, s * 0.7f, s * 0.08f)
            box(tones.base, x, y + s * 0.26f, s * 0.7f, s * 0.08f)
        }
    }
    group(depth = 0.08f) {
        // Three volumes lying down, an open book on top, and the bishop who reads it.
        fun volume(x: Float, y: Float, bw: Float, bh: Float, cover: Color, shaded: Color) {
            box(tones.gleam, x + 1.6f, y - 1f, bw - 4f, bh - 2f)
            for (i in 1..2) box(tones.light, x + 1.6f, y - 1f - (bh - 2f) * i / 3f, bw - 4f, 0.5f)
            box(cover, x, y - bh + 1.4f, bw, 1.6f, 0.8f)
            box(shaded, x, y, bw, 1.6f, 0.8f)
            box(cover, x - bw / 2 + 1.6f, y, 3.4f, bh, 1.6f)
        }
        volume(cx, 94f, 92f, 11f, tones.base, tones.shade)
        volume(cx - 4f, 83.4f, 76f, 9.4f, tones.shade, tones.dark)
        volume(cx + 3f, 74.4f, 62f, 8f, tones.base, tones.shade)
        val y = 66f
        poly(tones.shade, cx - 30f, y, cx - 29f, y - 4f, cx, y - 1f, cx + 29f, y - 4f, cx + 30f, y, cx, y + 1.4f)
        for (side in listOf(-1f, 1f)) shape(if (side < 0) tones.disc else tones.gleam) {
            move(cx, y - 1f)
            curve(cx + side * 8f, y - 9f, cx + side * 20f, y - 9f, cx + side * 28f, y - 5f)
            line(cx + side * 28f, y - 3f)
            curve(cx + side * 20f, y - 6f, cx + side * 8f, y - 5f, cx, y)
            close()
        }
        statue(ArtPiece.BISHOP, cx + 1f, y - 2f, 42f, plinth = false)
        spines(Random(155), cx - 116f, cx - 52f, 96f, 16f, 28f, listOf(tones.near, tones.front, tones.shade))
        spines(Random(156), cx + 54f, cx + 118f, 96f, 16f, 28f, listOf(tones.front, tones.near, tones.shade))
    }
}

/** 16 · Deep calculation: down where few go. */
private fun ArtBuilder.deepSea() {
    // Light coming down through the water, in flat shafts.
    for (i in 0 until 5) {
        val x = cx - 110f + i * 52f
        group(x, -40f, depth = 0.5f, motion = { t -> turn = 2.5f * wave(t, 1, i * 0.17f); alpha = 0.7f + 0.3f * wave(t, 2, i * 0.23f) }) {
            poly(tones.halo.copy(alpha = 0.5f), x, -50f, x + 12f, -50f, x + 44f, 96f, x + 8f, 96f)
        }
    }
    group(depth = 0.36f) {
        hills(tones.far, 74f, 9f, 2.1f, 0.6f)
        // A whale, far away.
        val span = u(w + 160f)
        val start = u(cx - 40f + 80f)
        group(cx - 40f, 34f, motion = { t ->
            dx = (start + t * span) % span - start
            dy = u(4f) * wave(t, 2)
        }) {
            val x = cx - 40f
            val y = 34f
            shape(tones.far) {
                move(x + 30f, y)
                curve(x + 28f, y - 12f, x + 6f, y - 14f, x - 10f, y - 7f)
                curve(x - 20f, y - 3f, x - 26f, y - 2f, x - 32f, y - 6f)
                curve(x - 34f, y - 10f, x - 38f, y - 12f, x - 42f, y - 11f)
                curve(x - 40f, y - 7f, x - 39f, y - 5f, x - 36f, y - 2f)
                curve(x - 40f, y, x - 41f, y + 3f, x - 41f, y + 6f)
                curve(x - 37f, y + 5f, x - 33f, y + 3f, x - 30f, y + 1f)
                curve(x - 16f, y + 8f, x + 22f, y + 14f, x + 30f, y)
                close()
            }
            shape(lerp(tones.far, tones.halo, 0.45f)) {
                move(x + 30f, y + 1f)
                curve(x + 16f, y + 4f, x - 4f, y + 4f, x - 16f, y + 5f)
                curve(x + 2f, y + 10f, x + 26f, y + 11f, x + 30f, y + 1f)
                close()
            }
            oval(tones.dark, x + 21f, y - 1.4f, 0.9f)
        }
    }
    fun school(x: Float, y: Float, count: Int, s: Float, laps: Int, color: Color, seed: Int) {
        val random = Random(seed)
        val span = u(w + 80f)
        val start = u(x + 40f)
        group(depth = 0.2f, motion = { t ->
            dx = -((start + t * laps * span) % span - start)
            dy = u(3f) * wave(t, 3, seed * 0.1f)
        }) {
            repeat(count) { i ->
                val fx = x + (random.nextFloat() - 0.5f) * s * count * 0.9f
                val fy = y + (random.nextFloat() - 0.5f) * s * 3.4f
                group(fx, fy, motion = { t -> turn = 5f * wave(t, 18, i * 0.17f) }) {
                    shape(color) {
                        move(fx - s, fy)
                        curve(fx - s * 0.4f, fy - s * 0.55f, fx + s * 0.4f, fy - s * 0.4f, fx + s * 0.65f, fy)
                        curve(fx + s * 0.4f, fy + s * 0.4f, fx - s * 0.4f, fy + s * 0.55f, fx - s, fy)
                        close()
                        poly(fx + s * 0.5f, fy, fx + s * 1.1f, fy - s * 0.42f, fx + s * 1.1f, fy + s * 0.42f)
                    }
                }
            }
        }
    }
    school(cx + 60f, 26f, 7, 3f, 1, tones.near, 161)
    hills(tones.mid, 80f, 6f, 1.7f, 2.1f, depth = 0.2f)
    school(cx - 50f, 50f, 5, 4.4f, 2, tones.base, 162)
    group(depth = 0.08f) {
        // A sunken tower, leaning, with its queen beside.
        at(cx - 30f, 95f, 0.66f) { group(0f, 0f, motion = { _ -> turn = -9f }) { piece(ArtPiece.ROOK) } }
        hills(tones.near, 86f, 4f, 1.5f, 0.9f)
        at(cx + 34f, 92f, 0.5f) { group(0f, 0f, motion = { _ -> turn = 13f }) { piece(ArtPiece.QUEEN) } }
        // Coral.
        fun coral(x: Float, y: Float, s: Float, color: Color) = group(x, y, motion = { t -> turn = 2f * wave(t, 3, x * 0.01f) }) {
            for ((a, len) in listOf(-34f to 0.7f, -12f to 1f, 12f to 0.86f, 36f to 0.62f)) {
                val r = a * PI / 180
                val ex = x + (sin(r) * s * len).toFloat()
                val ey = y - (cos(r) * s * len).toFloat()
                shape(color) {
                    move(x - s * 0.06f, y)
                    line(ex - s * 0.05f, ey)
                    line(ex + s * 0.05f, ey)
                    line(x + s * 0.06f, y)
                    close()
                    oval(ex, ey, s * 0.1f)
                    oval((x + ex * 2) / 3 + s * 0.12f, (y + ey * 2) / 3, s * 0.07f)
                }
            }
        }
        coral(cx + 74f, 92f, 26f, tones.base)
        coral(cx - 78f, 92f, 30f, tones.base)
        coral(cx + 4f, 94f, 14f, tones.light)
        coral(cx + 120f, 92f, 24f, tones.shade)
        coral(cx - 122f, 92f, 24f, tones.shade)
        for ((dx, s) in listOf(-104f to 34f, -94f to 44f, -60f to 24f, 52f to 26f, 92f to 40f, 102f to 30f, 14f to 18f, 140f to 36f, -146f to 36f)) weed(cx + dx, 96f, s, tones.front)
    }
    drift(20, 163, rise = 1f, sway = 3f, top = -10f, bottom = 90f) { x, y, random ->
        val r = 0.7f + random.nextFloat() * 1.5f
        oval(tones.gleam.copy(alpha = 0.55f), x, y, r)
        oval(tones.disc, x - r * 0.3f, y - r * 0.3f, r * 0.28f)
    }
}

/** 17 · Sacrifices: a temple in the jungle, its fires lit. */
private fun ArtBuilder.temple() {
    stars(30, 17)
    sun(cx, 32f, 22f)
    cloud(cx - 90f, 22f, 26f)
    cloud(cx + 92f, 30f, 28f, laps = 2)
    hills(tones.far, 70f, 9f, 2.3f, 1f, depth = 0.36f)
    birds(cx - 60f, 26f)
    group(depth = 0.28f) {
        for ((dx, s) in listOf(-150f to 40f, -124f to 50f, -98f to 40f, 96f to 44f, 122f to 52f, 150f to 40f)) palm(cx + dx, 88f, s, if (dx < 0) 0.1f else -0.1f, tones.mid, tones.mid)
        hills(tones.mid, 82f, 4f, 2f, 0.2f)
    }
    group(depth = 0.12f) {
        // Six steps up to the altar.
        var y = 90f
        for (i in 0 until 6) {
            val bw = 104f - i * 14f
            wall(cx, y, bw, 7f, tones.base, tones.shade, side = 0.28f)
            box(tones.light, cx - bw * 0.14f, y - 6f, bw * 0.72f, 1f)
            for (k in 0 until (bw / 13f).toInt()) box(tones.shade, cx - bw / 2 + 7f + k * 13f, y - 1.6f, 4f, 2.6f)
            y -= 7f
        }
        poly(tones.light, cx - 12f, 90f, cx - 7f, y, cx + 7f, y, cx + 12f, 90f)
        for (i in 0 until 14) {
            val k = i / 14f
            box(tones.base, cx, 90f - k * (90f - y) - 0.4f, 23f - k * 9f, 1f)
        }
        wall(cx, y, 28f, 13f, tones.light, tones.base)
        box(tones.shade, cx, y - 13f, 34f, 3f)
        box(tones.base, cx, y - 16f, 26f, 2.4f)
        shape(tones.dark) { box(cx, y, 9f, 9.6f, 1f) }
        if (tones.isNight) group(cx, y, motion = { t -> alpha = 0.75f + 0.25f * wave(t, 9) }) { box(tones.warm, cx, y, 5f, 6f, 1f) }
        for (side in listOf(-1f, 1f)) for ((k, step) in listOf(1f to 0, 1.9f to 3)) {
            val bx = cx + side * (17f + k * 12f)
            val by = if (step == 0) 61f else 75f
            poly(tones.dark, bx - 4f, by - 6f, bx + 4f, by - 6f, bx + 2.2f, by - 2.4f, bx + 1.4f, by + 0.4f, bx - 1.4f, by + 0.4f, bx - 2.2f, by - 2.4f)
            flame(bx, by - 5.6f, 9f, phase = k * 0.3f + side * 0.1f)
        }
    }
    hills(tones.near, 90f, 3f, 1.8f, 2.4f, depth = 0.06f)
    group(depth = 0.05f) {
        palm(cx - 76f, 96f, 50f, 0.16f, tones.front, tones.dark)
        palm(cx - 92f, 96f, 38f, -0.14f, tones.front, tones.dark)
        palm(cx + 78f, 96f, 52f, -0.16f, tones.front, tones.dark)
        palm(cx + 96f, 96f, 38f, 0.14f, tones.front, tones.dark)
        statue(ArtPiece.ROOK, cx - 50f, 95f, 24f, plinth = false)
        statue(ArtPiece.QUEEN, cx + 50f, 95f, 29f, plinth = false)
    }
    drift(14, 171, rise = 1f, sway = 4f, top = 16f, bottom = 70f) { x, y, random -> oval(tones.warm, x, y, 0.5f + random.nextFloat() * 0.6f) }
}

/** 18 · Against the machine: a town that turns by itself. */
private fun ArtBuilder.factory() {
    stars(24, 18)
    sun(cx + 72f, 24f, 9f)
    group(depth = 0.4f) {
        gear(cx - 62f, 42f, 30f, 14, 1, tones.far, tones.sky)
        gear(cx - 14f, 26f, 18f, 9, -2, tones.far, tones.sky, phase = 12f)
        gear(cx + 48f, 50f, 34f, 16, 1, tones.far, tones.sky)
        gear(cx + 118f, 44f, 26f, 12, -1, tones.far, tones.sky)
        gear(cx - 126f, 50f, 28f, 13, -1, tones.far, tones.sky)
    }
    group(depth = 0.22f) {
        for ((dx, bh) in listOf(-104f to 48f, -88f to 38f, 88f to 52f, 104f to 40f, 146f to 46f, -146f to 44f)) {
            smoke(cx + dx, 90f - bh, 9f)
            poly(tones.mid, cx + dx - 5f, 92f, cx + dx - 3.6f, 90f - bh, cx + dx + 3.6f, 90f - bh, cx + dx + 5f, 92f)
            box(lerp(tones.mid, tones.near, 0.6f), cx + dx, 93f - bh, 9f, 3f)
        }
        // Roofs in saw teeth.
        var x = -6f
        while (x < w + 10f) {
            poly(tones.mid, x, 94f, x, 72f, x + 13f, 63f, x + 13f, 94f)
            box(if (tones.isNight) tones.warm.copy(alpha = 0.55f) else lerp(tones.mid, tones.halo, 0.5f), x + 6.5f, 82f, 7f, 4f)
            x += 13f
        }
    }
    hills(tones.near, 88f, 2f, 1.6f, 0f, depth = 0.08f)
    group(depth = 0.08f) {
        // The king is a machine: plates, rivets, a dial that watches.
        val y = 92f
        wall(cx, y, 62f, 8f, tones.shade, tones.dark)
        for (i in -3..3) oval(tones.light, cx + i * 8.4f, y - 4f, 1f)
        gear(cx - 34f, 78f, 13f, 10, 2, tones.shade, tones.near)
        gear(cx + 35f, 80f, 11f, 9, -2, tones.shade, tones.near, phase = 8f)
        gear(cx - 52f, 88f, 9f, 8, -3, tones.base, tones.near)
        statue(ArtPiece.KING, cx, y - 8f, 66f, plinth = false)
        val ey = y - 8f - 66f * 0.36f
        oval(tones.dark, cx, ey, 5.2f)
        oval(tones.gleam, cx, ey, 4.2f)
        group(cx, ey, motion = { t -> turn = 360f * 6 * t }) { box(tones.dark, cx, ey, 0.8f, 3.6f, 0.4f) }
        group(cx, ey, motion = { t -> turn = 360f * t }) { box(tones.dark, cx, ey, 0.9f, 2.4f, 0.4f) }
        // Pipes and their valves.
        for (side in listOf(-1f, 1f)) {
            box(tones.base, cx + side * 74f, 96f, 6f, 30f, 2f)
            box(tones.light, cx + side * 74f - 1.4f, 96f, 1.4f, 29f)
            box(tones.shade, cx + side * 74f, 82f, 9f, 3f, 1f)
            box(tones.base, cx + side * 88f, 72f, 32f, 6f, 3f)
            box(tones.shade, cx + side * 88f, 73f, 3f, 9f, 1f)
        }
    }
    smoke(cx - 74f, 64f, 7f)
    smoke(cx + 74f, 64f, 7f)
}

/** 19 · Grandmaster: a palace above the clouds. */
private fun ArtBuilder.skyPalace() {
    stars(40, 19)
    sun(cx, 36f, 24f)
    cloud(cx - 96f, 30f, 38f, lerp(tones.cloud, tones.sky, 0.4f), depth = 0.5f)
    cloud(cx + 84f, 22f, 32f, lerp(tones.cloud, tones.sky, 0.4f), depth = 0.5f)
    birds(cx - 30f, 16f, 4)
    fun rock(x: Float, y: Float, s: Float, lit: Color, shaded: Color, grass: Color) {
        poly(lit, x - s * 0.5f, y, x + s * 0.5f, y, x + s * 0.3f, y + s * 0.24f, x + s * 0.1f, y + s * 0.34f, x + s * 0.02f, y + s * 0.6f, x - s * 0.14f, y + s * 0.36f, x - s * 0.34f, y + s * 0.2f)
        poly(shaded, x + s * 0.06f, y, x + s * 0.5f, y, x + s * 0.3f, y + s * 0.24f, x + s * 0.1f, y + s * 0.34f, x + s * 0.02f, y + s * 0.6f, x - s * 0.02f, y + s * 0.3f)
        box(grass, x, y + s * 0.04f, s * 1.04f, s * 0.08f, s * 0.04f)
    }
    // Islands on both sides, drifting.
    val isle = lerp(tones.mid, tones.base, 0.35f)
    val isleShade = lerp(tones.near, tones.shade, 0.4f)
    val isleTop = lerp(tones.near, tones.light, 0.35f)
    group(cx - 78f, 50f, depth = 0.26f, motion = { t -> dy = u(2.4f) * wave(t, 2) }) {
        rock(cx - 78f, 54f, 40f, isle, isleShade, isleTop)
        tower(cx - 84f, 53f, 7f, 18f, roof = 9f, flag = true)
        tree(cx - 70f, 53f, 13f, isleTop, isleShade)
    }
    group(cx + 80f, 46f, depth = 0.26f, motion = { t -> dy = u(2.4f) * wave(t, 2, 0.45f) }) {
        rock(cx + 80f, 48f, 46f, isle, isleShade, isleTop)
        tree(cx + 70f, 47f, 15f, isleTop, isleShade)
        tower(cx + 86f, 47f, 8f, 16f, roof = 10f)
        // Its waterfall.
        group(cx + 98f, 50f, motion = { t -> scaleX = 1f + 0.12f * wave(t, 12) }) { poly(tones.gleam, cx + 92f, 50f, cx + 95f, 50f, cx + 95.6f, 72f, cx + 91.4f, 72f) }
        puff(cx + 93f, 75f, 15f, tones.cloud)
    }
    group(depth = 0.1f, motion = { t -> dy = u(1.2f) * wave(t, 1) }) {
        rock(cx, 74f, 100f, tones.base, tones.shade, isleTop)
        // The palace: domes, a long front, the crown of the journey.
        fun dome(x: Float, y: Float, r: Float) {
            fun bulb(color: Color, k: Float) = shape(color) {
                move(x, y)
                line(x + r * 0.8f * k, y)
                curve(x + r * 1.35f * k, y - r * 0.8f, x + r * 0.5f * k, y - r * 1.4f, x, y - r * 2.3f)
                close()
            }
            bulb(tones.base, -1f)
            bulb(tones.shade, 1f)
            bulb(tones.light, -0.6f)
            bulb(tones.base, -0.3f)
            oval(tones.warm, x, y - r * 2.4f, r * 0.16f)
        }
        for ((dx, th, r) in listOf(Triple(-38f, 20f, 4.6f), Triple(38f, 20f, 4.6f), Triple(-23f, 30f, 5.4f), Triple(23f, 30f, 5.4f))) {
            wall(cx + dx, 74f, r * 1.8f, th, tones.gleam, tones.light)
            box(tones.base, cx + dx, 74f - th, r * 2.1f, 1.6f)
            dome(cx + dx, 74f - th - 1.6f, r)
            window(cx + dx, 74f - th * 0.55f, r * 0.5f, r * 1.1f)
        }
        wall(cx, 74f, 78f, 13f, tones.gleam, tones.light)
        wall(cx, 74f, 30f, 33f, tones.gleam, tones.light)
        box(tones.base, cx, 41f, 33f, 2f)
        for (i in -4..4) if (i != 0) window(cx + i * 8f, 71f, 3f, 7f)
        for (i in -1..1) window(cx + i * 8.4f, 55f, 3.4f, 8f)
        shape(tones.shade) {
            move(cx - 5f, 74f)
            line(cx - 5f, 66f)
            curve(cx - 5f, 59f, cx + 5f, 59f, cx + 5f, 66f)
            line(cx + 5f, 74f)
            close()
        }
        statue(ArtPiece.KING, cx, 40f, 36f, plinth = false)
    }
    group(motion = { t -> dx = u(4f) * wave(t, 1, 0.3f) }) {
        puff(cx - 62f, 92f, 54f, tones.cloud)
        puff(cx + 58f, 94f, 60f, tones.cloud)
        puff(cx - 142f, 94f, 60f, tones.cloud)
        puff(cx + 142f, 92f, 60f, tones.cloud)
    }
}

/** 20 · The engine: out in space, where the strongest player waits. */
private fun ArtBuilder.space() {
    stars(90, 20, bottom = 88f, always = true)
    shootingStar(cx - 90f, 10f, 0.4f)
    // The ringed planet.
    val px = cx + 52f
    val py = 34f
    group(px, py, depth = 0.6f, motion = { t -> dy = u(1.6f) * wave(t, 1) }) {
        fun ring(color: Color, r: Float, thick: Float, front: Boolean) = group(px, py, motion = { _ -> turn = -18f }) {
            shape(color) {
                val s = if (front) 1f else -1f
                move(px - r, py)
                curve(px - r, py + s * r * 0.42f, px + r, py + s * r * 0.42f, px + r, py)
                line(px + r - thick, py)
                curve(px + r - thick, py + s * (r - thick) * 0.36f, px - r + thick, py + s * (r - thick) * 0.36f, px - r + thick, py)
                close()
            }
        }
        ring(tones.mid, 38f, 6f, front = false)
        ring(tones.near, 30f, 4f, front = false)
        oval(tones.base, px, py, 21f)
        shape(tones.shade) {
            move(px + 6f, py - 20.1f)
            curve(px + 26f, py - 14f, px + 28f, py + 12f, px + 4f, py + 20.6f)
            curve(px + 14f, py + 8f, px + 15f, py - 8f, px + 6f, py - 20.1f)
            close()
        }
        shape(tones.light) {
            move(px - 19f, py - 9f)
            curve(px - 8f, py - 13f, px + 4f, py - 11f, px + 9.6f, py - 13f)
            curve(px + 4f, py - 8f, px - 9f, py - 9f, px - 20.4f, py - 5f)
            close()
        }
        shape(tones.light) {
            move(px - 20.8f, py + 3f)
            curve(px - 10f, py + 6f, px, py + 2f, px + 11.8f, py + 4f)
            curve(px, py + 9f, px - 12f, py + 9f, px - 19.4f, py + 8f)
            close()
        }
        ring(tones.gleam, 38f, 6f, front = true)
        ring(tones.light, 30f, 4f, front = true)
    }
    // A small moon going around it.
    group(px, py, depth = 0.6f, motion = { t -> dx = u(46f) * wave(t, 2); dy = u(12f) * wave(t, 2, 0.25f) }) { oval(tones.disc, px, py - 2f, 2.6f) }
    // Tiles of a broken board, drifting.
    val random = Random(201)
    repeat(9) { i ->
        val x = cx + (random.nextFloat() - 0.5f) * 220f
        val y = 14f + random.nextFloat() * 54f
        val s = 4f + random.nextFloat() * 4f
        val phase = random.nextFloat()
        group(x, y, depth = 0.4f, motion = { t -> dy = u(3f) * wave(t, 2, phase); turn = 14f * wave(t, 1, phase) }) {
            tile(x, y, s, if (i % 2 == 0) tones.light else tones.base, tones.shade, tones.dark)
        }
    }
    // The rocket leaving.
    group(cx - 62f, 52f, motion = { t -> dy = u(5f) * wave(t, 2); dx = u(2f) * wave(t, 3); turn = 14f + 2f * wave(t, 2, 0.2f) }) { rocket(cx - 62f, 52f, 34f) }
    // The ground of a moon, its craters, and the last king.
    group(depth = 0.08f) {
        shape(tones.near) {
            move(-20f, 130f)
            line(-20f, 92f)
            curve(cx - 70f, 78f, cx + 70f, 78f, w + 20f, 92f)
            line(w + 20f, 130f)
            close()
        }
        for ((dx, dy, r) in listOf(Triple(-86f, 91f, 10f), Triple(60f, 89f, 12f), Triple(104f, 94f, 9f), Triple(-34f, 93f, 7f))) {
            oval(tones.front, cx + dx, dy, r, r * 0.26f)
            oval(lerp(tones.near, tones.light, 0.3f), cx + dx, dy + r * 0.13f, r * 0.82f, r * 0.14f)
        }
        statue(ArtPiece.KING, cx + 2f, 88f, 50f, plinth = false)
        flag(cx + 32f, 87f, 14f)
    }
}
