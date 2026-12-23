package app.notchess.ui.art

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * The world champions, each by an emblem of how they played: no portraits, one image of
 * the idea their chapter tells. 100 units square, on the sky of a card.
 */

/** The world whose colours champion [number]'s emblem takes. */
internal fun championWorld(number: Int): Int = ChampionWorlds[(number - 1).mod(ChampionWorlds.size)]

private val ChampionWorlds = listOf(1, 2, 7, 5, 8, 3, 6, 4, 1, 7, 2, 8, 5, 2, 5, 4, 6, 1, 3)

/** The emblem of champion [number], from 1 for the first. */
internal fun ArtBuilder.championEmblem(number: Int) = when (number) {
    1 -> stackedAdvantages()
    2 -> fighter()
    3 -> clearGem()
    4 -> burningAttack()
    5 -> blackboard()
    6 -> laboratory()
    7 -> lyre()
    8 -> magicHat()
    9 -> fortress()
    10 -> compassRose()
    11 -> oneAgainstAll()
    12 -> constrictor()
    13 -> lightning()
    14 -> berlinWall()
    15 -> tiger()
    16 -> tippedScales()
    17 -> stillWater()
    18 -> youngKing()
    else -> cup()
}

private fun ArtBuilder.moon(y: Float = 50f, r: Float = 40f) {
    oval(lerp(tones.sky, tones.halo, 0.6f), cx, y, r)
    oval(tones.halo, cx, y, r * 0.8f)
}

private fun ArtBuilder.floor(y: Float = 86f) = hills(tones.mid, y, 2.4f, 1.2f, 0.4f)

private fun ArtBuilder.gold(piece: ArtPiece, x: Float, y: Float, size: Float, sway: Float = 2.5f) =
    group(x, y, motion = { t -> turn = sway * wave(t, 4) }) { at(x, y, size / 100f) { piece(piece, GoldTones) } }

/** Steinitz: small advantages piled up, one block after another. */
private fun ArtBuilder.stackedAdvantages() {
    moon()
    floor()
    val blocks = listOf(Triple(50f, 91f, 66f), Triple(47f, 77f, 52f), Triple(52f, 63f, 40f))
    for ((i, block) in blocks.withIndex()) {
        val (x, y, wide) = block
        group(motion = { t -> dy = -u(1.4f) * (i + 1) * (0.5f + 0.5f * wave(t, 4)) }) {
            box(tones.shade, x, y, wide, 13f, 3f)
            box(tones.base, x, y - 2f, wide, 11f, 3f)
            box(tones.light, x - wide * 0.14f, y - 9.4f, wide * 0.6f, 2.4f, 1.2f)
        }
    }
    group(motion = { t -> dy = -u(5.6f) * (0.5f + 0.5f * wave(t, 4)) }) { gold(ArtPiece.PAWN, 51f, 52f, 46f, 0f) }
}

/** Lasker: the fighter who defended like no one else. */
private fun ArtBuilder.fighter() {
    moon()
    group(50f, 54f, motion = { t -> turn = 1.6f * wave(t, 4) }) { at(-3f, -1f, 1.06f) { swords() } }
    fun shield(color: Color, k: Float) = shape(color) {
        move(50f, 57f - 28f * k)
        curve(60f, 57f - 21f * k, 50f + 18f * k, 57f - 21f * k, 50f + 25f * k, 57f - 21f * k)
        curve(50f + 27f * k, 57f + 6f * k, 50f + 16f * k, 57f + 24f * k, 50f, 57f + 33f * k)
        curve(50f - 16f * k, 57f + 24f * k, 50f - 27f * k, 57f + 6f * k, 50f - 25f * k, 57f - 21f * k)
        curve(50f - 18f * k, 57f - 21f * k, 40f, 57f - 21f * k, 50f, 57f - 28f * k)
        close()
    }
    shield(GoldTones.shade, 1.06f)
    shield(GoldTones.base, 0.97f)
    shield(tones.shade, 0.8f)
    group(motion = { _ -> dx = -u(1.2f) }) { shield(tones.base, 0.74f) }
    at(50f, 76f, 0.38f) { piece(ArtPiece.KING, GoldTones) }
}

/** Capablanca: crystal clear. */
private fun ArtBuilder.clearGem() {
    moon()
    group(50f, 54f, motion = { t -> dy = u(1.6f) * wave(t, 4) }) {
        val top = 30f
        val girdle = 46f
        val tip = 90f
        poly(tones.base, 30f, top, 70f, top, 88f, girdle, 50f, tip, 12f, girdle)
        poly(tones.light, 30f, top, 38f, girdle, 12f, girdle)
        poly(tones.gleam, 30f, top, 50f, top, 38f, girdle)
        poly(tones.light, 50f, top, 62f, girdle, 38f, girdle)
        poly(tones.gleam, 50f, top, 70f, top, 62f, girdle)
        poly(tones.shade, 70f, top, 88f, girdle, 62f, girdle)
        poly(tones.light, 12f, girdle, 38f, girdle, 50f, tip)
        poly(tones.gleam, 38f, girdle, 62f, girdle, 50f, tip)
        poly(tones.shade, 62f, girdle, 88f, girdle, 50f, tip)
    }
    glints(50f, 50f, 40f, 34f, 7, 31, tones.warm, 4.6f)
    gold(ArtPiece.PAWN, 50f, 28f, 26f, 0f)
}

/** Alekhine: the attack on fire. */
private fun ArtBuilder.burningAttack() {
    moon()
    floor(90f)
    fun fire(color: Color, k: Float, cycles: Int, phase: Float) = group(50f, 94f, motion = { t -> scaleY = 1f + 0.05f * wave(t, cycles, phase); turn = 1.6f * wave(t, cycles / 2, phase) }) {
        shape(color) {
            move(50f, 94f)
            curve(50f - 46f * k, 94f, 50f - 44f * k, 94f - 42f * k, 50f - 28f * k, 94f - 60f * k)
            curve(50f - 27f * k, 94f - 46f * k, 50f - 21f * k, 94f - 44f * k, 50f - 17f * k, 94f - 50f * k)
            curve(50f - 11f * k, 94f - 62f * k, 50f - 12f * k, 94f - 78f * k, 50f + 3f * k, 94f - 90f * k)
            curve(50f + 2f * k, 94f - 74f * k, 50f + 18f * k, 94f - 66f * k, 50f + 21f * k, 94f - 50f * k)
            curve(50f + 25f * k, 94f - 52f * k, 50f + 27f * k, 94f - 58f * k, 50f + 27f * k, 94f - 64f * k)
            curve(50f + 44f * k, 94f - 44f * k, 50f + 46f * k, 94f, 50f, 94f)
            close()
        }
    }
    fire(tones.ember, 1f, 16, 0f)
    fire(tones.warm, 0.8f, 20, 0.3f)
    at(51f, 93f, 0.62f) { piece(ArtPiece.KNIGHT, PieceTones(tones.light, tones.base, tones.shade, tones.dark, tones.dark)) }
}

/** Euwe: the teacher of mathematics. */
private fun ArtBuilder.blackboard() {
    moon()
    floor(92f)
    poly(GoldTones.dark, 22f, 97f, 27f, 97f, 40f, 24f, 35f, 24f)
    poly(GoldTones.dark, 78f, 97f, 73f, 97f, 60f, 24f, 65f, 24f)
    box(GoldTones.shade, 50f, 78f, 84f, 58f, 4f)
    box(GoldTones.base, 50f, 76f, 84f, 56f, 4f)
    box(tones.dark, 50f, 72f, 76f, 48f, 2f)
    // A right-angled triangle and its circle, a chessboard corner, a sum.
    fun chalk(x0: Float, y0: Float, x1: Float, y1: Float) {
        val length = hypot(x1 - x0, y1 - y0)
        val nx = -(y1 - y0) / length * 0.9f
        val ny = (x1 - x0) / length * 0.9f
        poly(tones.gleam, x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny)
    }
    ring(tones.light, 33f, 48f, 15f, 16.6f)
    chalk(33f, 32.4f, 20f, 57f)
    chalk(20f, 57f, 46f, 57f)
    chalk(46f, 57f, 33f, 32.4f)
    for (i in 0 until 3) for (j in 0 until 3) if ((i + j) % 2 == 0) box(tones.gleam, 62f + i * 7f, 41f + j * 7f, 7f, 7f)
    for ((y, wide) in listOf(63f to 24f, 68f to 16f)) box(tones.light, 57f + wide / 2, y, wide, 2f, 1f)
    // The chalk writes on.
    group(motion = { t -> dx = u(8f) * wave(t, 6); dy = u(1.6f) * wave(t, 24) }) { poly(Color.White, 70f, 66f, 76f, 59f, 79f, 61.6f, 73f, 68.6f) }
    gold(ArtPiece.PAWN, 24f, 98f, 34f)
}

/** Botvinnik: chess as a science. */
private fun ArtBuilder.laboratory() {
    moon()
    floor(92f)
    fun flask(color: Color, k: Float) = shape(color) {
        move(50f - 9f * k, 18f)
        line(50f + 9f * k, 18f)
        line(50f + 9f * k, 44f)
        line(50f + 34f * k, 86f)
        curve(50f + 38f * k, 93f, 50f + 33f * k, 96f, 50f + 28f * k, 96f)
        line(50f - 28f * k, 96f)
        curve(50f - 33f * k, 96f, 50f - 38f * k, 93f, 50f - 34f * k, 86f)
        line(50f - 9f * k, 44f)
        close()
    }
    flask(tones.shade, 1.08f)
    flask(tones.gleam, 0.94f)
    // What boils in it.
    shape(tones.base) {
        move(31f, 67f)
        curve(40f, 63f, 48f, 71f, 57f, 67f)
        curve(62f, 65f, 66f, 66f, 69f, 67f)
        line(81.4f, 87f)
        curve(83f, 91f, 80f, 93.6f, 76f, 93.6f)
        line(24f, 93.6f)
        curve(20f, 93.6f, 17f, 91f, 18.6f, 87f)
        close()
    }
    box(tones.shade, 50f, 20f, 26f, 7f, 3.5f)
    for ((x, phase, r) in listOf(Triple(40f, 0f, 3.4f), Triple(56f, 0.37f, 2.6f), Triple(49f, 0.7f, 2f), Triple(62f, 0.55f, 1.8f))) {
        group(motion = { t ->
            val p = (t * 7f + phase) % 1f
            dy = -u(44f) * p
            alpha = if (p > 0.85f) (1f - p) / 0.15f else 1f
        }) { oval(tones.light, x, 88f, r) }
    }
    gold(ArtPiece.KING, 50f, 91f, 46f, 0f)
    poly(Color.White.copy(alpha = 0.75f), 40f, 46f, 44f, 46f, 27f, 78f, 23f, 78f)
}

/** Smyslov: harmony; he sang as he played. */
private fun ArtBuilder.lyre() {
    moon()
    for (i in 0 until 5) {
        val x = 38f + i * 6f
        group(x, 50f, motion = { t -> dx = u(0.5f) * wave(t, 90 + i * 14) * (0.5f + 0.5f * wave(t, 6, i * 0.17f)) }) { box(tones.shade, x, 76f, 1.5f, 50f) }
    }
    for (side in listOf(-1f, 1f)) {
        val lit = if (side < 0) GoldTones.base else GoldTones.shade
        shape(lit) {
            move(50f, 88f)
            curve(50f + side * 34f, 86f, 50f + side * 38f, 62f, 50f + side * 27f, 46f)
            curve(50f + side * 19f, 34f, 50f + side * 22f, 22f, 50f + side * 36f, 18f)
            curve(50f + side * 28f, 10f, 50f + side * 11f, 18f, 50f + side * 15f, 38f)
            curve(50f + side * 18f, 54f, 50f + side * 27f, 68f, 50f, 76f)
            close()
        }
        oval(lit, 50f + side * 34f, 20f, 5f)
    }
    box(GoldTones.shade, 50f, 34f, 50f, 7f, 3.5f)
    box(GoldTones.light, 48f, 31.6f, 44f, 3f, 1.5f)
    box(GoldTones.base, 50f, 95f, 34f, 12f, 4f)
    box(GoldTones.shade, 50f, 95f, 34f, 4f, 2f)
    for ((x, phase) in listOf(16f to 0f, 82f to 0.5f)) group(motion = { t ->
        val p = (t * 5f + phase) % 1f
        dy = -u(20f) * p
        dx = u(3f) * wave(p, 2)
        alpha = sin(PI * p).toFloat()
    }) {
        oval(tones.base, x, 58f, 4.6f, 3.6f)
        box(tones.base, x + 3.8f, 58f, 1.8f, 18f)
        poly(tones.base, x + 2.9f, 40f, x + 11f, 45f, x + 11f, 49f, x + 2.9f, 45f)
    }
}

/** Tal: the magician from Riga. */
private fun ArtBuilder.magicHat() {
    moon()
    glints(50f, 32f, 38f, 24f, 9, 44, tones.warm, 5f)
    // A knight comes out of the hat.
    group(motion = { t -> dy = u(5f) - u(9f) * (0.5f + 0.5f * wave(t, 3)) }) { at(51f, 78f, 0.62f) { piece(ArtPiece.KNIGHT, GoldTones) } }
    oval(tones.dark, 50f, 62f, 38f, 8.4f)
    shape(tones.shade) {
        move(26f, 66f)
        curve(27f, 76f, 28f, 84f, 29f, 91f)
        curve(38f, 97f, 62f, 97f, 71f, 91f)
        curve(72f, 84f, 73f, 76f, 74f, 66f)
        close()
    }
    shape(tones.base) {
        move(26f, 66f)
        curve(27f, 76f, 28f, 84f, 29f, 91f)
        curve(34f, 94f, 42f, 95.4f, 50f, 95.4f)
        line(50f, 66f)
        close()
    }
    shape(tones.ember) {
        move(26f, 69f)
        curve(36f, 75f, 64f, 75f, 74f, 69f)
        line(73f, 77f)
        curve(64f, 83f, 36f, 83f, 27f, 77f)
        close()
    }
    // The brim in front.
    shape(tones.base) {
        move(12f, 62f)
        curve(12f, 73f, 88f, 73f, 88f, 62f)
        curve(80f, 69f, 20f, 69f, 12f, 62f)
        close()
    }
    group(84f, 40f, motion = { t -> turn = 24f + 9f * wave(t, 6) }) {
        box(tones.dark, 84f, 60f, 4.4f, 40f, 1.6f)
        box(Color.White, 84f, 27f, 4.4f, 8f, 1.6f)
    }
}

/** Petrosian: nothing gets in. */
private fun ArtBuilder.fortress() {
    moon()
    floor(90f)
    gold(ArtPiece.KING, 50f, 62f, 46f)
    tower(20f, 94f, 22f, 56f)
    tower(80f, 94f, 22f, 56f)
    wall(50f, 94f, 46f, 36f)
    battlements(50f, 58f, 46f, 4, 7f)
    // The gate, and its lock.
    shape(tones.dark) {
        move(37f, 94f)
        line(37f, 78f)
        curve(37f, 62f, 63f, 62f, 63f, 78f)
        line(63f, 94f)
        close()
    }
    ring(GoldTones.shade, 50f, 77f, 4f, 6.6f)
    box(GoldTones.shade, 50f, 91.4f, 17f, 13.4f, 3f)
    box(GoldTones.base, 49.4f, 90f, 15.6f, 12f, 3f)
    oval(GoldTones.dark, 50f, 82.6f, 2.2f)
    box(GoldTones.dark, 50f, 88f, 1.8f, 5f, 0.8f)
}

/** Spassky: at home in every direction. */
private fun ArtBuilder.compassRose() {
    oval(tones.shade, 50f, 53f, 42f)
    oval(tones.base, 49.4f, 51f, 41f)
    oval(tones.gleam, 50f, 52f, 34f)
    ring(tones.light, 50f, 52f, 27f, 28.6f)
    fun point(turns: Float, long: Float, wide: Float, lit: Color, shaded: Color) = group(50f, 52f, motion = { _ -> turn = turns }) {
        poly(lit, 50f, 52f - long, 50f, 52f, 50f - wide, 52f - wide)
        poly(shaded, 50f, 52f - long, 50f, 52f, 50f + wide, 52f - wide)
    }
    for (i in 0 until 4) point(45f + 90f * i, 21f, 5f, tones.light, tones.base)
    for (i in 0 until 4) point(90f * i, 31f, 7f, tones.base, tones.shade)
    // The needle turns to each side in turn.
    group(50f, 52f, motion = { t ->
        val step = t * 8f
        val still = step.toInt()
        turn = 135f * (still + springing(((step - still) * 2.4f).coerceAtMost(1f)))
    }) {
        poly(GoldTones.base, 50f, 24f, 50f, 52f, 43.6f, 52f)
        poly(GoldTones.shade, 50f, 24f, 50f, 52f, 56.4f, 52f)
        poly(tones.shade, 50f, 80f, 50f, 52f, 43.6f, 52f)
        poly(tones.dark, 50f, 80f, 50f, 52f, 56.4f, 52f)
    }
    oval(GoldTones.dark, 50f, 52f, 5f)
    oval(GoldTones.light, 49.4f, 51.4f, 3.4f)
}

/** Fischer: one man against a school. */
private fun ArtBuilder.oneAgainstAll() {
    moon(44f)
    floor(88f)
    val dark = PieceTones(tones.light, tones.base, tones.shade, tones.dark, tones.dark)
    for ((i, x) in listOf(58f, 76f, 94f).withIndex()) at(x, 66f, 0.4f) { piece(if (i == 1) ArtPiece.QUEEN else ArtPiece.ROOK, dark) }
    for (x in listOf(52f, 69f, 86f)) at(x, 82f, 0.42f) { piece(ArtPiece.PAWN, dark) }
    oval(tones.dark, 25f, 94f, 20f, 3.4f)
    gold(ArtPiece.KING, 25f, 95f, 76f)
}

/** Karpov: a quiet squeeze. */
private fun ArtBuilder.constrictor() {
    moon()
    floor(92f)
    val back = 66f
    // The coils behind the tower, the tower, then the coils in front.
    for (i in 0 until 3) box(tones.dark, 50f, back + i * 13f, 50f, 9f, 4.5f)
    at(50f, 95f, 0.84f) { piece(ArtPiece.ROOK, GoldTones) }
    group(50f, 72f, motion = { t -> scaleX = 1f - 0.035f * (0.5f + 0.5f * wave(t, 5)) }) {
        for (i in 0 until 3) {
            val y = 56f + i * 13f
            fun coil(color: Color, thick: Float) = shape(color) {
                move(27f, y)
                curve(30f, y + 14f, 70f, y + 15f, 74f, y + 4f)
                curve(78f, y + 3f, 80f, y + 6f, 78.6f, y + 4f + thick * 0.8f)
                curve(73f, y + 15f + thick, 26f, y + 15f + thick, 21f, y + 2f + thick * 0.5f)
                curve(19f, y - 1f, 23f, y - 4f, 27f, y)
                close()
            }
            coil(tones.shade, 11f)
            coil(tones.base, 7f)
            for (x in listOf(35f, 48f, 61f)) oval(tones.light, x, y + 14.6f - abs(x - 49f) * 0.13f, 3f, 1.8f)
        }
    }
    // Its head rests at the top.
    group(74f, 50f, motion = { t -> turn = 3f * wave(t, 3); dy = u(1f) * wave(t, 5) }) {
        shape(tones.shade) {
            move(80f, 62f)
            curve(92f, 52f, 88f, 34f, 72f, 32f)
            curve(60f, 30f, 52f, 36f, 52f, 41f)
            curve(56f, 46f, 66f, 46f, 72f, 46f)
            curve(77f, 48f, 76f, 54f, 71f, 58f)
            close()
        }
        shape(tones.base) {
            move(76f, 60f)
            curve(88f, 51f, 85f, 36f, 72f, 33.6f)
            curve(61f, 32f, 53f, 36f, 52f, 40f)
            curve(60f, 43f, 70f, 41f, 76f, 44f)
            curve(81f, 48f, 78f, 55f, 72f, 58.6f)
            close()
        }
        oval(tones.gleam, 65f, 36.6f, 2.8f)
        oval(tones.dark, 64.4f, 36.8f, 1.4f)
        group(52f, 41f, motion = { t -> scaleX = if (wave(t, 11) > 0.5f) 1f else 0.1f }) { poly(tones.ember, 53f, 40f, 44f, 38.6f, 46.4f, 41f, 43.6f, 43.4f, 53f, 42.2f) }
    }
}

/** Kasparov: the initiative strikes. */
private fun ArtBuilder.lightning() {
    moon(48f)
    group(motion = { t -> dx = u(2.6f) * wave(t, 2) }) { puff(46f, 34f, 74f, tones.shade) }
    group(motion = { t -> dx = -u(2f) * wave(t, 2, 0.2f) }) { puff(58f, 38f, 56f, tones.base) }
    group(50f, 38f, motion = { t ->
        val p = (t * 6f) % 1f
        scaleX = 1f + 0.12f * (if (p < 0.12f) 1f else 0f)
        alpha = if (p in 0.05f..0.08f) 0.35f else 1f
    }) {
        poly(GoldTones.shade, 58f, 32f, 34f, 66f, 49f, 66f, 40f, 98f, 72f, 56f, 55f, 56f, 68f, 32f)
        poly(GoldTones.base, 55f, 32f, 31f, 64f, 47f, 64f, 38f, 95f, 66f, 55f, 51f, 55f, 64f, 32f)
        poly(GoldTones.gleam, 55f, 34f, 36f, 60.6f, 40f, 60.6f, 59f, 34f)
    }
    for ((x, y) in listOf(20f to 78f, 80f to 74f, 74f to 90f)) sparkle(tones.warm, x, y, 5f)
}

/** Kramnik: the Berlin Wall. */
private fun ArtBuilder.berlinWall() {
    moon(44f)
    gold(ArtPiece.KING, 50f, 66f, 58f)
    val brick = listOf(tones.base, tones.shade, lerp(tones.base, tones.light, 0.35f), tones.base, lerp(tones.base, tones.shade, 0.5f))
    box(tones.dark, 50f, 100f, 100f, 46f)
    for (row in 0 until 4) {
        val y = 65f + row * 11.4f
        for (i in -1..4) {
            val x = 13f + i * 25f + if (row % 2 == 0) 0f else 12.5f
            box(brick[(row * 3 + i + 5) % brick.size], x, y, 23f, 9.6f, 1.6f)
            box(tones.light.copy(alpha = 0.6f), x - 3f, y - 7.6f, 13f, 1.4f, 0.7f)
        }
    }
    box(tones.shade, 50f, 56.6f, 104f, 5f)
    box(tones.light, 50f, 53f, 104f, 2f)
}

/** Anand: the Tiger of Madras. */
private fun ArtBuilder.tiger() {
    val y = 54f
    group(50f, y, motion = { t -> turn = 1.8f * wave(t, 3) }) {
        for (side in listOf(-1f, 1f)) {
            oval(tones.shade, 50f + side * 27f, y - 27f, 12f)
            oval(tones.gleam, 50f + side * 27f, y - 26f, 6.6f)
        }
        shape(tones.shade) {
            move(50f, 20f)
            curve(76f, 20f, 90f, 38f, 88f, 60f)
            curve(86f, 80f, 68f, 92f, 50f, 92f)
            close()
        }
        shape(tones.base) {
            move(50f, 20f)
            curve(24f, 20f, 10f, 38f, 12f, 60f)
            curve(14f, 80f, 32f, 92f, 50f, 92f)
            curve(66f, 92f, 82f, 80f, 83f, 60f)
            curve(84f, 38f, 72f, 21f, 50f, 20f)
            close()
        }
        // The stripes.
        val ink = tones.dark
        poly(ink, 46f, 21f, 54f, 21f, 50f, 40f)
        for (side in listOf(-1f, 1f)) {
            fun px(d: Float) = 50f + side * d
            poly(ink, px(12f), 22f, px(18f), 24.4f, px(10f), 37f)
            poly(ink, px(37.6f), 49f, px(37.6f), 56f, px(23f), 55f)
            poly(ink, px(37f), 62f, px(34.6f), 70f, px(22f), 63.6f)
            // Cheeks, eyes.
            oval(tones.gleam, px(10f), 74f, 13f, 10.6f)
            shape(Color.White) {
                move(px(8.4f), 54f)
                curve(px(12f), 45f, px(22f), 44f, px(25f), 49f)
                curve(px(22f), 56f, px(13f), 58f, px(8.4f), 54f)
                close()
            }
            group(px(17f), 51f, motion = { t -> scaleY = if ((t * 5f + 0.5f) % 1f < 0.025f) 0.15f else 1f }) {
                oval(GoldTones.base, px(16.4f), 50.8f, 4.6f)
                oval(ink, px(16.4f), 50.8f, 2.2f, 3.6f)
            }
            for (k in 0..1) poly(ink, px(15f + k * 4f), 73f + k * 4f, px(17f + k * 4f), 73.4f + k * 4f, px(16f + k * 4f), 75f + k * 4f)
        }
        oval(tones.gleam, 50f, 84f, 10f, 7f)
        shape(tones.ember) {
            move(42.6f, 64f)
            curve(46f, 61.6f, 54f, 61.6f, 57.4f, 64f)
            curve(56f, 69f, 52f, 72f, 50f, 72.4f)
            curve(48f, 72f, 44f, 69f, 42.6f, 64f)
            close()
        }
        box(ink, 50f, 78f, 1.6f, 6f)
        shape(ink) {
            move(41f, 79f)
            curve(44f, 83.6f, 49f, 82f, 50f, 77f)
            curve(51f, 82f, 56f, 83.6f, 59f, 79f)
            curve(57f, 86f, 51f, 85.6f, 50f, 81.6f)
            curve(49f, 85.6f, 43f, 86f, 41f, 79f)
            close()
        }
    }
}

/** Carlsen: an equal position, tipped by one pawn. */
private fun ArtBuilder.tippedScales() {
    moon()
    fun tilt(t: Float) = 8f + 3.4f * wave(t, 4)
    box(tones.shade, 50f, 95f, 44f, 8f, 4f)
    box(tones.base, 49f, 92.4f, 40f, 5.4f, 2.7f)
    poly(tones.base, 47f, 88f, 48f, 26f, 50f, 26f, 50f, 88f)
    poly(tones.shade, 50f, 88f, 50f, 26f, 52f, 26f, 53f, 88f)
    group(50f, 27f, motion = { t -> turn = tilt(t) }) {
        box(tones.shade, 50f, 29.4f, 68f, 5.4f, 2.7f)
        box(tones.base, 50f, 27.8f, 68f, 3f, 1.5f)
    }
    oval(GoldTones.shade, 50f, 27f, 6.4f)
    oval(GoldTones.base, 49.2f, 26.2f, 4.8f)
    for (side in listOf(-1f, 1f)) {
        val x = 50f + side * 31f
        group(motion = { t -> val a = tilt(t) * PI.toFloat() / 180f; dy = u(31f) * side * sin(a); dx = -u(31f) * side * (1f - cos(a)) }) {
            poly(tones.shade, x - 0.7f, 28f, x + 0.7f, 28f, x + 14.4f, 60f, x + 12.8f, 60f, x, 30f, x - 12.8f, 60f, x - 14.4f, 60f)
            if (side > 0) at(x, 60.5f, 0.27f) { piece(ArtPiece.PAWN, GoldTones) }
            shape(tones.base) {
                move(x - 16f, 59f)
                line(x + 16f, 59f)
                curve(x + 14f, 71f, x - 14f, 71f, x - 16f, 59f)
                close()
            }
            shape(tones.shade) {
                move(x + 3f, 59f)
                line(x + 16f, 59f)
                curve(x + 14f, 68f, x + 6f, 68.6f, x - 1f, 68f)
                close()
            }
        }
    }
}

/** Ding: calm and depth, a lotus on still water. */
private fun ArtBuilder.stillWater() {
    moon(42f, 38f)
    box(tones.mid, 50f, 101f, 101f, 33f)
    for ((i, r) in listOf(20f, 30f, 41f).withIndex()) group(50f, 76f, motion = { t ->
        val p = (t * 4f + i / 3f) % 1f
        scaleX = 0.5f + 0.7f * p
        scaleY = scaleX
        alpha = 1f - p
    }) {
        shape(tones.halo) {
            oval(50f, 76f, r, r * 0.2f)
        }
        oval(tones.mid, 50f, 76f, r - 2.4f, r * 0.2f - 1.2f)
    }
    oval(tones.near, 50f, 78f, 33f, 6f)
    fun petal(turns: Float, long: Float, wide: Float, lit: Color, shaded: Color) = group(50f, 77f, motion = { t -> turn = turns * (1f + 0.05f * wave(t, 3)) }) {
        shape(lit) {
            move(50f, 77f)
            curve(50f - wide, 77f - long * 0.35f, 50f - wide * 0.7f, 77f - long * 0.75f, 50f, 77f - long)
            curve(50f + wide * 0.7f, 77f - long * 0.75f, 50f + wide, 77f - long * 0.35f, 50f, 77f)
            close()
        }
        shape(shaded) {
            move(50f, 77f)
            line(50f, 77f - long)
            curve(50f + wide * 0.7f, 77f - long * 0.75f, 50f + wide, 77f - long * 0.35f, 50f, 77f)
            close()
        }
    }
    for (side in listOf(-1f, 1f)) petal(side * 66f, 38f, 12f, tones.base, tones.shade)
    for (side in listOf(-1f, 1f)) petal(side * 40f, 45f, 14f, tones.light, tones.base)
    gold(ArtPiece.PAWN, 50f, 74f, 52f, 0f)
    for (side in listOf(-1f, 1f)) petal(side * 21f, 33f, 13f, tones.gleam, tones.light)
    petal(0f, 24f, 12f, Color.White, tones.gleam)
}

/** Gukesh: a pawn already crowned. */
private fun ArtBuilder.youngKing() {
    group(50f, 50f, motion = { t -> turn = 360f * t }) { rays(50f, 50f, 12f, 72f, 12, listOf(lerp(tones.sky, tones.mid, 0.5f))) }
    oval(tones.halo, 50f, 52f, 34f)
    floor(90f)
    gold(ArtPiece.PAWN, 50f, 95f, 78f, 0f)
    group(motion = { t -> dy = -u(2.4f) * (0.5f + 0.5f * wave(t, 6)) }) {
        poly(tones.shade, 35f, 34f, 31f, 12f, 42f, 21f, 50f, 6f, 58f, 21f, 69f, 12f, 65f, 34f)
        poly(tones.base, 35f, 34f, 31f, 12f, 42f, 21f, 50f, 6f, 50f, 34f)
        box(tones.dark, 50f, 37f, 32f, 6.4f, 2.4f)
        box(tones.base, 50f, 35.4f, 32f, 5f, 2.4f)
        for ((x, y) in listOf(31f to 11f, 50f to 5.4f, 69f to 11f)) oval(tones.warm, x, y, 3.2f)
        oval(tones.ember, 50f, 33f, 2.4f)
    }
}

/** Sindarov: the World Cup, then the crown. */
private fun ArtBuilder.cup() {
    group(50f, 46f, motion = { t -> turn = -360f * t }) { rays(50f, 46f, 12f, 72f, 14, listOf(lerp(tones.sky, tones.mid, 0.45f))) }
    oval(tones.halo, 50f, 46f, 35f)
    box(tones.shade, 50f, 97f, 44f, 13f, 3f)
    box(tones.base, 49f, 95f, 40f, 10f, 3f)
    for (side in listOf(-1f, 1f)) shape(if (side < 0) GoldTones.base else GoldTones.shade) {
        move(50f + side * 22f, 26f)
        curve(50f + side * 46f, 22f, 50f + side * 42f, 54f, 50f + side * 14f, 58f)
        line(50f + side * 15f, 52f)
        curve(50f + side * 34f, 48f, 50f + side * 37f, 30f, 50f + side * 22f, 32f)
        close()
    }
    box(GoldTones.shade, 50f, 85f, 9f, 22f)
    box(GoldTones.shade, 50f, 86f, 28f, 6f, 3f)
    fun bowl(color: Color, left: Float, right: Float) = shape(color) {
        move(50f - left, 19f)
        line(50f + right, 19f)
        curve(50f + right, 50f, 50f + right * 0.6f, 66f, 50f, 68f)
        curve(50f - left * 0.6f, 66f, 50f - left, 50f, 50f - left, 19f)
        close()
    }
    bowl(GoldTones.shade, 25f, 25f)
    bowl(GoldTones.base, 25f, 17f)
    bowl(GoldTones.light, 21f, -11f)
    box(GoldTones.shade, 50f, 23f, 56f, 7f, 3.5f)
    box(GoldTones.gleam, 48f, 20.4f, 50f, 3f, 1.5f)
    star(tones.shade, 50.6f, 42f, 5.6f, 12.6f)
    star(tones.base, 50f, 41f, 5.4f, 12f)
    glints(50f, 40f, 40f, 30f, 7, 61, tones.warm, 4.4f)
}
