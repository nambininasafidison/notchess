package app.notchess.ui.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/*
 * The scenes at the top of the app's screens: each says what its screen is for. They are
 * laid out as the landscapes are, 100 units tall in the mist of the page below, under a
 * strip of sky left to the screen's title.
 */

/** A screen's scene, in the colours of world [world]. */
internal enum class Scene(val world: Int, private val lay: ArtBuilder.(Cast) -> Unit) {
    PLAY(1, { arena(it.piece) }),
    ONLINE(7, { globeOfPlayers() }),
    TACTICS(6, { archery() }),
    REVIEWS(3, { hourglassGarden() }),
    OPENINGS(8, { openingTree() }),
    COACH(7, { ascent(it.piece, it.progress) }),
    GAMES(2, { scoresheet() }),
    HISTORY(5, { hallOfKings() }),
    IMPORT(8, { arrivals() }),
    SETTINGS(4, { workshop() }),
    ABOUT(1, { place(1) }),
    WON(4, { triumph(ArtPiece.KING, cx + 40f) }),
    LOST(1, { setback(ArtPiece.KING, cx + 40f) }),
    DRAWN(3, { truce(cx + 40f) }),
    ;

    val colors: WorldColors get() = WorldColors.of(world)

    /** The scene for an area of [width] by [height] pixels, the upper [sky] of them for the title, played by [cast]. */
    fun picture(width: Float, height: Float, sky: Float, palette: PagePalette, cast: Cast): Art {
        val unit = (height - sky) / 100f
        return ArtBuilder(unit, width / unit, 100f, ArtTones.of(colors, palette)).apply {
            stars((sky / unit * w / 900f).toInt(), 300 + ordinal, bottom = sky / unit)
            group(motion = { _ -> dy = sky }) {
                lay(cast)
                mist()
            }
        }.build()
    }

    /** Who plays in a scene: the player's [piece], and how far they are on the journey, 0 to 1. */
    data class Cast(val piece: ArtPiece = ArtPiece.PAWN, val progress: Float = 0f)
}

/** How high something is in a jump, 0 to 1: [jumps] short ones over the loop, at rest in between. */
private fun hop(time: Float, jumps: Int, phase: Float = 0f, share: Float = 0.22f): Float {
    val p = (time * jumps + phase) % 1f
    return if (p < share) sin(PI * p / share).toFloat() else 0f
}

/** Where a cycle repeated [times] over the loop stands, from 0 to 1. */
private fun cycle(time: Float, times: Int, phase: Float = 0f): Float = (time * times + phase).let { it - floor(it) }

private fun ease(p: Float): Float = p * p * (3f - 2f * p)

// --- Play --------------------------------------------------------------------------------

/** The player's piece and its rival, face to face on a board under the banners. */
private fun ArtBuilder.arena(player: ArtPiece) {
    stars(36, 401)
    sun(cx + 20f, 34f, 13f)
    cloud(cx - 70f, 58f, 26f)
    cloud(cx + 84f, 22f, 24f, laps = 2)
    group(depth = 0.34f) {
        for ((dx, s) in listOf(-84f to 26f, -62f to 34f, 74f to 32f, 98f to 26f)) tower(cx + dx, 84f, s * 0.36f, s, roof = s * 0.36f, lit = tones.far, shaded = lerp(tones.far, tones.mid, 0.5f))
        wall(cx - 73f, 84f, 24f, 15f, tones.far, lerp(tones.far, tones.mid, 0.5f))
        wall(cx + 86f, 84f, 26f, 15f, tones.far, lerp(tones.far, tones.mid, 0.5f))
    }
    hills(tones.mid, 78f, 4f, 2f, 0.7f, depth = 0.2f)
    boardFloor(cx + 8f, 76f, 97f, 58f, 92f, rows = 4)
    group(depth = 0.05f) {
        for ((dx, size) in listOf(-60f to 22f, 82f to 26f)) flag(cx + dx, 86f, size, if (dx < 0) tones.warm else tones.light)
        // The rival leans in, then the player answers with a jump.
        group(cx + 48f, 90f, motion = { t -> turn = -5f * hop(t, 6, 0.5f, 0.4f) }) { statue(ArtPiece.KNIGHT, cx + 48f, 90f, 58f, plinth = false) }
        shade(cx - 12f, 91f, 12f)
        group(cx - 12f, 91f, motion = { t -> dy = -u(7f) * hop(t, 6); turn = 6f * hop(t, 6) }) { statue(player, cx - 12f, 91f, 42f, plinth = false, colors = GoldTones) }
        glints(cx + 18f, 66f, 9f, 12f, 5, 41, tones.warm, 4f)
    }
}

/** A board lying flat, seen from its edge: from [top] ([narrow] half wide) to [bottom] ([wide] half wide). */
private fun ArtBuilder.boardFloor(x: Float, top: Float, bottom: Float, narrow: Float, wide: Float, rows: Int) = group(depth = 0.1f) {
    val columns = 8
    fun half(k: Float) = narrow + (wide - narrow) * k
    fun py(k: Float) = top + (bottom - top) * k.pow(1.35f)
    fun px(c: Int, k: Float) = x - half(k) + 2 * half(k) * c / columns
    poly(tones.near, px(0, 0f), top, px(columns, 0f), top, px(columns, 1f), bottom, px(0, 1f), bottom)
    for (row in 0 until rows) for (c in 0 until columns) {
        if ((row + c) % 2 == 0) continue
        val a = row / rows.toFloat()
        val b = (row + 1) / rows.toFloat()
        poly(lerp(tones.near, tones.gleam, 0.6f), px(c, a), py(a), px(c + 1, a), py(a), px(c + 1, b), py(b), px(c, b), py(b))
    }
}

/** The shade of something standing on ([x], [y]). */
private fun ArtBuilder.shade(x: Float, y: Float, r: Float) = oval(lerp(tones.near, tones.dark, 0.35f), x, y - 0.4f, r, r * 0.16f)

// --- Online ------------------------------------------------------------------------------

/** The world turning among the stars, and players from everywhere going around it. */
private fun ArtBuilder.globeOfPlayers() {
    stars(70, 411, bottom = 86f, always = true)
    shootingStar(cx - 70f, 8f, 0.2f)
    val gx = cx + 50f
    val gy = 47f
    hills(tones.far, 82f, 5f, 1.8f, 0.3f, depth = 0.3f)
    group(depth = 0.2f) {
        orbiting(gx, gy, behind = true)
        globe(gx, gy, 31f)
        orbiting(gx, gy, behind = false)
    }
    hills(tones.mid, 89f, 3f, 1.3f, 2f, depth = 0.1f)
    group(depth = 0.05f) {
        shade(cx - 34f, 92f, 11f)
        group(cx - 34f, 92f, motion = { t -> dy = -u(4f) * hop(t, 4) }) { statue(ArtPiece.PAWN, cx - 34f, 92f, 32f, plinth = false, colors = GoldTones) }
        // What the pawn says to the world, and the answer.
        for (i in 0 until 3) group(cx - 16f + i * 11f, 70f - i * 4f, motion = { t ->
            val p = cycle(t, 4, -i * 0.1f)
            alpha = if (p < 0.5f) sin(PI * p / 0.5f).toFloat() else 0f
            scaleX = 0.6f + 0.4f * alpha
            scaleY = scaleX
        }) { oval(tones.warm, cx - 16f + i * 11f, 70f - i * 4f, 2f) }
    }
}

/** The Earth, [r] wide around ([x], [y]), its lands turning with it. */
internal fun ArtBuilder.globe(x: Float, y: Float, r: Float) {
    oval(tones.halo, x, y, r * 1.16f)
    oval(tones.base, x, y, r)
    // Lands: longitude, latitude, width and height; seen when they face us.
    for ((longitude, latitude, lw, lh) in Lands) {
        val phi = latitude * PI / 180
        val ly = y - r * sin(phi).toFloat()
        val reach = u(r * 0.9f * cos(phi).toFloat())
        group(x, ly, motion = { t ->
            val a = 2 * PI * (t * 2 + longitude / 360.0)
            val facing = cos(a).toFloat()
            dx = reach * sin(a).toFloat()
            scaleX = facing.coerceAtLeast(0.02f)
            alpha = (facing * 4f).coerceIn(0f, 1f)
        }) {
            shape(tones.gleam) {
                oval(x, ly, r * lw, r * lh)
                oval(x + r * lw * 0.6f, ly + r * lh * 0.7f, r * lw * 0.62f, r * lh * 0.7f)
                oval(x - r * lw * 0.5f, ly - r * lh * 0.5f, r * lw * 0.6f, r * lh * 0.6f)
            }
        }
    }
    // The far side of the day.
    shape(tones.shade) {
        move(x + r * 0.42f, y - r * 0.907f)
        curve(x + r * 1.26f, y - r * 0.5f, x + r * 1.26f, y + r * 0.5f, x + r * 0.42f, y + r * 0.907f)
        curve(x + r * 0.94f, y + r * 0.4f, x + r * 0.94f, y - r * 0.4f, x + r * 0.42f, y - r * 0.907f)
        close()
    }
}

private class Land(val longitude: Float, val latitude: Float, val lw: Float, val lh: Float) {
    operator fun component1() = longitude
    operator fun component2() = latitude
    operator fun component3() = lw
    operator fun component4() = lh
}

private val Lands = listOf(
    Land(0f, 38f, 0.24f, 0.17f), Land(18f, -12f, 0.22f, 0.26f), Land(84f, 34f, 0.32f, 0.2f), Land(128f, -26f, 0.18f, 0.13f),
    Land(196f, 40f, 0.27f, 0.2f), Land(236f, -20f, 0.2f, 0.26f), Land(300f, 8f, 0.12f, 0.1f),
)

/** Pieces on their way around the globe; drawn in two halves, [behind] it and in front. */
private fun ArtBuilder.orbiting(x: Float, y: Float, behind: Boolean) {
    val pieces = listOf(Triple(ArtPiece.QUEEN, 0f, null), Triple(ArtPiece.ROOK, 0.33f, GoldTones), Triple(ArtPiece.KNIGHT, 0.66f, null))
    for ((piece, phase, colors) in pieces) {
        group(x, y + 6f, motion = { t ->
            val a = 2 * PI * (t * 2 + phase)
            val near = cos(a).toFloat()
            dx = u(47f) * sin(a).toFloat()
            dy = u(11f) * near
            scaleX = 0.86f + 0.2f * near
            scaleY = scaleX
            alpha = if ((near < 0f) == behind) 1f else 0f
        }) { at(x, y + 6f, 0.24f) { piece(piece, colors ?: PieceTones(tones)) } }
    }
}

// --- Tactics -----------------------------------------------------------------------------

/** A target, and the arrow that finds its middle. */
private fun ArtBuilder.archery() {
    stars(34, 421)
    sun(cx - 40f, 30f, 11f)
    cloud(cx - 82f, 40f, 24f)
    cloud(cx + 92f, 18f, 24f, laps = 2)
    group(depth = 0.34f) {
        mountain(cx - 78f, 86f, 84f, 32f, tones.far, lerp(tones.far, tones.mid, 0.5f))
        mountain(cx + 92f, 86f, 96f, 44f, tones.far, lerp(tones.far, tones.mid, 0.5f))
    }
    hills(tones.mid, 80f, 5f, 2.2f, 1.1f, depth = 0.2f)
    group(depth = 0.2f) { for ((dx, s) in listOf(-92f to 18f, -76f to 23f, 92f to 24f, 106f to 18f)) tree(cx + dx, 84f, s, tones.near, tones.front) }
    hills(tones.near, 89f, 3f, 1.5f, 0.4f, depth = 0.08f)
    group(depth = 0.05f) {
        val x = cx + 48f
        val y = 52f
        // Its legs.
        poly(tones.dark, x - 6f, y + 8f, x - 2f, y + 8f, x - 19f, 93f, x - 23f, 93f)
        poly(tones.dark, x + 6f, y + 8f, x + 2f, y + 8f, x + 19f, 93f, x + 23f, 93f)
        group(x, y, motion = { t ->
            // The blow shakes it.
            val p = cycle(t, SHOTS)
            val since = p - FLIGHT
            turn = if (since in 0f..0.2f) 3f * sin(since * 2 * PI * 20).toFloat() * (1f - since / 0.2f) else 0f
        }) {
            oval(tones.dark, x + 1.6f, y + 1f, 30f)
            for ((i, r) in listOf(30f, 24f, 18f, 12f, 6f).withIndex()) oval(if (i == 4) tones.warm else if (i % 2 == 0) tones.base else tones.gleam, x, y, r)
            arrow(x, y)
        }
        shade(cx - 26f, 92f, 12f)
        // The archer jumps for joy.
        group(cx - 26f, 92f, motion = { t -> dy = -u(6f) * hop(t, SHOTS * 2, -FLIGHT * 2 - 0.04f, 0.3f) * (if (cycle(t, SHOTS) in FLIGHT..0.5f) 1f else 0f) }) {
            statue(ArtPiece.KNIGHT, cx - 26f, 92f, 42f, plinth = false, colors = GoldTones)
        }
    }
}

/** An arrow whose head reaches ([x], [y]) from the left, stays there, and goes. */
private fun ArtBuilder.arrow(x: Float, y: Float) = group(x, y, motion = { t ->
    val p = cycle(t, SHOTS)
    val left = 1f - (p / FLIGHT).coerceAtMost(1f)
    dx = -u(120f) * left
    dy = -u(26f) * left * (1.4f - left) + u(14f) * left
    turn = 14f - 10f * left
    alpha = when {
        p < 0.012f -> 0f
        p > 0.93f -> (1f - p) / 0.07f
        else -> 1f
    }
}) {
    box(tones.dark, x - 17f, y + 0.8f, 34f, 1.6f, 0.8f)
    poly(tones.dark, x + 1f, y, x - 5f, y - 3f, x - 5f, y + 3f)
    poly(tones.light, x - 27f, y, x - 38f, y - 4f, x - 43f, y - 4f, x - 34f, y)
    poly(tones.shade, x - 27f, y, x - 38f, y + 4f, x - 43f, y + 4f, x - 34f, y)
}

/** Arrows shot in one loop, and the share of each turn spent in the air. */
private const val SHOTS = 4
private const val FLIGHT = 0.09f

// --- Reviews -----------------------------------------------------------------------------

/** An hourglass that turns over: what was missed comes back at the right time. */
private fun ArtBuilder.hourglassGarden() {
    stars(34, 431)
    sun(cx + 10f, 36f, 12f)
    cloud(cx - 74f, 54f, 26f)
    cloud(cx + 88f, 26f, 26f, laps = 2)
    hills(tones.far, 76f, 7f, 2.3f, 0.6f, depth = 0.34f)
    hills(tones.mid, 83f, 5f, 1.9f, 2.2f, depth = 0.2f)
    group(depth = 0.2f) { for ((dx, s) in listOf(-90f to 28f, -78f to 36f, 88f to 32f, 100f to 24f)) cypress(cx + dx, 88f, s, tones.near, tones.front) }
    // Positions on their way back.
    for ((i, spot) in listOf(-56f to 66f, -26f to 58f, 4f to 68f).withIndex()) {
        val (dx, y) = spot
        group(cx + dx, y, depth = 0.12f, motion = { t -> dy = u(3f) * wave(t, 3, i * 0.3f); turn = 7f * wave(t, 2, i * 0.27f) }) { positionCard(cx + dx, y, 8.5f) }
    }
    hills(tones.near, 90f, 3f, 1.4f, 1f, depth = 0.08f)
    group(depth = 0.05f) {
        bookPile(cx - 40f, 94f)
        shade(cx + 50f, 93f, 21f)
        hourglass(cx + 50f, 54f, 74f)
    }
}

/** A small board on a card, [s] half its side. */
private fun ArtBuilder.positionCard(x: Float, y: Float, s: Float) {
    box(tones.shade, x + 0.7f, y + s + 1.3f, s * 2.3f, s * 2.3f, 2.4f)
    box(tones.gleam, x, y + s * 1.15f, s * 2.3f, s * 2.3f, 2.4f)
    val c = s * 2 / 4
    for (row in 0 until 4) for (col in 0 until 4) if ((row + col) % 2 == 1) box(tones.base, x - s + c * (col + 0.5f), y - s + c * (row + 1), c, c)
    at(x + c * 0.5f, y + c * 0.96f, c / 100f * 1.5f) { piece(ArtPiece.KNIGHT, GoldTones) }
}

/** An hourglass around ([x], [y]), [s] tall: it runs out, turns over, and starts again. */
internal fun ArtBuilder.hourglass(x: Float, y: Float, s: Float) {
    /** How far the sand has run, and the turn that follows. */
    fun run(t: Float) = (cycle(t, HOURS) / RUNNING).coerceAtMost(1f)
    fun turning(t: Float) = ease(((cycle(t, HOURS) - RUNNING) / (1f - RUNNING)).coerceIn(0f, 1f))
    val r = s * 0.27f
    val glass = lerp(tones.sky, tones.gleam, if (tones.isNight) 0.34f else 0.7f)
    fun ArtPath.bulb(k: Float, side: Float) {
        // From the neck to the plate, on both sides.
        move(x - r * 0.1f, y)
        curve(x - r * 0.2f, y + side * s * 0.12f, x - r * k, y + side * s * 0.12f, x - r * k, y + side * s * 0.3f)
        line(x - r * k, y + side * s * 0.41f)
        line(x + r * k, y + side * s * 0.41f)
        line(x + r * k, y + side * s * 0.3f)
        curve(x + r * k, y + side * s * 0.12f, x + r * 0.2f, y + side * s * 0.12f, x + r * 0.1f, y)
        close()
    }
    group(x, y, motion = { t -> turn = 180f * turning(t) }) {
        for (side in listOf(-1f, 1f)) shape(glass) { bulb(1f, side) }
        // The sand above goes down to the neck; below, it piles up from the plate.
        group(x, y, motion = { t -> scaleY = (1f - run(t)).coerceAtLeast(0.001f); scaleX = 0.35f + 0.65f * scaleY.pow(0.5f) }) {
            shape(tones.warm) {
                move(x - r * 0.1f, y)
                curve(x - r * 0.2f, y - s * 0.1f, x - r * 0.84f, y - s * 0.12f, x - r * 0.84f, y - s * 0.3f)
                line(x + r * 0.84f, y - s * 0.3f)
                curve(x + r * 0.84f, y - s * 0.12f, x + r * 0.2f, y - s * 0.1f, x + r * 0.1f, y)
                close()
            }
        }
        group(motion = { t -> alpha = if (run(t) < 1f) 1f else 0f }) { box(tones.warm, x, y + s * 0.4f, r * 0.09f, s * 0.41f) }
        group(x, y + s * 0.4f, motion = { t -> scaleY = run(t).coerceAtLeast(0.001f) }) {
            // The same amount as above, upside down once turned.
            shape(tones.warm) {
                move(x - r * 0.84f, y + s * 0.4f)
                curve(x - r * 0.84f, y + s * 0.26f, x - r * 0.3f, y + s * 0.18f, x, y + s * 0.13f)
                curve(x + r * 0.3f, y + s * 0.18f, x + r * 0.84f, y + s * 0.26f, x + r * 0.84f, y + s * 0.4f)
                close()
            }
            shape(tones.ember) {
                move(x + r * 0.2f, y + s * 0.4f)
                curve(x + r * 0.3f, y + s * 0.3f, x + r * 0.2f, y + s * 0.2f, x, y + s * 0.13f)
                curve(x + r * 0.3f, y + s * 0.18f, x + r * 0.84f, y + s * 0.26f, x + r * 0.84f, y + s * 0.4f)
                close()
            }
        }
        shape(lerp(glass, Color.White, 0.55f)) {
            for (side in listOf(-1f, 1f)) box(x - r * 0.68f, y + side * s * 0.29f + s * 0.07f, r * 0.14f, s * 0.14f, r * 0.07f)
        }
        for (side in listOf(-1f, 1f)) {
            box(tones.dark, x + side * r * 1.16f, y + s * 0.42f, s * 0.035f, s * 0.84f)
            box(tones.light, x + side * r * 1.16f - s * 0.008f, y + s * 0.42f, s * 0.012f, s * 0.84f)
            val top = if (side < 0) y - s * 0.4f else y + s * 0.5f
            box(tones.base, x, top, r * 2.9f, s * 0.1f, s * 0.03f)
            box(tones.light, x - r * 0.4f, top - s * 0.055f, r * 1.8f, s * 0.026f, s * 0.013f)
            box(tones.shade, x + r * 0.95f, top, r, s * 0.1f, s * 0.03f)
        }
    }
}

/** How often an hourglass runs out in one loop, and the share of the time it runs. */
private const val HOURS = 3
private const val RUNNING = 0.9f

// --- Openings ----------------------------------------------------------------------------

/** A tree whose branches carry squares: every opening grows from the first move. */
private fun ArtBuilder.openingTree() {
    stars(34, 441)
    sun(cx - 62f, 32f, 12f)
    cloud(cx - 14f, 24f, 24f)
    cloud(cx + 98f, 20f, 26f, laps = 2)
    hills(tones.far, 78f, 6f, 2.1f, 0.2f, depth = 0.34f)
    birds(cx - 24f, 50f, size = 3f)
    hills(tones.mid, 86f, 4f, 1.7f, 2f, depth = 0.18f)
    group(depth = 0.05f) {
        val x = cx + 48f
        val foot = 95f
        fun branch(x1: Float, y1: Float, x2: Float, y2: Float, wide: Float) {
            val nx = (y2 - y1).let { it / kotlin.math.hypot(x2 - x1, it) } * wide
            val ny = -(x2 - x1).let { it / kotlin.math.hypot(it, y2 - y1) } * wide
            poly(tones.dark, x1 - nx, y1 - ny, x1 + nx, y1 + ny, x2 + nx * 0.5f, y2 + ny * 0.5f, x2 - nx * 0.5f, y2 - ny * 0.5f)
        }
        shape(tones.dark) {
            move(x - 9f, foot)
            curve(x - 3f, 86f, x - 4f, 76f, x - 3f, 66f)
            line(x + 3f, 66f)
            curve(x + 4f, 76f, x + 4f, 86f, x + 11f, foot)
            close()
        }
        group(x, 70f, motion = { t -> turn = 1.1f * wave(t, 3) }) {
            branch(x, 72f, x - 24f, 50f, 2f)
            branch(x, 70f, x + 25f, 46f, 2f)
            branch(x, 68f, x + 1f, 28f, 2.2f)
            for ((dx, y, s) in listOf(Triple(-25f, 50f, 17f), Triple(26f, 45f, 18f), Triple(0f, 32f, 21f))) {
                oval(tones.shade, x + dx + 2f, y + 2f, s, s * 0.78f)
                oval(tones.base, x + dx, y, s, s * 0.78f)
                oval(tones.light, x + dx - s * 0.26f, y - s * 0.26f, s * 0.56f, s * 0.36f)
            }
            // The moves, each lighting up after the one it comes from.
            for ((i, spot) in listOf(0f to 40f, -26f to 52f, 26f to 48f, -12f to 27f, 13f to 25f).withIndex()) {
                val (dx, y) = spot
                group(x + dx, y, motion = { t ->
                    val glow = hop(t, 3, -i * 0.12f, 0.36f)
                    dy = -u(1.6f) * glow
                    scaleX = 1f + 0.18f * glow
                    scaleY = scaleX
                }) { tile(x + dx, y, 7f, if (i == 0) GoldTones.base else tones.gleam, if (i == 0) GoldTones.shade else tones.shade, if (i == 0) GoldTones.dark else tones.dark) }
            }
        }
        shade(cx - 30f, 94f, 11f)
        statue(ArtPiece.BISHOP, cx - 30f, 94f, 38f, plinth = false, colors = GoldTones)
    }
    drift(9, 442, rise = -1f, sway = 6f, top = 44f, bottom = 92f, spin = 1f) { x, y, random ->
        oval(if (random.nextBoolean()) tones.light else tones.base, x, y, 1.7f, 0.9f)
    }
}

// --- Coach -------------------------------------------------------------------------------

/** The way up: the player's piece on the mountain's path, as high as the journey is far. */
private fun ArtBuilder.ascent(player: ArtPiece, progress: Float) {
    stars(40, 451)
    sun(cx - 44f, 30f, 13f)
    cloud(cx - 92f, 34f, 24f)
    cloud(cx + 96f, 44f, 24f, laps = 2)
    group(depth = 0.34f) {
        mountain(cx - 70f, 92f, 100f, 38f, tones.far, lerp(tones.far, tones.mid, 0.5f), tones.cloud)
        mountain(cx + 112f, 92f, 96f, 46f, tones.far, lerp(tones.far, tones.mid, 0.5f), tones.cloud)
    }
    birds(cx - 10f, 54f, size = 3f)
    group(depth = 0.12f) {
        val x = cx + 40f
        mountain(x, 96f, 156f, 72f, tones.near, lerp(tones.near, tones.front, 0.7f), if (tones.isNight) tones.disc else Color.White)
        flag(x, 25f, 11f)
        // The path, in legs from side to side, the part already walked in gold.
        val turns = listOf(x - 50f to 92f, x + 26f to 80f, x - 22f to 66f, x + 14f to 54f, x - 8f to 42f, x + 1f to 28f)
        val legs = turns.zipWithNext()
        fun place(p: Float): Pair<Float, Float> {
            val at = (p.coerceIn(0f, 1f) * legs.size).coerceAtMost(legs.size - 0.001f)
            val (from, to) = legs[at.toInt()]
            val k = at - at.toInt()
            return from.first + (to.first - from.first) * k to from.second + (to.second - from.second) * k
        }
        val walked = 0.06f + progress.coerceIn(0f, 1f) * 0.9f
        val steps = 40
        for (i in 0..steps) {
            val p = i / steps.toFloat()
            val (sx, sy) = place(p)
            val size = 1.9f - 1.1f * p
            oval(if (p <= walked) tones.warm else lerp(tones.near, tones.gleam, 0.6f), sx, sy, size, size * 0.6f)
        }
        val (px, py) = place(walked)
        val size = 32f - 12f * walked
        shade(px, py, size * 0.3f)
        group(px, py, motion = { t -> dy = -u(3.4f) * hop(t, 8); turn = 5f * wave(t, 4) * hop(t, 8) }) { statue(player, px, py, size, plinth = false, colors = GoldTones) }
    }
    hills(tones.front, 96f, 3f, 1.8f, 0.9f, depth = 0.04f)
    group(depth = 0.04f) { for ((dx, s) in listOf(-96f to 24f, -84f to 32f, -72f to 22f, 90f to 26f, 102f to 20f)) pine(cx + dx, 97f, s, lerp(tones.near, tones.front, 0.4f), tones.front) }
}

// --- Games -------------------------------------------------------------------------------

/** A game being written down: its moves, its curve, and the pen that goes on. */
private fun ArtBuilder.scoresheet() {
    stars(32, 461)
    sun(cx - 4f, 40f, 12f)
    cloud(cx - 76f, 58f, 26f)
    cloud(cx + 98f, 24f, 24f, laps = 2)
    hills(tones.far, 80f, 6f, 2.2f, 0.9f, depth = 0.34f)
    hills(tones.mid, 88f, 4f, 1.6f, 2.4f, depth = 0.18f)
    group(depth = 0.05f) {
        bookPile(cx - 58f, 95f)
        shade(cx - 28f, 94f, 11f)
        group(cx - 28f, 94f, motion = { t -> turn = 3f * wave(t, 3) }) { statue(ArtPiece.QUEEN, cx - 28f, 94f, 42f, plinth = false, colors = GoldTones) }
        val x = cx + 46f
        val y = 90f
        group(x, y, motion = { _ -> turn = 5f }) {
            box(tones.shade, x + 1.8f, y + 1.6f, 52f, 66f, 3f)
            box(tones.gleam, x, y, 52f, 66f, 3f)
            box(tones.base, x - 8f, y - 57f, 26f, 3f, 1.5f)
            for (row in 0 until ROWS) for (side in listOf(-1f, 1f)) {
                val rx = x + side * 11.4f + 1.5f
                val ry = y - 47f + row * 6.6f
                val turn = (row * 2 + if (side < 0) 0 else 1) / (ROWS * 2f)
                if (side < 0) box(tones.light, x - 22.6f, ry, 2.4f, 2.4f, 1.2f)
                box(lerp(tones.gleam, tones.light, 0.6f), rx, ry, 17f, 2.4f, 1.2f)
                // Each move is written in its turn, and stays until the sheet starts again.
                group(rx - 8.5f, ry, motion = { t ->
                    val p = (cycle(t, 2) / WRITING).coerceAtMost(1f)
                    scaleX = ((p - turn) * ROWS * 2f).coerceIn(0.001f, 1f)
                    alpha = (1f - (cycle(t, 2) - 0.96f) / 0.04f).coerceIn(0f, 1f)
                }) { box(if (row % 3 == 1 && side > 0) tones.ember else tones.shade, rx, ry, 17f, 2.4f, 1.2f) }
            }
            // The game's curve at the foot of the sheet.
            shape(tones.light) {
                move(x - 22f, y - 5f)
                line(x - 22f, y - 11f)
                curve(x - 12f, y - 13f, x - 8f, y - 7f, x, y - 10f)
                curve(x + 8f, y - 13f, x + 12f, y - 17f, x + 22f, y - 16f)
                line(x + 22f, y - 5f)
                close()
            }
            quill(x, y)
        }
    }
}

private const val ROWS = 5

/** The share of a turn the pen writes; then it rests. */
private const val WRITING = 0.86f

/** The pen over a sheet standing on ([x], [y]), following its lines. */
private fun ArtBuilder.quill(x: Float, y: Float) = group(x, y, motion = { t ->
    val p = (cycle(t, 2) / WRITING).coerceAtMost(0.999f) * ROWS * 2
    val move = p.toInt()
    val along = p - move
    dx = u(if (move % 2 == 0) -18f + 17f * along else 4.4f + 17f * along)
    dy = u(-48f + (move / 2) * 6.6f - 0.8f * sin(along * PI * 8).toFloat())
    turn = 3f * sin(along * PI * 8).toFloat()
}) {
    poly(tones.dark, x, y, x + 1f, y - 5f, x + 4f, y - 4f)
    shape(tones.base) {
        move(x + 2f, y - 4f)
        curve(x + 4f, y - 18f, x + 14f, y - 30f, x + 26f, y - 34f)
        curve(x + 26f, y - 22f, x + 16f, y - 9f, x + 3.6f, y - 3.4f)
        close()
    }
    shape(tones.shade) {
        move(x + 2.8f, y - 3.8f)
        curve(x + 9f, y - 15f, x + 17f, y - 26f, x + 26f, y - 34f)
        curve(x + 26f, y - 22f, x + 16f, y - 9f, x + 3.6f, y - 3.4f)
        close()
    }
}

// --- History -----------------------------------------------------------------------------

/** The hall of the champions: a golden king between the columns, by the light of the fires. */
private fun ArtBuilder.hallOfKings() {
    stars(34, 471)
    sun(cx - 62f, 32f, 12f)
    cloud(cx - 22f, 24f, 24f)
    cloud(cx + 100f, 18f, 24f, laps = 2)
    hills(tones.far, 82f, 6f, 2.2f, 0.5f, depth = 0.34f)
    group(depth = 0.3f) { for ((dx, s) in listOf(-94f to 26f, -82f to 34f, -70f to 24f)) cypress(cx + dx, 90f, s, tones.mid, tones.near) }
    group(depth = 0.1f) {
        val x = cx + 46f
        // Steps, columns, and the roof they carry.
        for (i in 0 until 3) wall(x, 97f - i * 4f, 106f - i * 7f, 4f, tones.light, tones.shade, side = 0.3f)
        box(lerp(tones.near, tones.dark, 0.4f), x, 85f, 80f, 44f)
        for (dx in listOf(-37f, -19f, 19f, 37f)) column(x + dx, 85f, 7f, 44f)
        box(tones.light, x, 41f, 92f, 4.6f, 0.8f)
        box(tones.shade, x + 28f, 41f, 36f, 4.6f, 0.8f)
        poly(tones.base, x - 48f, 36.6f, x, 17f, x + 48f, 36.6f)
        poly(tones.shade, x, 17f, x + 48f, 36.6f, x + 9f, 36.6f)
        poly(tones.dark, x - 28f, 34f, x, 22.6f, x + 28f, 34f)
        sparkle(tones.warm, x, 29.6f, 4.4f)
        // Those who came before, in the shade; the king in the light.
        statue(ArtPiece.QUEEN, x - 28f, 85f, 28f, plinth = false, colors = PieceTones(tones.base, tones.base, tones.shade, tones.dark, tones.dark))
        statue(ArtPiece.BISHOP, x + 28f, 85f, 27f, plinth = false, colors = PieceTones(tones.base, tones.base, tones.shade, tones.dark, tones.dark))
        statue(ArtPiece.KING, x, 85f, 40f, colors = GoldTones)
        glints(x, 62f, 15f, 18f, 6, 47, tones.warm, 3f)
    }
    group(depth = 0.04f) {
        brazier(cx - 18f, 96f)
        brazier(cx + 104f, 96f)
        shade(cx - 44f, 95f, 9f)
        group(cx - 44f, 95f, motion = { t -> dy = -u(3f) * hop(t, 5) }) { statue(ArtPiece.PAWN, cx - 44f, 95f, 28f, plinth = false) }
    }
}

private fun ArtBuilder.column(x: Float, y: Float, cw: Float, ch: Float) {
    box(tones.light, x, y, cw, ch)
    box(tones.gleam, x - cw * 0.24f, y, cw * 0.22f, ch)
    box(tones.base, x + cw * 0.3f, y, cw * 0.4f, ch)
    box(tones.light, x, y, cw * 1.5f, 2.6f, 0.6f)
    box(tones.light, x, y - ch + 3f, cw * 1.6f, 3f, 0.6f)
    box(tones.base, x + cw * 0.4f, y - ch + 3f, cw * 0.8f, 3f, 0.6f)
}

// --- Import ------------------------------------------------------------------------------

/** Games from elsewhere, coming down in crates under balloons. */
private fun ArtBuilder.arrivals() {
    stars(34, 481)
    sun(cx - 26f, 34f, 12f)
    cloud(cx - 80f, 28f, 26f)
    cloud(cx + 100f, 48f, 26f, laps = 2)
    hills(tones.far, 80f, 7f, 2f, 0.1f, depth = 0.34f)
    hills(tones.mid, 86f, 4f, 1.8f, 1.6f, depth = 0.2f)
    group(depth = 0.2f) { for ((dx, s) in listOf(-96f to 20f, -82f to 26f, 104f to 22f)) tree(cx + dx, 90f, s, tones.near, tones.front) }
    balloonWithCrate(cx + 26f, 30f, 27f, 0.1f, ArtPiece.ROOK)
    balloonWithCrate(cx + 72f, 42f, 34f, 0.6f, ArtPiece.KNIGHT)
    hills(tones.near, 92f, 3f, 1.4f, 0.8f, depth = 0.08f)
    group(depth = 0.05f) {
        crate(cx - 40f, 92f, 20f, ArtPiece.QUEEN)
        crate(cx - 19f, 92f, 17f, ArtPiece.BISHOP)
        group(cx - 40f, 72f, motion = { t -> dy = -u(4f) * hop(t, 5) }) { statue(ArtPiece.PAWN, cx - 40f, 72f, 28f, plinth = false, colors = GoldTones) }
    }
}

private fun ArtBuilder.balloonWithCrate(x: Float, y: Float, s: Float, phase: Float, piece: ArtPiece) = group(motion = { t -> dy = u(6f) * wave(t, 1, phase) }) {
    balloon(x, y, s, phase)
    group(x, y, depth = 0.05f, motion = { t ->
        dy = u(s * 0.12f) * wave(t, 2, phase)
        dx = u(s * 0.16f) * wave(t, 1, phase + 0.2f)
        turn = 3f * wave(t, 2, phase + 0.2f)
    }) { crate(x, y + s * 1.05f, s * 0.4f, piece) }
}

/** A wooden crate standing on ([x], [y]), marked with a [piece]. */
private fun ArtBuilder.crate(x: Float, y: Float, s: Float, piece: ArtPiece) {
    box(GoldTones.shade, x, y, s, s, s * 0.08f)
    box(GoldTones.base, x - s * 0.03f, y - s * 0.03f, s * 0.86f, s * 0.86f, s * 0.05f)
    for (k in listOf(0.24f, 0.62f)) box(GoldTones.shade, x, y - s * k, s * 0.9f, s * 0.045f)
    at(x, y - s * 0.16f, s * 0.0062f) { piece(piece, PieceTones(GoldTones.dark, GoldTones.dark, GoldTones.dark, GoldTones.dark, GoldTones.shade)) }
}

// --- Settings ----------------------------------------------------------------------------

/** The workshop: wheels that drive each other, and a pawn keeping an eye on them. */
private fun ArtBuilder.workshop() {
    stars(32, 491)
    sun(cx - 42f, 32f, 12f)
    cloud(cx - 84f, 30f, 24f)
    group(depth = 0.4f) {
        gear(cx + 100f, 30f, 24f, 12, -1, tones.far, tones.sky)
        gear(cx - 88f, 76f, 22f, 11, 1, tones.far, tones.sky)
    }
    hills(tones.mid, 86f, 4f, 1.9f, 0.4f, depth = 0.2f)
    group(depth = 0.06f) {
        // Teeth in step: each wheel turns against the next, as fast as it is small.
        gear(cx + 52f, 46f, 28f, 16, 1, tones.base, tones.near)
        gear(cx + 15f, 69f, 17f, 8, -2, tones.light, tones.near, phase = 8f)
        gear(cx + 88f, 74f, 21f, 12, -1, tones.shade, tones.near, phase = 6f)
        oval(tones.gleam, cx + 52f, 46f, 10f)
        oval(tones.disc, cx + 52f, 46f, 8.4f)
        for (i in 0 until 12) {
            val a = i * PI / 6
            oval(tones.shade, cx + 52f + (cos(a) * 6.6f).toFloat(), 46f + (sin(a) * 6.6f).toFloat(), if (i % 3 == 0) 0.8f else 0.45f)
        }
        group(cx + 52f, 46f, motion = { t -> turn = 360f * 6 * t }) { box(tones.dark, cx + 52f, 46.4f, 0.9f, 6f, 0.4f) }
        group(cx + 52f, 46f, motion = { t -> turn = 360f * t }) { box(tones.ember, cx + 52f, 46.4f, 1.1f, 4.2f, 0.5f) }
    }
    hills(tones.near, 93f, 3f, 1.4f, 1.8f, depth = 0.05f)
    group(depth = 0.04f) {
        shade(cx - 32f, 94f, 10f)
        group(cx - 32f, 94f, motion = { t -> turn = 5f * wave(t, 3) }) { statue(ArtPiece.PAWN, cx - 32f, 94f, 34f, plinth = false, colors = GoldTones) }
        smoke(cx + 15f, 52f, 4f)
    }
}

// --- The end of a game, a try to make again ----------------------------------------------

/** A win: the player's [piece] in gold between laurels, over turning rays; 100 units tall. */
internal fun ArtBuilder.triumph(piece: ArtPiece, x: Float = cx) {
    stars(40, 501, bottom = 80f)
    group(x, 56f, motion = { t -> turn = 360f * t }) { rays(x, 56f, 20f, 130f, 20, listOf(lerp(tones.sky, tones.far, 0.7f), lerp(tones.sky, tones.far, 0.35f))) }
    oval(tones.far, x, 56f, 38f)
    oval(tones.halo, x, 56f, 32f)
    for (side in listOf(-1f, 1f)) flag(x + side * 54f - 8f, 88f, 26f, if (side < 0) tones.warm else tones.light)
    laurel(x, 52f, 38f, GoldTones)
    wall(x, 94f, 44f, 9f, tones.light, tones.shade)
    wall(x, 85f, 34f, 5f, tones.gleam, tones.base)
    group(x, 80f, motion = { t -> dy = -u(4f) * hop(t, 8) }) { statue(piece, x, 80f, 52f, plinth = false, colors = GoldTones) }
    glints(x, 46f, 56f, 32f, 12, 51, tones.warm, 4f)
    mist(95f)
}

/** A setback: the player's [piece] under a passing shower, the sun already behind it; 100 units tall. */
internal fun ArtBuilder.setback(piece: ArtPiece, x: Float = cx) {
    stars(34, 511)
    sun(x + 46f, 34f, 15f)
    hills(tones.far, 80f, 6f, 2.2f, 0.7f)
    hills(tones.mid, 87f, 4f, 1.7f, 2f)
    // Rain, only under its cloud.
    val random = Random(512)
    repeat(16) {
        val dropX = x - 26f + random.nextFloat() * 52f
        val phase = random.nextFloat()
        val fall = u(50f)
        group(dropX, 40f, motion = { t ->
            val p = cycle(t, 14, phase)
            dy = fall * p
            dx = -fall * 0.12f * p
            alpha = (minOf(p, 1f - p) * 6f).coerceAtMost(0.9f)
        }) { box(tones.light, dropX, 44f, 0.9f, 5f, 0.45f) }
    }
    hills(tones.near, 92f, 3f, 1.5f, 0.6f)
    shade(x, 92f, 14f)
    group(x, 92f, motion = { t -> turn = -4f + 2f * wave(t, 3) }) { statue(piece, x, 92f, 42f, plinth = false, colors = GoldTones) }
    group(motion = { t -> dx = u(3f) * wave(t, 2) }) {
        puff(x + 4f, 40f, 62f, lerp(tones.cloud, tones.mid, 0.55f))
        puff(x - 6f, 42f, 52f, lerp(tones.cloud, tones.mid, 0.25f))
    }
    mist(96f)
}

/** A draw: two kings facing each other, neither giving way; 100 units tall. */
internal fun ArtBuilder.truce(x: Float = cx) {
    stars(34, 521)
    sun(x, 40f, 17f)
    cloud(x - 66f, 34f, 26f)
    cloud(x + 60f, 26f, 24f, laps = 2)
    hills(tones.far, 80f, 6f, 2.2f, 0.7f)
    hills(tones.mid, 87f, 4f, 1.7f, 2f)
    boardFloor(x, 82f, 97f, 48f, 66f, rows = 3)
    for (side in listOf(-1f, 1f)) {
        val px = x + side * 21f
        shade(px, 93f, 13f)
        group(px, 93f, motion = { t -> turn = -side * (3f + 3f * wave(t, 3)) }) { statue(ArtPiece.KING, px, 93f, 54f, plinth = false, colors = if (side < 0) GoldTones else PieceTones(tones)) }
    }
    glints(x, 58f, 7f, 16f, 5, 52, tones.warm, 3.4f)
    mist(96f)
}

// --- Emblems: small pictures of one thing, 100 units square -------------------------------

/** Squares of a board changing places: the puzzles by theme. */
internal fun ArtBuilder.themesEmblem() {
    val spots = listOf(-19f to -19f, 19f to -19f, -19f to 19f, 19f to 19f)
    for ((i, spot) in spots.withIndex()) {
        val (dx, dy) = spot
        val x = cx + dx
        val y = 50f + dy
        group(x, y, motion = { t ->
            val glow = hop(t, 6, -i * 0.2f, 0.4f)
            scaleX = 1f + 0.12f * glow
            scaleY = scaleX
            turn = 90f * ease(((cycle(t, 3, -i * 0.08f) - 0.5f) * 4f).coerceIn(0f, 1f))
        }) { box(if (i == 0 || i == 3) tones.light else tones.base, x, y + 16f, 32f, 32f, 8f) }
    }
    at(cx - 19f, 44f, 0.27f) { piece(ArtPiece.KNIGHT, GoldTones) }
}

/** A heart beating: survival. */
internal fun ArtBuilder.heartEmblem() {
    fun beat(t: Float) = hop(t, 20, share = 0.3f) + 0.6f * hop(t, 20, -0.3f, 0.3f)
    group(cx, 52f, motion = { t -> scaleX = 1f + 0.35f * cycle(t, 20); scaleY = scaleX; alpha = 0.5f * (1f - cycle(t, 20)) }) { heart(tones.light, 36f) }
    group(cx, 52f, motion = { t -> scaleX = 1f + 0.1f * beat(t); scaleY = scaleX }) {
        heart(tones.shade, 34f)
        group(motion = { _ -> dx = -u(2.4f); dy = -u(2f) }) { heart(tones.base, 30f) }
        oval(tones.gleam, cx - 15f, 38f, 5.6f, 4f)
    }
}

private fun ArtBuilder.heart(color: Color, r: Float) = shape(color) {
    val y = 52f
    move(cx, y + r * 0.95f)
    curve(cx - r * 0.5f, y + r * 0.55f, cx - r, y + r * 0.2f, cx - r, y - r * 0.28f)
    curve(cx - r, y - r * 0.95f, cx - r * 0.2f, y - r * 0.98f, cx, y - r * 0.4f)
    curve(cx + r * 0.2f, y - r * 0.98f, cx + r, y - r * 0.95f, cx + r, y - r * 0.28f)
    curve(cx + r, y + r * 0.2f, cx + r * 0.5f, y + r * 0.55f, cx, y + r * 0.95f)
    close()
}

/** A stopwatch running: against the clock. */
internal fun ArtBuilder.stopwatchEmblem() {
    box(tones.shade, cx, 24f, 9f, 9f)
    box(tones.dark, cx, 17f, 20f, 8f, 3f)
    group(cx, 56f, motion = { _ -> turn = 42f }) { box(tones.dark, cx, 20f, 9f, 7f, 2f) }
    oval(tones.shade, cx, 56f, 34f)
    oval(tones.base, cx - 1f, 55f, 32.6f)
    oval(tones.gleam, cx, 56f, 25f)
    for (i in 0 until 12) {
        val a = i * PI / 6
        oval(tones.shade, cx + (cos(a) * 20.5f).toFloat(), 56f + (sin(a) * 20.5f).toFloat(), if (i % 3 == 0) 2f else 1f)
    }
    group(cx, 56f, motion = { t -> turn = 360f * floor(t * 96f) / 24f }) { box(tones.ember, cx, 58f, 3f, 20f, 1.5f) }
    oval(tones.dark, cx, 56f, 3.4f)
}

/** The machine: a king with a turning eye. */
internal fun ArtBuilder.engineEmblem() {
    gear(cx - 25f, 74f, 20f, 9, 3, tones.shade, tones.sky)
    gear(cx + 27f, 70f, 17f, 8, -3, tones.shade, tones.sky, phase = 8f)
    statue(ArtPiece.KING, cx, 94f, 86f, plinth = false)
    oval(tones.dark, cx, 62f, 8.6f)
    oval(tones.gleam, cx, 62f, 7f)
    group(cx, 62f, motion = { t -> turn = 360f * 8 * t }) { box(tones.ember, cx, 63f, 2f, 7f, 1f) }
}

/** The globe alone: play online. */
internal fun ArtBuilder.globeEmblem() = globe(cx, 50f, 35f)

/** A crate under its balloon: games from elsewhere. */
internal fun ArtBuilder.balloonEmblem() = balloonWithCrate(cx, 32f, 44f, 0.2f, ArtPiece.KNIGHT)

/** A [piece] in gold, standing on the ground of its world. */
internal fun ArtBuilder.pieceEmblem(piece: ArtPiece) {
    oval(tones.far, cx, 50f, 36f)
    oval(tones.halo, cx, 50f, 29f)
    hills(tones.mid, 84f, 3f, 1.4f, 0.7f)
    group(cx, 90f, motion = { t -> turn = 4f * wave(t, 4) }) { statue(piece, cx, 90f, 72f, plinth = false, colors = GoldTones) }
}

/** The hourglass alone: positions that come back. */
internal fun ArtBuilder.hourglassEmblem() = hourglass(cx, 50f, 86f)
