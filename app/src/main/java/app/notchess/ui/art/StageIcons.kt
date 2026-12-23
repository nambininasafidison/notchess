package app.notchess.ui.art

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.notchess.core.course.StageKind
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors

/*
 * What each kind of stage is, as a small picture in its world's colours and gold: an open
 * book, a target, a rosette, a pawn that comes back, crossed swords, a crown. A stage still
 * closed shows its own under a veil.
 */

/** The picture of a stage of [kind]; [moves] plays its move once, else it stays still. */
@Composable
internal fun StagePicture(kind: StageKind, colors: WorldColors, modifier: Modifier = Modifier, closed: Boolean = false, moves: Boolean = false) {
    val palette = Arcade.palette
    val tones = remember(colors, closed, palette) {
        ArtTones.of(if (closed) ArtTones.veiled(colors, PagePalette.LIGHT) else colors, PagePalette.LIGHT, quiet = closed)
    }
    val gold = if (closed) VeiledGold else GoldTones
    MovingPicture(tones, modifier, moves) {
        when (kind) {
            StageKind.LESSON -> openBook(gold)
            StageKind.PRACTICE -> target(gold)
            StageKind.MASTERY -> rosette(gold)
            StageKind.REVIEW -> comingBack(gold)
            StageKind.GAME -> swords(gold)
            StageKind.BOSS -> crown(gold)
        }
    }
}

/** The tick of a stage done, on the disc of a world in [colors]. */
@Composable
internal fun DonePicture(colors: WorldColors, modifier: Modifier = Modifier) {
    val tones = remember(colors) { ArtTones.of(colors, PagePalette.LIGHT) }
    MovingPicture(tones, modifier, moves = false) { tick(Color.White, tones.dark) }
}

internal val VeiledGold = Color(0xFFB9BECF).let { grey ->
    PieceTones(
        gleam = lerp(GoldTones.gleam, grey, 0.45f),
        light = lerp(GoldTones.light, grey, 0.62f),
        base = lerp(GoldTones.base, grey, 0.66f),
        shade = lerp(GoldTones.shade, grey, 0.66f),
        dark = lerp(GoldTones.dark, grey, 0.5f),
    )
}

internal fun ArtBuilder.tick(face: Color, edge: Color) {
    fun mark(color: Color, dy: Float) = shape(color) {
        move(16f, 52f + dy)
        curve(13f, 47f + dy, 22f, 38f + dy, 28f, 43f + dy)
        line(42f, 57f + dy)
        line(72f, 25f + dy)
        curve(78f, 19f + dy, 89f, 29f + dy, 84f, 36f + dy)
        line(49f, 76f + dy)
        curve(45f, 80f + dy, 39f, 80f + dy, 35f, 76f + dy)
        close()
    }
    mark(edge, 7f)
    mark(face, 0f)
}

/** An open book: the page turns. */
private fun ArtBuilder.openBook(gold: PieceTones) {
    // The cover, under the pages.
    shape(gold.dark) { poly(4f, 30f, 50f, 38f, 96f, 30f, 96f, 85f, 50f, 93f, 4f, 85f) }
    shape(gold.base) { poly(4f, 27f, 50f, 35f, 50f, 89f, 4f, 81f) }
    shape(gold.shade) { poly(96f, 27f, 50f, 35f, 50f, 89f, 96f, 81f) }
    fun page(color: Color, side: Float, lift: Float, wide: Float = 41f) = shape(color) {
        move(50f, 30f)
        curve(50f + side * wide * 0.3f, 18f - lift, 50f + side * wide * 0.72f, 17f - lift, 50f + side * wide, 22f - lift)
        line(50f + side * wide, 74f - lift)
        curve(50f + side * wide * 0.72f, 69f - lift, 50f + side * wide * 0.3f, 70f - lift, 50f, 83f)
        close()
    }
    page(tones.light, -1f, -3f)
    page(tones.base, 1f, -3f)
    page(Color.White, -1f, 0f)
    page(tones.gleam, 1f, 0f)
    // A few lines on the left, a pawn on the right.
    for (i in 0 until 4) {
        val y = 33f + i * 9.5f
        shape(tones.base) { poly(15f, y - 2.6f, 27f, y - 2.4f, if (i == 3) 32f else 42f, y + 2.6f, if (i == 3) 32f else 42f, y + 6.8f, 27f, y + 1.8f, 15f, y + 1.6f) }
    }
    at(70f, 66f, 0.4f) { piece(ArtPiece.PAWN, gold) }
    group(50f, 56f, motion = { t ->
        val p = part(t, 0.1f, 0.75f)
        scaleX = 1f - 2f * slowing(p)
        alpha = if (p <= 0f || p >= 1f) 0f else 1f
    }) { page(tones.gleam, 1f, 4f) }
    // The ribbon.
    poly(tones.ember, 46.5f, 84f, 53.5f, 84f, 53.5f, 99f, 50f, 95f, 46.5f, 99f)
}

/** A target with an arrow in its middle. */
internal fun ArtBuilder.target(gold: PieceTones, ring: Color = tones.base) {
    oval(tones.dark, 47f, 57f, 42f)
    oval(tones.shade, 46f, 54f, 42f)
    oval(ring, 45f, 53f, 40f)
    oval(Color.White, 45f, 53f, 31f)
    oval(ring, 45f, 53f, 22f)
    oval(Color.White, 45f, 53f, 13f)
    oval(tones.ember, 45f, 53f, 6f)
    group(45f, 53f, motion = { t ->
        val left = 1f - slowing(part(t, 0.1f, 0.4f))
        dx = u(60f) * left
        dy = -u(60f) * left
        turn = 45f + 5f * sinus(part(t, 0.4f, 0.9f) * 3f) * (1f - part(t, 0.4f, 0.9f))
    }) {
        box(gold.dark, 46f, 53f, 6.6f, 50f, 2f)
        box(gold.base, 45f, 53f, 4.6f, 50f, 2f)
        poly(gold.base, 45.6f, 14f, 32f, 3f, 32f, -13f, 45.6f, -2f)
        poly(gold.shade, 45.6f, 14f, 59f, 3f, 59f, -13f, 45.6f, -2f)
    }
}

private fun sinus(turns: Float) = wave(turns, 1)

/** A rosette: a test passed. */
private fun ArtBuilder.rosette(gold: PieceTones) {
    for (side in listOf(-1f, 1f)) {
        val x = 50f
        shape(if (side < 0) tones.base else tones.shade) { poly(x, 56f, x + side * 21f, 50f, x + side * 32f, 94f, x + side * 20f, 88f, x + side * 12f, 98f) }
    }
    group(50f, 40f, motion = { t -> turn = 120f * slowing(part(t, 0f, 0.9f)) }) {
        star(gold.shade, 50f, 42f, 33.5f, 39f, 14)
        star(gold.base, 50f, 40f, 33f, 38.6f, 14)
    }
    oval(gold.shade, 50f, 40f, 28f)
    oval(tones.shade, 50f, 40f, 25f)
    oval(tones.base, 49.4f, 39f, 23.6f)
    group(50f, 40f, motion = { t ->
        scaleX = springing(part(t, 0.3f, 0.75f)).coerceAtLeast(0f)
        scaleY = scaleX
    }) {
        star(gold.shade, 50.8f, 41.6f, 8.6f, 19f)
        star(gold.gleam, 50f, 40f, 8.4f, 18.6f)
    }
}

/** The boss's crown, with its jewels. */
internal fun ArtBuilder.crown(gold: PieceTones) {
    fun outline(color: Color, dy: Float) = shape(color) {
        move(12f, 78f + dy)
        line(5f, 33f + dy)
        line(29f, 50f + dy)
        line(50f, 17f + dy)
        line(71f, 50f + dy)
        line(95f, 33f + dy)
        line(88f, 78f + dy)
        close()
    }
    outline(gold.shade, 4f)
    outline(gold.base, 0f)
    // Lit on the left of each point.
    poly(gold.light, 5f, 33f, 29f, 50f, 24f, 78f, 12f, 78f)
    poly(gold.light, 50f, 17f, 50f, 78f, 36f, 78f, 32f, 45f)
    poly(gold.shade, 95f, 33f, 88f, 78f, 78f, 78f, 80f, 44f)
    box(gold.dark, 50f, 93f, 80f, 17f, 5f)
    box(gold.base, 50f, 89f, 80f, 15f, 5f)
    box(gold.light, 44f, 78f, 60f, 3.4f, 1.7f)
    for ((i, point) in listOf(5f to 31f, 50f to 14f, 95f to 31f).withIndex()) {
        val (x, y) = point
        group(x, y, motion = { t ->
            val p = part(t, 0.2f + 0.16f * i, 0.55f + 0.16f * i)
            scaleX = 1f + 0.5f * wave(p / 2f, 1)
            scaleY = scaleX
        }) {
            oval(tones.shade, x, y + 1f, 7f)
            oval(tones.base, x - 0.8f, y, 6f)
            oval(tones.gleam, x - 2.4f, y - 2f, 2f)
        }
    }
    for ((x, color) in listOf(26f to tones.base, 50f to tones.ember, 74f to tones.base)) {
        poly(tones.dark, x, 75.5f, x + 7f, 82f, x, 89f, x - 7f, 82f)
        poly(color, x, 76.6f, x + 5.6f, 82f, x, 87.6f, x - 5.6f, 82f)
    }
}
