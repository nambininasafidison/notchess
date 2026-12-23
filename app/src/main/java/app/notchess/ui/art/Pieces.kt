package app.notchess.ui.art

import androidx.compose.ui.graphics.Color

/*
 * The six pieces, turned like real ones: one outline seen from the side, whose shaded
 * side and gleam follow every curve. Drawn standing on (0, 0), 100 units tall.
 */

internal enum class ArtPiece { PAWN, KNIGHT, BISHOP, ROOK, QUEEN, KING }

/** The tones of a piece. */
internal class PieceTones(val gleam: Color, val light: Color, val base: Color, val shade: Color, val dark: Color) {
    constructor(tones: ArtTones) : this(tones.gleam, tones.light, tones.base, tones.shade, tones.dark)
}

private val SIDES = listOf(-1f, 1f)

/** The player's own piece on the journey: gold in every world. */
internal val GoldTones = PieceTones(
    gleam = Color(0xFFFFF6D9),
    light = Color(0xFFFFE08A),
    base = Color(0xFFFFC23D),
    shade = Color(0xFFE08E14),
    dark = Color(0xFF7A4306),
)

/** Half an outline, from the top of the axis to its foot: distances from the axis and heights, 0 at the top. */
private typealias Turning = Lathe.() -> Unit

/** Traces a [Turning] at a fraction of its width, on one side of the axis. */
private class Lathe(private val path: ArtPath, private val k: Float) {
    fun from(r: Float, y: Float) = path.move(r * k, y - 100f)
    fun line(r: Float, y: Float) = path.line(r * k, y - 100f)
    fun curve(r1: Float, y1: Float, r2: Float, y2: Float, r: Float, y: Float) = path.curve(r1 * k, y1 - 100f, r2 * k, y2 - 100f, r * k, y - 100f)
}

private fun ArtBuilder.half(color: Color, k: Float, turning: Turning) = shape(color) {
    Lathe(this, k).turning()
    close()
}

/** Both sides of the axis in one shape, so that no seam shows between them. */
private fun ArtBuilder.both(color: Color, left: Float, right: Float, turning: Turning) = shape(color) {
    Lathe(this, -left).turning()
    close()
    Lathe(this, right).turning()
    close()
}

/** A turned part: its face, its shaded side on the right, its gleam on the left. */
private fun ArtBuilder.turned(tones: PieceTones, turning: Turning) {
    both(tones.base, 1f, 1f, turning)
    half(tones.shade, 1f, turning)
    half(tones.light, -0.8f, turning)
    both(tones.base, 0.46f, 0.34f, turning)
}

/** The shadow a head or a collar casts on the neck below it, [r] wide. */
private fun ArtBuilder.cast(tones: PieceTones, r: Float, y: Float, deep: Float = 5f) = shape(tones.shade) {
    move(-r, y - 100f)
    line(r, y - 100f)
    curve(r * 0.9f, y - 100f + deep, -r * 0.5f, y - 100f + deep, -r, y - 100f)
    close()
}

/** The foot shared by the pieces: a ring, then a wide base. */
private fun Lathe.foot(ring: Float, wide: Float) {
    line(ring - 1f, 79f)
    curve(ring + 2.5f, 79.5f, ring + 2.5f, 84.5f, ring - 1f, 85f)
    curve(ring + 2f, 86f, wide, 88f, wide, 93f)
    line(wide, 95f)
    curve(wide, 98.5f, wide * 0.55f, 100f, 0f, 100f)
}

/** A collar around the neck, [r] wide, at [y]; the outline goes on from [inner]. */
private fun Lathe.collar(r: Float, y: Float, inner: Float) {
    line(r - 1.5f, y)
    curve(r + 1.5f, y + 0.5f, r + 1.5f, y + 4.5f, r - 1.5f, y + 5f)
    line(inner, y + 6f)
}

internal fun ArtBuilder.piece(piece: ArtPiece, tones: PieceTones = PieceTones(this.tones)) {
    when (piece) {
        ArtPiece.PAWN -> turned(tones) {
            from(0f, 8f)
            curve(11.5f, 8f, 20f, 16.5f, 20f, 27f)
            curve(20f, 34.5f, 16f, 40.5f, 10.5f, 43.5f)
            collar(21f, 45f, 11f)
            curve(12f, 63f, 16f, 72f, 23f, 78f)
            foot(25f, 33f)
        }.also { cast(tones, 11.2f, 51f) }
        ArtPiece.BISHOP -> {
            turned(tones) {
                from(0f, 6f)
                curve(13f, 12f, 19f, 24f, 17.5f, 35f)
                curve(16.5f, 41f, 13f, 45f, 9.5f, 47f)
                collar(19f, 48f, 9.5f)
                curve(10f, 64f, 15f, 73f, 22f, 78f)
                foot(24f, 31f)
            }
            turned(tones) {
                from(0f, 0f)
                curve(3.2f, 0f, 5.2f, 2.2f, 5.2f, 5f)
                curve(5.2f, 7.6f, 3.2f, 9.6f, 0f, 9.6f)
            }
            cast(tones, 9.6f, 54f)
            // The cut in the mitre.
            shape(tones.dark) {
                move(3.5f, -83f)
                line(13.2f, -70f)
                line(11.4f, -67.6f)
                line(0.8f, -80.4f)
                close()
            }
        }
        ArtPiece.ROOK -> {
            // The far side of the battlements, seen through the gaps.
            box(tones.dark, 0f, -83f, 44f, 8f)
            turned(tones) {
                from(0f, 17f)
                line(24f, 17f)
                line(24f, 27f)
                curve(24f, 31f, 17f, 31f, 16.5f, 35f)
                curve(16.5f, 52f, 18f, 66f, 23f, 78f)
                foot(25f, 33f)
            }
            shape(tones.base) { poly(-24f, -95f, -14f, -95f, -14f, -82f, -24f, -82f) }
            shape(tones.light) { poly(-22f, -95f, -17f, -95f, -17f, -82f, -22f, -82f) }
            shape(tones.base) { poly(-6f, -95f, 6f, -95f, 6f, -82f, -6f, -82f) }
            shape(tones.shade) { poly(14f, -95f, 24f, -95f, 24f, -82f, 14f, -82f) }
            shape(tones.base) { poly(14f, -95f, 15.6f, -95f, 15.6f, -82f, 14f, -82f) }
            // An arrow slit.
            shape(tones.dark) { box(-1f, -44f, 4.4f, 13f, 2.2f) }
        }
        ArtPiece.QUEEN -> {
            fun crown(k: Float): ArtPath.() -> Unit = {
                move(0f, -66f)
                line(11f * k, -66f)
                line(25f * k, -88f)
                line(14f * k, -80f)
                line(9.5f * k, -93f)
                line(3f * k, -80.5f)
                line(0f, -84f)
                close()
            }
            shape(tones.base, crown(-1f))
            shape(tones.shade, crown(1f))
            shape(tones.base) { poly(0f, -84f, 3f, -80.5f, 5f, -84.3f, 5f, -66f, 0f, -66f) }
            shape(tones.light) { poly(-23f, -86.4f, -14f, -80f, -11f, -88.6f, -9f, -66f, -10.4f, -66f) }
            turned(tones) {
                from(0f, 12f)
                curve(2.8f, 12f, 4f, 14f, 4f, 16f)
                curve(4f, 18.4f, 2.4f, 20f, 0f, 20f)
            }
            for (side in SIDES) {
                val tone = if (side < 0) tones.light else tones.shade
                oval(tone, 25.5f * side, -90f, 3.4f)
                oval(if (side < 0) tones.base else tones.shade, 9.6f * side, -95.6f, 3.4f)
            }
            turned(tones) {
                from(0f, 33f)
                line(11f, 33f)
                collar(19f, 34f, 9.5f)
                collar(15f, 40.5f, 8.5f)
                curve(9f, 62f, 14f, 73f, 23f, 78f)
                foot(25f, 33f)
            }
            cast(tones, 8.6f, 46.5f)
        }
        ArtPiece.KING -> {
            // The cross.
            shape(tones.base) { poly(-2.6f, -100f, 2.6f, -100f, 2.6f, -84f, -2.6f, -84f) }
            shape(tones.base) { poly(-8f, -96f, 8f, -96f, 8f, -90.6f, -8f, -90.6f) }
            shape(tones.shade) { poly(0.6f, -100f, 2.6f, -100f, 2.6f, -96f, 8f, -96f, 8f, -90.6f, 2.6f, -90.6f, 2.6f, -84f, 0.6f, -84f) }
            turned(tones) {
                from(0f, 14f)
                curve(9f, 14f, 18f, 15f, 23f, 19.5f)
                curve(20f, 25f, 14.5f, 30f, 12.5f, 35f)
                collar(20f, 36f, 10f)
                collar(16f, 42.5f, 9f)
                curve(9.5f, 63f, 14.5f, 73f, 23.5f, 78f)
                foot(25.5f, 33.5f)
            }
            cast(tones, 9.1f, 48.5f)
            // The rim of the crown.
            shape(tones.dark) {
                move(-22f, -80f)
                curve(-13f, -76f, 13f, -76f, 22f, -80f)
                curve(21f, -78.4f, 20.4f, -77.6f, 19.8f, -76.8f)
                curve(11f, -73.4f, -11f, -73.4f, -19.8f, -76.8f)
                close()
            }
        }
        ArtPiece.KNIGHT -> knight(tones)
    }
}

/** The knight: a carved horse's head looking left, on the same foot as the others. */
private fun ArtBuilder.knight(tones: PieceTones) {
    // The mane, one heavy sweep laid along the neck, with a single carved line.
    shape(tones.shade) {
        move(-1f, -90f)
        curve(4f, -96f, 12f, -95f, 18f, -89f)
        curve(29f, -79f, 34.5f, -62f, 33.5f, -44f)
        curve(33f, -34f, 31f, -26f, 34f, -20f)
        line(10f, -20f)
        close()
    }
    shape(tones.base) {
        move(-1f, -90f)
        curve(4f, -96f, 12f, -95f, 18f, -89f)
        curve(29f, -79f, 34.5f, -62f, 33.5f, -44f)
        curve(33.2f, -39f, 32.6f, -35f, 32.4f, -31f)
        curve(30f, -52f, 24f, -76f, -1f, -90f)
        close()
    }
    shape(tones.dark) {
        move(12f, -84f)
        curve(24f, -72f, 28.6f, -52f, 26.6f, -33f)
        curve(25.6f, -52f, 21f, -70f, 12f, -84f)
        close()
    }
    // The head and the arched neck.
    shape(tones.base) {
        move(-22f, -20f)
        curve(-22f, -32f, -8f, -37f, -5f, -48f)
        curve(-9f, -46f, -12f, -43.6f, -15f, -40.8f)
        curve(-18f, -37.6f, -23f, -36.6f, -25.8f, -39f)
        curve(-27.4f, -40.4f, -27.6f, -42f, -26.8f, -43.4f)
        curve(-30.6f, -43.4f, -33.4f, -46.6f, -33.4f, -50.6f)
        curve(-33.4f, -54.6f, -31f, -57.6f, -28.5f, -61f)
        curve(-24f, -67f, -20.5f, -73f, -17f, -79f)
        curve(-14.6f, -83.4f, -11.5f, -86.6f, -8f, -88f)
        line(-6.5f, -101f)
        curve(-1f, -98.6f, 2.6f, -94f, 3.6f, -88.5f)
        curve(17f, -82f, 24f, -65f, 24f, -47f)
        curve(24f, -35f, 22.5f, -28f, 22f, -20f)
        close()
    }
    // The neck's shaded side.
    shape(tones.shade) {
        move(3.6f, -88.5f)
        curve(17f, -82f, 24f, -65f, 24f, -47f)
        curve(24f, -35f, 22.5f, -28f, 22f, -20f)
        line(7f, -20f)
        curve(8.5f, -32f, 15f, -43f, 13.5f, -57f)
        curve(12f, -69f, 6f, -79f, -1.5f, -84.5f)
        close()
    }
    // Light down the chest and along the nose.
    shape(tones.light) {
        move(-22f, -20f)
        curve(-22f, -32f, -8f, -37f, -5f, -48f)
        curve(-2f, -38f, -13f, -32f, -14.5f, -20f)
        close()
    }
    shape(tones.light) {
        move(-33.4f, -51.5f)
        curve(-33f, -55f, -31f, -57.6f, -28.5f, -61f)
        curve(-24f, -67f, -20.5f, -73f, -17f, -79f)
        curve(-14.8f, -83f, -12f, -86f, -9f, -87.4f)
        curve(-11.5f, -82f, -15.5f, -77f, -18f, -71.5f)
        curve(-20.8f, -65.4f, -24f, -60.6f, -27.4f, -57f)
        curve(-30f, -54.6f, -32f, -53.4f, -33.4f, -51.5f)
        close()
    }
    // The round cheek, and the bone under the eye.
    shape(tones.shade) {
        move(4f, -69f)
        curve(9.4f, -58.5f, 5.4f, -47.6f, -5f, -47.6f)
        curve(-9f, -46f, -12f, -43.6f, -15f, -40.8f)
        curve(-13.6f, -45f, -10.4f, -48.4f, -6f, -50.6f)
        curve(1.4f, -54f, 4.6f, -60f, 4f, -69f)
        close()
    }
    shape(tones.shade) {
        move(-12.5f, -66.5f)
        curve(-15f, -61f, -18.6f, -56.4f, -22.6f, -53.4f)
        curve(-20f, -59f, -16.6f, -63.4f, -12.5f, -66.5f)
        close()
    }
    // The ear.
    shape(tones.dark) {
        move(-5f, -96.4f)
        curve(-2f, -94f, -0.4f, -91f, 0f, -88.4f)
        line(-5.4f, -87f)
        close()
    }
    // The brow, the eye, the nostril and the mouth.
    shape(tones.shade) {
        move(-17.4f, -75.4f)
        curve(-14f, -80f, -8.6f, -79.6f, -5.4f, -75f)
        curve(-9f, -77f, -13.4f, -77f, -17.4f, -75.4f)
        close()
    }
    shape(tones.dark) {
        move(-15.8f, -73f)
        curve(-14f, -76.4f, -9.4f, -76.4f, -7f, -73f)
        curve(-9.2f, -70f, -13.2f, -69.8f, -15.8f, -73f)
        close()
    }
    oval(tones.gleam, -12.4f, -74f, 1f)
    shape(tones.dark) {
        move(-31f, -51.8f)
        curve(-30.6f, -54.6f, -28f, -55.8f, -26.4f, -53.8f)
        curve(-27f, -51.8f, -29.4f, -50.6f, -31f, -51.8f)
        close()
    }
    shape(tones.dark) {
        move(-27.4f, -43.8f)
        curve(-23.6f, -43.6f, -20f, -45f, -17.4f, -48f)
        curve(-18.6f, -44f, -22.6f, -42f, -26.9f, -42.4f)
        close()
    }
    turned(tones) {
        from(0f, 78f)
        line(22f, 78f)
        foot(25f, 33f)
    }
}
