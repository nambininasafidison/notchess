package app.notchess.ui.art

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The things of the small action pictures (see ActionIcon): flags, cups, clocks, a padlock,
 * the sun and the moon. 100 units square, at rest at time 1.
 */

private fun sway(t: Float, times: Int, from: Float = 0f, to: Float = 0.9f): Float {
    val p = part(t, from, to)
    return sin(2 * PI * times * p).toFloat() * (1f - p)
}

// --- The end of a game -------------------------------------------------------------------

/** The white flag: resign. */
internal fun ArtBuilder.whiteFlag(gold: PieceTones) {
    oval(tones.shade, 25f, 94f, 18f, 4.6f)
    group(22f, 94f, motion = { t -> turn = 7f * sway(t, 2) }) {
        fun cloth(color: Color, dy: Float) = shape(color) {
            move(24f, 13f + dy)
            curve(44f, -1f + dy, 58f, 27f + dy, 94f, 11f + dy)
            line(94f, 55f + dy)
            curve(58f, 71f + dy, 44f, 43f + dy, 24f, 57f + dy)
            close()
        }
        cloth(tones.shade, 5f)
        cloth(Color.White, 0f)
        // The fold of the cloth.
        shape(tones.sky) {
            move(48f, 9f)
            curve(56f, 13f, 60f, 18f, 68f, 18.6f)
            line(68f, 62.4f)
            curve(60f, 61f, 54f, 56f, 48f, 52.6f)
            close()
        }
        box(gold.shade, 22f, 95f, 8f, 88f, 3f)
        box(gold.base, 20.6f, 95f, 4.6f, 88f, 2f)
        oval(gold.shade, 22f, 7f, 6.6f)
        oval(gold.base, 21f, 6f, 5.2f)
    }
}

/** Scales in balance: a draw. */
internal fun ArtBuilder.scales(gold: PieceTones) {
    fun tilt(t: Float) = 11f * sway(t, 2)
    box(gold.dark, 50f, 98f, 48f, 8f, 4f)
    box(gold.base, 50f, 94f, 46f, 8f, 4f)
    box(gold.shade, 50f, 88f, 9f, 72f, 3f)
    box(gold.base, 48f, 88f, 4.6f, 72f, 2f)
    for (side in listOf(-1f, 1f)) {
        val x = 50f + side * 34f
        group(motion = { t -> dy = u(34f) * sin(tilt(t) * PI / 180).toFloat() * side }) {
            poly(gold.shade, x - 1.4f, 20f, x + 1.4f, 20f, x + 17f, 60f, x + 13f, 60f, x, 26f, x - 13f, 60f, x - 17f, 60f)
            at(x, 63f, 0.36f) { piece(ArtPiece.PAWN, if (side < 0) gold else PieceTones(tones)) }
            shape(gold.shade) {
                move(x - 19f, 60f)
                line(x + 19f, 60f)
                curve(x + 16f, 76f, x - 16f, 76f, x - 19f, 60f)
                close()
            }
            shape(gold.base) {
                move(x - 19f, 60f)
                line(x + 6f, 60f)
                curve(x + 2f, 70f, x - 14f, 72f, x - 19f, 60f)
                close()
            }
        }
    }
    group(50f, 20f, motion = { t -> turn = tilt(t) }) {
        box(gold.shade, 50f, 25f, 80f, 8f, 4f)
        box(gold.light, 50f, 21.6f, 76f, 3f, 1.5f)
    }
    oval(gold.dark, 50f, 19f, 9.4f)
    oval(tones.base, 50f, 17.6f, 8.6f)
    oval(tones.gleam, 47.4f, 14.6f, 2.8f)
}

/** A gold cup: victory. */
internal fun ArtBuilder.cup(gold: PieceTones) = group(50f, 94f, motion = { t -> dy = -u(12f) * sin(PI * part(t, 0f, 0.4f)).toFloat(); turn = 8f * sway(t, 2, 0.3f) }) {
    box(tones.dark, 50f, 99f, 50f, 12f, 4f)
    box(tones.base, 50f, 95f, 50f, 12f, 4f)
    box(tones.gleam, 42f, 87f, 26f, 2.6f, 1.3f)
    for (side in listOf(-1f, 1f)) ring(if (side < 0) gold.base else gold.shade, 50f + side * 32f, 26f, 9f, 16.5f)
    box(gold.dark, 50f, 84f, 30f, 6f, 3f)
    box(gold.shade, 50f, 82f, 11f, 24f)
    fun bowl(color: Color, left: Float, right: Float) = shape(color) {
        move(50f - 34f * left, 5f)
        line(50f + 34f * right, 5f)
        curve(50f + 34f * right, 44f, 50f + 18f * right, 66f, 50f, 68f)
        curve(50f - 18f * left, 66f, 50f - 34f * left, 44f, 50f - 34f * left, 5f)
        close()
    }
    bowl(gold.shade, 1f, 1f)
    bowl(gold.base, 1f, 0.52f)
    bowl(gold.light, 0.78f, -0.42f)
    box(gold.dark, 50f, 11f, 74f, 5f, 2.5f)
    box(gold.light, 50f, 8f, 74f, 7f, 3.5f)
    star(tones.dark, 50f, 36f, 7f, 15f)
    star(Color.White, 50f, 34f, 6.6f, 14.4f)
}

/** A gold pawn under the rain: a loss. */
internal fun ArtBuilder.shower(gold: PieceTones) {
    oval(tones.far, 50f, 95f, 26f, 5f)
    at(50f, 96f, 0.52f) { piece(ArtPiece.PAWN, gold) }
    for ((i, x) in listOf(20f, 34f, 66f, 80f).withIndex()) group(motion = { t ->
        val p = (part(t, 0f, 0.98f) * 2f + i * 0.23f) % 1f
        dy = if (t >= 1f) 0f else u(26f) * (p - 0.4f)
    }) { box(tones.base, x, 74f - 9f * (i % 2), 5f, 15f, 2.5f) }
    group(motion = { t -> dx = u(6f) * sway(t, 1) }) {
        puff(50f, 46f, 88f, tones.shade)
        puff(49f, 42f, 86f, tones.light)
    }
}

// --- Things of the app -------------------------------------------------------------------

/** A corner of a board with a gold pawn on it. */
internal fun ArtBuilder.smallBoard(gold: PieceTones, dark: Color = tones.base) {
    box(tones.dark, 50f, 98f, 92f, 88f, 13f)
    box(dark, 50f, 93f, 92f, 88f, 13f)
    for (row in 0 until 3) for (column in 0 until 3) if ((row + column) % 2 == 0) {
        box(tones.gleam, 24f + 26f * column, 36f + 26f * row, 26f, 26f, 3f)
    }
    group(50f, 80f, motion = { t -> dy = -u(16f) * sin(PI * part(t, 0f, 0.55f)).toFloat() }) { at(50f, 82f, 0.62f) { piece(ArtPiece.PAWN, gold) } }
}

/** A padlock: closed for now. */
internal fun ArtBuilder.padlock(gold: PieceTones) = group(50f, 50f, motion = { t -> turn = 9f * sway(t, 3) }) {
    fun shackle(color: Color, dy: Float) = shape(color) {
        move(22f, 56f + dy)
        line(22f, 32f + dy)
        curve(22f, -7f + dy, 78f, -7f + dy, 78f, 32f + dy)
        line(78f, 56f + dy)
        line(63f, 56f + dy)
        line(63f, 33f + dy)
        curve(63f, 13f + dy, 37f, 13f + dy, 37f, 33f + dy)
        line(37f, 56f + dy)
        close()
    }
    shackle(tones.dark, 4f)
    shackle(tones.light, 0f)
    box(gold.dark, 50f, 98f, 78f, 54f, 13f)
    box(gold.shade, 50f, 94f, 78f, 54f, 13f)
    box(gold.base, 43f, 94f, 64f, 54f, 12f)
    box(gold.light, 40f, 48f, 48f, 4f, 2f)
    oval(gold.dark, 50f, 64f, 8f)
    shape(gold.dark) { rounded(47f, 66f, 0f, 53f, 66f, 0f, 57f, 82f, 3f, 43f, 82f, 3f) }
}

/** A calendar page: today is in gold. */
internal fun ArtBuilder.calendar(gold: PieceTones) {
    box(tones.dark, 50f, 98f, 88f, 84f, 14f)
    box(Color.White, 50f, 93f, 88f, 82f, 14f)
    shape(tones.base) { rounded(6f, 11f, 14f, 94f, 11f, 14f, 94f, 38f, 0f, 6f, 38f, 0f) }
    for (row in 0 until 2) for (column in 0 until 3) {
        val today = row == 1 && column == 1
        val x = 25f + 25f * column
        val y = 60f + 23f * row
        if (today) {
            group(x, y - 8f, motion = { t -> scaleX = springing(part(t, 0.1f, 0.6f)).coerceAtLeast(0.01f); scaleY = scaleX }) {
                box(gold.shade, x, y + 3f, 21f, 20f, 5f)
                box(gold.base, x, y + 1f, 21f, 19f, 5f)
            }
        } else {
            box(tones.light, x, y - 1f, 15f, 14f, 4f)
        }
    }
    for (x in listOf(30f, 70f)) {
        box(tones.dark, x, 22f, 10f, 20f, 5f)
        box(tones.gleam, x - 1f, 20f, 7f, 18f, 3.5f)
    }
}

/** An arrow coming down in its tray, with a page behind it if it brings a [sheet]. */
internal fun ArtBuilder.tray(gold: PieceTones, sheet: Boolean) {
    group(motion = { t -> dy = -u(34f) * (1f - springing(part(t, 0f, 0.6f))) }) {
        if (sheet) {
            box(tones.shade, 50f, 84f, 62f, 80f, 7f)
            box(Color.White, 50f, 82f, 60f, 79f, 7f)
            for (i in 0 until 3) box(tones.light, 50f, 21f + 12f * i, 42f, 5f, 2.5f)
        }
        val k = if (sheet) 0.72f else 1f
        val tip = 74f
        fun y(v: Float) = tip - (tip - v) * k
        fun x(v: Float) = 50f + (v - 50f) * k
        fun down(color: Color, dy: Float) = shape(color) {
            rounded(x(38f), y(3f) + dy, 5f, x(62f), y(3f) + dy, 5f, x(62f), y(36f) + dy, 0f, x(80f), y(36f) + dy, 6f, 50f, tip + dy, 7f, x(20f), y(36f) + dy, 6f, x(38f), y(36f) + dy, 0f)
        }
        down(gold.dark, 4f)
        down(gold.base, 0f)
        shape(gold.shade) { rounded(50f, y(3f), 0f, x(62f), y(3f), 5f, x(62f), y(36f), 0f, x(80f), y(36f), 6f, 50f, tip, 0f) }
    }
    fun box3(color: Color, dy: Float) = shape(color) {
        rounded(4f, 60f + dy, 6f, 20f, 60f + dy, 6f, 24f, 77f + dy, 5f, 76f, 77f + dy, 5f, 80f, 60f + dy, 6f, 96f, 60f + dy, 6f, 91f, 94f + dy, 9f, 9f, 94f + dy, 9f)
    }
    box3(tones.dark, 5f)
    box3(tones.base, 0f)
    shape(tones.shade) { rounded(50f, 77f, 0f, 76f, 77f, 5f, 80f, 60f, 6f, 96f, 60f, 6f, 91f, 94f, 9f, 50f, 94f, 0f) }
}

/** A phone: as the system does. */
internal fun ArtBuilder.phone(gold: PieceTones) = group(50f, 50f, motion = { t -> turn = 9f * sway(t, 2) }) {
    box(tones.dark, 50f, 99f, 60f, 94f, 12f)
    box(tones.shade, 50f, 95f, 60f, 94f, 12f)
    box(tones.gleam, 50f, 83f, 50f, 72f, 5f)
    // Half by day, half by night.
    shape(tones.dark) { rounded(50f, 11f, 0f, 75f, 11f, 5f, 75f, 83f, 5f, 50f, 83f, 0f) }
    oval(gold.base, 50f, 47f, 15f)
    shape(tones.gleam) {
        move(50f, 32f)
        curve(70f, 32f, 70f, 62f, 50f, 62f)
        close()
    }
    box(tones.light, 50f, 91.6f, 16f, 4f, 2f)
}

/** The sun: the light theme. */
internal fun ArtBuilder.daySun(gold: PieceTones) {
    group(50f, 50f, motion = { t -> turn = 90f * slowing(part(t, 0f, 0.9f)) }) {
        for (i in 0 until 8) group(50f, 50f, motion = { _ -> turn = 45f * i }) { box(if (i % 2 == 0) gold.shade else gold.base, 50f, 15f, 11f, 15f, 5.5f) }
    }
    oval(gold.shade, 50f, 51f, 27f)
    oval(gold.base, 49f, 49f, 25.6f)
    oval(gold.light, 44f, 43f, 14f)
}

/** The moon and two stars: the dark theme. */
internal fun ArtBuilder.nightMoon(gold: PieceTones) {
    fun crescent(color: Color, dy: Float) = shape(color) {
        move(58f, 6f + dy)
        curve(20f, 2f + dy, 2f, 34f + dy, 10f, 60f + dy)
        curve(19f, 90f + dy, 58f, 100f + dy, 82f, 71f + dy)
        curve(56f, 74f + dy, 28f, 48f + dy, 58f, 6f + dy)
        close()
    }
    group(45f, 50f, motion = { t -> turn = -30f * (1f - springing(part(t, 0f, 0.7f))) }) {
        crescent(tones.dark, 5f)
        crescent(tones.base, 0f)
        oval(tones.shade, 28f, 60f, 6f)
        oval(tones.shade, 42f, 78f, 4f)
        oval(tones.shade, 24f, 36f, 3.4f)
    }
    for ((i, spot) in listOf(Triple(76f, 26f, 18f), Triple(86f, 56f, 10f)).withIndex()) {
        val (x, y, r) = spot
        group(x, y, motion = { t -> scaleX = springing(part(t, 0.3f + 0.2f * i, 0.8f + 0.2f * i)).coerceAtLeast(0.01f); scaleY = scaleX }) { sparkle(gold.base, x, y, r) }
    }
}

/** A gold horn and its sound: the sounds. */
internal fun ArtBuilder.horn(gold: PieceTones) {
    for ((i, r) in listOf(17f, 32f).withIndex()) group(motion = { t -> alpha = part(t, 0.25f + 0.25f * i, 0.45f + 0.25f * i) }) {
        shape(if (i == 0) tones.base else tones.light) {
            val x = 60f
            val y = 48f
            for (k in 0..10) {
                val a = (-48f + 96f * k / 10) * PI / 180
                val px = x + (r + 4.4f) * cos(a).toFloat()
                val py = y + (r + 4.4f) * sin(a).toFloat()
                if (k == 0) move(px, py) else line(px, py)
            }
            for (k in 10 downTo 0) {
                val a = (-48f + 96f * k / 10) * PI / 180
                line(x + (r - 4.4f) * cos(a).toFloat(), y + (r - 4.4f) * sin(a).toFloat())
            }
            close()
        }
    }
    group(30f, 50f, motion = { t -> scaleX = 1f + 0.08f * sway(t, 4); scaleY = scaleX }) {
        shape(gold.dark) { rounded(4f, 34f, 8f, 26f, 34f, 0f, 58f, 10f, 7f, 58f, 96f, 7f, 26f, 72f, 0f, 4f, 72f, 8f) }
        shape(gold.base) { rounded(4f, 30f, 8f, 26f, 30f, 0f, 58f, 5f, 7f, 58f, 91f, 7f, 26f, 67f, 0f, 4f, 67f, 8f) }
        shape(gold.shade) { rounded(4f, 48f, 0f, 58f, 48f, 0f, 58f, 91f, 7f, 26f, 67f, 0f, 4f, 67f, 8f) }
        shape(gold.light) { rounded(47f, 14f, 4f, 58f, 5f, 7f, 58f, 91f, 7f, 47f, 82f, 4f) }
    }
}

/** A pawn and the moves it will make by itself: the premoves. */
internal fun ArtBuilder.queued(gold: PieceTones) {
    for ((i, x) in listOf(50f, 74f).withIndex()) group(motion = { t ->
        dx = -u(20f) * (1f - springing(part(t, 0.12f + 0.16f * i, 0.6f + 0.16f * i)))
        alpha = part(t, 0.1f + 0.16f * i, 0.3f + 0.16f * i)
    }) {
        fun mark(color: Color, dy: Float) = shape(color) {
            rounded(x - 7f, 30f + dy, 5f, x + 4f, 19f + dy, 5f, x + 26f, 49f + dy, 5f, x + 4f, 79f + dy, 5f, x - 7f, 68f + dy, 5f, x + 7f, 49f + dy, 3f)
        }
        mark(tones.dark, 5f)
        mark(if (i == 0) tones.base else tones.light, 0f)
    }
    at(25f, 90f, 0.82f) { piece(ArtPiece.PAWN, gold) }
}

/** Two bubbles talking: the language. */
internal fun ArtBuilder.speech(gold: PieceTones) {
    group(80f, 90f, motion = { t -> scaleX = springing(part(t, 0.25f, 0.8f)).coerceAtLeast(0.01f); scaleY = scaleX }) {
        fun small(color: Color, dy: Float) = shape(color) { rounded(38f, 40f + dy, 14f, 97f, 40f + dy, 14f, 97f, 82f + dy, 14f, 84f, 82f + dy, 0f, 86f, 97f + dy, 3f, 66f, 82f + dy, 0f, 38f, 82f + dy, 14f) }
        small(gold.dark, 3f)
        small(gold.base, 0f)
        for (i in 0 until 3) oval(gold.dark, 56f + 13f * i, 64f, 4f)
    }
    group(20f, 70f, motion = { t -> scaleX = springing(part(t, 0f, 0.5f)).coerceAtLeast(0.01f); scaleY = scaleX }) {
        fun large(color: Color, dy: Float) = shape(color) { rounded(3f, 4f + dy, 17f, 74f, 4f + dy, 17f, 74f, 54f + dy, 17f, 34f, 54f + dy, 0f, 15f, 71f + dy, 3f, 17f, 54f + dy, 0f, 3f, 54f + dy, 17f) }
        large(tones.dark, 5f)
        large(tones.base, 0f)
        box(Color.White, 38f, 24f, 46f, 7f, 3.5f)
        box(Color.White, 32f, 39f, 34f, 7f, 3.5f)
    }
}

/** An "i" on a coin: about the app. */
internal fun ArtBuilder.info(gold: PieceTones) = group(50f, 50f, motion = { t -> scaleX = cos(2 * PI * slowing(part(t, 0f, 0.9f))).toFloat().let { if (kotlin.math.abs(it) < 0.05f) 0.05f else it } }) {
    oval(tones.dark, 50f, 54f, 44f)
    oval(tones.shade, 50f, 49f, 44f)
    oval(tones.base, 49f, 48f, 40f)
    oval(gold.light, 50f, 27f, 7.6f)
    box(gold.light, 50f, 76f, 13f, 36f, 6f)
}

// --- How fast, and against whom ----------------------------------------------------------

/** A bullet: one or two minutes. */
internal fun ArtBuilder.bullet(gold: PieceTones) = group(50f, 50f, motion = { t -> turn = 45f; val p = 1f - slowing(part(t, 0f, 0.6f)); dx = -u(60f) * p; dy = u(60f) * p }) {
    fun half(color: Color, left: Float, right: Float) = shape(color) {
        move(50f, 0f)
        curve(50f + 23f * right, 12f, 50f + 23f * right, 32f, 50f + 23f * right, 46f)
        line(50f - 23f * left, 46f)
        curve(50f - 23f * left, 32f, 50f - 23f * left, 12f, 50f, 0f)
        close()
    }
    half(tones.shade, 1f, 1f)
    half(tones.base, 1f, 0.2f)
    half(tones.light, 0.72f, -0.24f)
    box(gold.shade, 50f, 86f, 46f, 40f, 3f)
    box(gold.base, 42f, 86f, 28f, 40f, 3f)
    box(gold.light, 37f, 84f, 8f, 36f, 3f)
    box(gold.dark, 50f, 98f, 52f, 9f, 4f)
}

/** A flash of lightning: blitz. */
internal fun ArtBuilder.lightning(gold: PieceTones) = group(50f, 50f, motion = { t ->
    alpha = if (t < 0.12f || t in 0.24f..0.34f) 0.2f else 1f
    scaleX = 1f + 0.12f * sin(PI * part(t, 0.3f, 0.8f)).toFloat()
    scaleY = scaleX
}) {
    fun bolt(color: Color, dy: Float) = shape(color) { rounded(58f, 1f + dy, 5f, 16f, 54f + dy, 5f, 44f, 54f + dy, 2f, 34f, 95f + dy, 5f, 84f, 38f + dy, 5f, 56f, 38f + dy, 2f, 66f, 3f + dy, 4f) }
    bolt(gold.dark, 5f)
    bolt(gold.base, 0f)
    poly(gold.light, 57f, 6f, 24f, 50f, 48f, 50f, 45f, 46f, 34f, 46f)
    poly(gold.shade, 84f - 6f, 41f, 38f, 89f, 47f, 52f, 53f, 52f, 47f, 74f)
}

/** Without end: no clock. */
internal fun ArtBuilder.endless(gold: PieceTones) {
    val steps = 150
    fun band(color: Color, wide: Float, dy: Float, from: Int = 0, to: Int = steps) {
        for (i in from until to) {
            val a = 2 * PI * i / steps
            val k = 1f / (1f + sin(a) * sin(a)).toFloat()
            oval(color, 50f + 37f * cos(a).toFloat() * k * 1.02f, 50f + dy + 62f * (sin(a) * cos(a)).toFloat() * k, wide)
        }
    }
    band(tones.dark, 9f, 5f)
    band(tones.base, 9f, 0f)
    band(tones.light, 4f, -2.4f, 12, 66)
    group(motion = { t ->
        val a = 2 * PI * t
        val k = 1f / (1f + sin(a) * sin(a)).toFloat()
        dx = u(37.7f * cos(a).toFloat() * k - 37.7f)
        dy = u(62f * (sin(a) * cos(a)).toFloat() * k)
    }) {
        oval(gold.dark, 87.7f, 52f, 11.6f)
        oval(gold.base, 87.7f, 50f, 11.6f)
        oval(gold.gleam, 84.4f, 46.4f, 3.6f)
    }
}

/** Two pawns side by side: a friend. */
internal fun ArtBuilder.twoPawns(gold: PieceTones) {
    group(68f, 96f, motion = { t -> turn = 9f * sway(t, 2) }) { at(68f, 92f, 0.78f) { piece(ArtPiece.PAWN, PieceTones(tones)) } }
    group(33f, 98f, motion = { t -> turn = -9f * sway(t, 2) }) { at(33f, 98f, 0.9f) { piece(ArtPiece.PAWN, gold) } }
}

/** A square of a board between its file and its rank. */
internal fun ArtBuilder.labelledSquare(gold: PieceTones) {
    box(tones.dark, 60f, 78f, 72f, 72f, 12f)
    box(tones.base, 60f, 72f, 72f, 70f, 12f)
    for (row in 0 until 2) for (col in 0 until 2) if ((row + col) % 2 == 0) box(tones.gleam, 45f + 30f * col, 36f + 30f * row, 27f, 27f, 5f)
    // Along its edges, what names its lines.
    for (i in 0 until 2) {
        group(12f, 24f + 30f * i, motion = { t -> dx = -u(5f) * sin(PI * part(t, 0.1f * i, 0.1f * i + 0.4f)).toFloat() }) { box(gold.shade, 12f, 31f + 30f * i, 13f, 13f, 4f); box(gold.base, 12f, 29f + 30f * i, 13f, 13f, 4f) }
        group(45f + 30f * i, 92f, motion = { t -> dy = u(5f) * sin(PI * part(t, 0.2f + 0.1f * i, 0.6f + 0.1f * i)).toFloat() }) { box(gold.shade, 45f + 30f * i, 99f, 13f, 13f, 4f); box(gold.base, 45f + 30f * i, 97f, 13f, 13f, 4f) }
    }
}

/** A flame with a golden heart, that leaps up. */
internal fun ArtBuilder.fire(gold: PieceTones) = group(50f, 94f, motion = { t ->
    val p = part(t, 0f, 0.8f)
    scaleY = 1f + 0.14f * sin(3 * PI * p).toFloat() * (1f - p)
    turn = 7f * sin(4 * PI * p).toFloat() * (1f - p)
}) {
    fun tongue(color: Color, k: Float, dx: Float = 0f) = shape(color) {
        val x = 50f + dx
        fun py(up: Float) = 94f - up * k
        move(x, py(0f))
        curve(x - 26f * k, py(0f), x - 38f * k, py(18f), x - 34f * k, py(38f))
        curve(x - 31f * k, py(50f), x - 21f * k, py(56f), x - 18f * k, py(66f))
        curve(x - 8f * k, py(60f), x - 7f * k, py(52f), x - 8f * k, py(46f))
        curve(x + 3f * k, py(56f), x + 9f * k, py(72f), x + 2f * k, py(90f))
        curve(x + 24f * k, py(76f), x + 38f * k, py(54f), x + 35f * k, py(32f))
        curve(x + 33f * k, py(12f), x + 20f * k, py(0f), x, py(0f))
        close()
    }
    tongue(tones.shade, 1f, 2.4f)
    tongue(tones.ember, 1f)
    tongue(gold.base, 0.62f, 1f)
    tongue(gold.gleam, 0.32f, 1.6f)
}
