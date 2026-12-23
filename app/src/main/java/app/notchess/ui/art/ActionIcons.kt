package app.notchess.ui.art

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * What a button, an option or a row does, as a small picture: the same hand as the tabs'
 * icons, two tones and an edge below, with gold for what matters. They are 100 units
 * square and rest at time 1; each has a short move of its own.
 */

/** A picture of an action or of a thing, in the colours of world [world]. */
enum class ActionIcon(internal val world: Int, internal val draw: ArtBuilder.(ActionLook) -> Unit) {
    // The tools of a board.
    OPTIONS(1, { sliders(it.gold) }),
    HINT(1, { bulb(it.gold, it.lit) }),
    SOLUTION(4, { eye() }),
    PREVIOUS(1, { chevron(-1f) }),
    NEXT(1, { chevron(1f) }),
    REPORT(1, { rise(it.gold) }),
    RESTART(3, { roundArrow() }),
    UNDO(2, { backArrow() }),
    FLIP(1, { turnOver(it.gold) }),
    ANALYSIS(1, { magnifier(it.gold) }),
    KEY_MOMENT(5, { goldStar(it.gold) }),
    PLAY(1, { triangle() }),
    PAUSE(1, { pauseBars() }),
    WHY(4, { question() }),

    // The end of a game.
    RESIGN(2, { whiteFlag(it.gold) }),
    AGREE(1, { scales(it.gold) }),
    VICTORY(1, { cup(it.gold) }),
    CLOSE(1, { cross() }),
    ABORT(2, { cross() }),

    // The way on.
    CONTINUE(1, { arrow(1f) }),
    CHECK(8, { tick(tones.base, tones.dark) }),
    TARGET(2, { target(it.gold, if (it.white) tones.shade else tones.base) }),
    JOURNEY(8, { world() }),
    REVIEW(3, { comingBack(it.gold) }),
    SWORDS(1, { swords(it.gold) }),
    BOARD(1, { smallBoard(it.gold, if (it.white) tones.shade else tones.base) }),
    CROWN(4, { crown(it.gold) }),
    LOCK(1, { padlock(it.gold) }),
    CALENDAR(2, { calendar(it.gold) }),
    STREAK(5, { fire(it.gold) }),

    // The app.
    SETTINGS(4, { gear(50f, 50f, 46f, 8, 1, tones.base, it.gold.base) }),
    BELL(1, { bell(50f, 4f, 94f) }),
    DOWNLOAD(1, { tray(it.gold, sheet = false) }),
    IMPORT(8, { tray(it.gold, sheet = true) }),
    GLOBE(7, { if (it.white) meridians() else globe(50f, 50f, 41f) }),
    SYSTEM(1, { phone(it.gold) }),
    LIGHT(5, { daySun(it.gold) }),
    DARK(4, { nightMoon(it.gold) }),
    SOUND(6, { horn(it.gold) }),
    COORDINATES(7, { labelledSquare(it.gold) }),
    PREMOVE(1, { queued(it.gold) }),
    LANGUAGE(3, { speech(it.gold) }),
    ABOUT(1, { info(it.gold) }),
    WARNING(5, { caution() }),
    ROCKET(1, { at(50f, 40f, 1f) { rocket(0f, 0f, 74f) } }),

    // How fast a game goes, and against whom.
    BULLET(2, { bullet(it.gold) }),
    BLITZ(5, { lightning(it.gold) }),
    RAPID(3, { stopwatchEmblem() }),
    CLASSICAL(8, { hourglassEmblem() }),
    NO_CLOCK(1, { endless(it.gold) }),
    FRIEND(2, { twoPawns(it.gold) }),
    ENGINE(4, { engineEmblem() }),
    LOSS(1, { shower(it.gold) }),

    // A step down, a step up.
    LESS(1, { step(more = false) }),
    MORE(1, { step(more = true) }),
}

/** What a picture takes besides its world's tones: its gold, whether its light is on, and whether it is all [white], on a button. */
internal class ActionLook(val gold: PieceTones, val lit: Boolean, val white: Boolean = false)

/**
 * Draws [icon]. It rests until [plays] goes up, which plays its move once; with [moves], it
 * also plays it when it first shows. [on] is the colour of the button it stands on, null
 * for a page or a card: on a coloured button it turns white. [lit] is for what is on (a
 * hint shown), and an icon not [enabled] pales.
 */
@Composable
fun ActionPicture(
    icon: ActionIcon,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    lit: Boolean = false,
    plays: Int = 0,
    moves: Boolean = false,
    on: Color? = null,
) {
    val time = remember(icon) { Animatable(if (moves) 0f else 1f) }
    var played by remember(icon) { mutableIntStateOf(plays) }
    LaunchedEffect(icon, plays) {
        if (plays != played) time.snapTo(0f)
        played = plays
        if (time.value < 1f) time.animateTo(1f, tween(ACTION_MS, easing = LinearEasing))
    }
    val night = !Arcade.isLight
    val (tones, look) = remember(icon, enabled, lit, on, night) {
        val world = WorldColors.of(icon.world)
        when {
            on != null -> buttonTones(on) to ActionLook(buttonGold(on), lit, white = true)
            enabled -> ArtTones.of(world, PagePalette.LIGHT).let { if (night) it.brighter() else it } to ActionLook(GoldTones, lit)
            else -> ArtTones.of(ArtTones.veiled(world, PagePalette.LIGHT), PagePalette.LIGHT, quiet = true) to ActionLook(VeiledGold, false)
        }
    }
    Spacer(
        modifier
            .then(if (enabled) Modifier else Modifier.alpha(0.5f))
            .drawWithCache {
                val art = ArtBuilder(size.minDimension / 100f, 100f, 100f, tones).apply { icon.draw(this, look) }.build()
                onDrawBehind { drawArt(art, time.value) }
            },
    )
}

private const val ACTION_MS = 800

/** The picture of this icon at rest, [side] pixels wide, for a picture made outside of the screens. */
internal fun ActionIcon.art(side: Float, night: Boolean): Art {
    val tones = ArtTones.of(WorldColors.of(world), PagePalette.LIGHT).let { if (night) it.brighter() else it }
    return ArtBuilder(side / 100f, 100f, 100f, tones).also { draw(it, ActionLook(GoldTones, lit = false)) }.build()
}

/** The same tones, for a dark page. */
private fun ArtTones.brighter() = ArtTones(
    isNight, sky, halo, disc, cloud, far, mid, near, front, ground,
    gleam = gleam,
    light = light,
    base = lerp(base, light, 0.35f),
    shade = lerp(shade, base, 0.55f),
    dark = dark,
    warm = warm,
    ember = ember,
)

/** White on a button of colour [face], its shaded side a breath of that colour. */
private fun buttonTones(face: Color): ArtTones {
    val tint = lerp(face, Color.White, 0.74f)
    val edge = lerp(face, Color.Black, 0.55f)
    return ArtTones(
        isNight = false,
        sky = face, halo = lerp(face, Color.White, 0.4f), disc = Color.White, cloud = tint,
        far = tint, mid = tint, near = tint, front = tint, ground = face,
        gleam = Color.White, light = Color.White, base = Color.White, shade = tint, dark = edge,
        warm = GoldTones.base, ember = GoldTones.shade,
    )
}

private fun buttonGold(face: Color) = PieceTones(
    gleam = Color.White,
    light = GoldTones.gleam,
    base = GoldTones.light,
    shade = GoldTones.base,
    dark = lerp(face, Color.Black, 0.55f),
)

// --- Arrows and signs --------------------------------------------------------------------

/** There and back, once, between [from] and [to]. */
private fun nudge(t: Float, from: Float = 0f, to: Float = 0.7f): Float = sin(PI * part(t, from, to)).toFloat()

/** The same [outline] twice: its edge, below, then its face. */
private fun ArtBuilder.raised(face: Color, edge: Color, drop: Float = 6f, outline: ArtPath.() -> Unit) {
    group(motion = { _ -> dy = u(drop) }) { shape(edge, outline) }
    shape(face, outline)
}

/** A globe by its lines, all white: for a button. */
private fun ArtBuilder.meridians() {
    oval(tones.dark, 50f, 54f, 44f)
    oval(tones.gleam, 50f, 49f, 44f)
    for (rx in listOf(40f, 20f)) {
        shape(tones.sky) { oval(50f, 49f, rx, 40f) }
        shape(tones.gleam) { oval(50f, 49f, rx - 7f, if (rx > 30f) 33f else 40f) }
    }
    box(tones.sky, 50f, 90f, 7f, 82f)
    for (y in listOf(49f, 30f, 68f)) box(tones.sky, 50f, y + 3.5f, if (y == 49f) 80f else 68f, 7f)
}

/** A warning sign: something went wrong. */
private fun ArtBuilder.caution() = group(50f, 90f, motion = { t -> turn = 7f * sin(4 * PI * part(t, 0f, 0.8f)).toFloat() * (1f - part(t, 0f, 0.8f)) }) {
    raised(GoldTones.base, GoldTones.dark) { rounded(50f, 0f, 14f, 103f, 91f, 14f, -3f, 91f, 14f) }
    shape(GoldTones.shade) { rounded(50f, 0f, 14f, 103f, 91f, 14f, 50f, 91f, 0f) }
    shape(GoldTones.dark) {
        rounded(41f, 32f, 7f, 59f, 32f, 7f, 55.5f, 62f, 4f, 44.5f, 62f, 4f)
        oval(50f, 74f, 7f)
    }
}

/** A minus or a plus. */
private fun ArtBuilder.step(more: Boolean) {
    for ((dy, color) in listOf(6f to tones.dark, 0f to tones.base)) {
        box(color, 50f, 58f + dy, 78f, 22f, 9f)
        if (more) box(color, 50f, 86f + dy, 22f, 78f, 9f)
    }
    box(tones.light, 50f, 45.5f, 60f, 4f, 2f)
    if (more) box(tones.base, 50f, 58f, 22f, 22f)
}

/** A thick chevron towards the right (1) or the left (-1). */
private fun ArtBuilder.chevron(side: Float) = group(motion = { t -> dx = u(12f) * side * nudge(t) }) {
    fun x(v: Float) = 50f + side * (v - 50f)
    raised(tones.base, tones.dark) { rounded(x(25f), 23f, 8f, x(41f), 6f, 8f, x(83f), 47f, 9f, x(41f), 88f, 8f, x(25f), 71f, 8f, x(48f), 47f, 5f) }
    shape(tones.shade) { rounded(x(48f), 47f, 0f, x(79.5f), 47f, 0f, x(41f), 88f, 8f, x(25f), 71f, 8f) }
    shape(tones.gleam) { rounded(x(40f), 14f, 3f, x(66f), 40f, 3f, x(62f), 43f, 3f, x(36f), 18f, 3f) }
}

/** An arrow towards the right (1) or the left (-1): the way on. */
private fun ArtBuilder.arrow(side: Float) = group(motion = { t -> dx = u(12f) * side * nudge(t) }) {
    fun x(v: Float) = 50f + side * (v - 50f)
    raised(tones.base, tones.dark) {
        rounded(x(6f), 36f, 8f, x(48f), 36f, 0f, x(48f), 10f, 7f, x(96f), 47f, 9f, x(48f), 84f, 7f, x(48f), 58f, 0f, x(6f), 58f, 8f)
    }
    shape(tones.shade) { rounded(x(6f), 47f, 0f, x(92f), 47f, 0f, x(48f), 84f, 7f, x(48f), 58f, 0f, x(6f), 58f, 8f) }
}

/** An arrow around ([x], [y]), from [from] over [sweep] degrees, its head at the end. */
private fun ArtPath.around(x: Float, y: Float, r: Float, thick: Float, from: Float, sweep: Float) {
    val inner = r - thick / 2
    val outer = r + thick / 2
    fun px(k: Float, degrees: Float) = x + k * cos(degrees * PI / 180).toFloat()
    fun py(k: Float, degrees: Float) = y + k * sin(degrees * PI / 180).toFloat()
    val steps = 40
    val way = if (sweep < 0) -1f else 1f
    move(px(inner, from), py(inner, from))
    curve(px(inner, from - way * 11f), py(inner, from - way * 11f), px(outer, from - way * 9f), py(outer, from - way * 9f), px(outer, from), py(outer, from))
    for (i in 1..steps) line(px(outer, from + sweep * i / steps), py(outer, from + sweep * i / steps))
    val end = from + sweep
    line(px(outer + thick * 0.7f, end), py(outer + thick * 0.7f, end))
    line(px(r, end + way * 46f), py(r, end + way * 46f))
    line(px(inner - thick * 0.7f, end), py(inner - thick * 0.7f, end))
    for (i in steps downTo 0) line(px(inner, from + sweep * i / steps), py(inner, from + sweep * i / steps))
    close()
}

/** An arrow all the way round: start again. */
private fun ArtBuilder.roundArrow() {
    fun turned(content: () -> Unit) = group(50f, 49f, motion = { t -> turn = 360f * slowing(part(t, 0f, 0.95f)) }, content = content)
    group(motion = { _ -> dy = u(6f) }) { turned { shape(tones.dark) { around(50f, 49f, 34f, 17f, -20f, 270f) } } }
    turned {
        shape(tones.base) { around(50f, 49f, 34f, 17f, -20f, 270f) }
        shape(tones.shade) {
            for (i in 0..24) {
                val a = (-20f + 150f * i / 24) * PI / 180
                val px = 50f + 42.5f * cos(a).toFloat()
                val py = 49f + 42.5f * sin(a).toFloat()
                if (i == 0) move(px, py) else line(px, py)
            }
            for (i in 24 downTo 0) {
                val a = (-20f + 150f * i / 24) * PI / 180
                line(50f + 32f * cos(a).toFloat(), 49f + 32f * sin(a).toFloat())
            }
            close()
        }
    }
}

/** An arrow turning back: a move taken back. */
private fun ArtBuilder.backArrow() = group(motion = { t -> dx = -u(12f) * nudge(t) }) {
    fun ArtPath.outline() {
        rounded(3f, 32f, 7f, 40f, 3f, 7f, 40f, 22f, 0f, 60f, 22f, 0f, 60f, 42f, 0f, 40f, 42f, 0f, 40f, 61f, 7f)
        move(56f, 22f)
        curve(82f, 22f, 96f, 36f, 96f, 56f)
        curve(96f, 76f, 82f, 90f, 60f, 90f)
        line(42f, 90f)
        curve(29f, 90f, 29f, 70f, 42f, 70f)
        line(60f, 70f)
        curve(70f, 70f, 76f, 65f, 76f, 56f)
        curve(76f, 47f, 70f, 42f, 56f, 42f)
        close()
    }
    raised(tones.base, tones.dark, 5f) { outline() }
    shape(tones.shade) {
        move(96f, 56f)
        curve(96f, 76f, 82f, 90f, 60f, 90f)
        line(42f, 90f)
        curve(33f, 90f, 31f, 80f, 34f, 78f)
        line(60f, 78f)
        curve(76f, 78f, 86f, 70f, 87f, 56f)
        close()
    }
}

/** Two arrows passing each other: the board turned over. */
private fun ArtBuilder.turnOver(gold: PieceTones) {
    fun one(x: Float, up: Float, face: Color, shaded: Color, edge: Color) = group(motion = { t -> dy = -u(14f) * up * nudge(t) }) {
        fun y(v: Float) = 48f + up * (v - 48f)
        raised(face, edge, 5f) {
            rounded(x - 10f, y(88f), 6f, x - 10f, y(44f), 0f, x - 23f, y(44f), 6f, x, y(6f), 8f, x + 23f, y(44f), 6f, x + 10f, y(44f), 0f, x + 10f, y(88f), 6f)
        }
        shape(shaded) { rounded(x, y(88f), 0f, x, y(6f), 0f, x + 23f, y(44f), 6f, x + 10f, y(44f), 0f, x + 10f, y(88f), 6f) }
    }
    one(26f, 1f, tones.base, tones.shade, tones.dark)
    one(74f, -1f, gold.base, gold.shade, gold.dark)
}

/** Two bars crossed: close, or call off. */
private fun ArtBuilder.cross() = group(50f, 48f, motion = { t -> turn = 90f * slowing(part(t, 0f, 0.8f)) - 90f }) {
    fun bars(dy: Float, first: Color, second: Color) {
        group(50f, 47f, motion = { _ -> turn = 45f; this.dy = u(dy) }) { box(second, 50f, 97f, 21f, 100f, 9f) }
        group(50f, 47f, motion = { _ -> turn = -45f; this.dy = u(dy) }) { box(first, 50f, 97f, 21f, 100f, 9f) }
    }
    bars(6f, tones.dark, tones.dark)
    bars(0f, tones.base, tones.shade)
}

/** Play. */
private fun ArtBuilder.triangle() = group(50f, 50f, motion = { t -> scaleX = 1f + 0.14f * nudge(t); scaleY = scaleX }) {
    raised(tones.base, tones.dark) { rounded(20f, 5f, 11f, 93f, 47f, 12f, 20f, 89f, 11f) }
    shape(tones.shade) { rounded(20f, 47f, 0f, 88f, 47f, 0f, 20f, 89f, 11f) }
}

private fun ArtBuilder.pauseBars() {
    for (x in listOf(30f, 70f)) {
        box(tones.dark, x, 95f, 25f, 82f, 8f)
        box(tones.base, x, 89f, 25f, 82f, 8f)
        box(tones.shade, x + 7f, 89f, 11f, 82f, 5f)
    }
}

/** A question asked: why not this move? */
private fun ArtBuilder.question() = group(30f, 96f, motion = { t -> turn = -9f * nudge(t, 0f, 0.4f) + 5f * nudge(t, 0.4f, 0.8f) }) {
    raised(tones.base, tones.dark, 5f) {
        rounded(5f, 5f, 21f, 95f, 5f, 21f, 95f, 73f, 21f, 50f, 73f, 0f, 27f, 93f, 4f, 28f, 73f, 0f, 5f, 73f, 21f)
    }
    shape(Color.White) {
        move(33f, 31f)
        curve(33f, 7f, 68f, 8f, 68f, 30f)
        curve(68f, 42f, 56f, 42f, 56f, 51f)
        line(44f, 51f)
        curve(44f, 37f, 55f, 38f, 55f, 30f)
        curve(55f, 22f, 45f, 22f, 44f, 31f)
        close()
        oval(50f, 61f, 6.6f)
    }
}

// --- The tools of a board ----------------------------------------------------------------

/** Three sliders, their knobs in gold: the options. */
private fun ArtBuilder.sliders(gold: PieceTones) {
    for ((i, row) in listOf(66f to 20f, 30f to 50f, 60f to 80f).withIndex()) {
        val (x, y) = row
        box(tones.dark, 50f, y + 11f, 94f, 14f, 7f)
        box(tones.base, 50f, y + 7f, 94f, 14f, 7f)
        box(tones.gleam, 50f, y - 1f, 78f, 3f, 1.5f)
        val reach = (if (i == 1) 40f else -36f)
        group(motion = { t -> dx = u(reach) * nudge(t, 0.06f * i, 0.8f + 0.06f * i) }) {
            oval(gold.dark, x, y + 5f, 16f)
            oval(gold.shade, x, y + 1f, 16f)
            oval(gold.base, x - 1f, y - 0.4f, 13.6f)
            oval(gold.gleam, x - 4.5f, y - 5f, 4.6f)
        }
    }
}

/** A light bulb: the hint. Its rays come out once it is [lit]. */
private fun ArtBuilder.bulb(gold: PieceTones, lit: Boolean) {
    if (lit) group(50f, 40f, motion = { t ->
        val p = springing(part(t, 0.15f, 0.6f)).coerceAtLeast(0.01f)
        scaleX = 0.7f + 0.3f * p
        scaleY = scaleX
        alpha = part(t, 0.1f, 0.3f)
    }) {
        for (i in 0 until 7) {
            val a = -PI + i * PI / 6
            group(50f, 40f, motion = { _ -> turn = (a * 180 / PI).toFloat() + 90f }) { box(gold.shade, 50f, 3f, 7f, 14f, 3.5f) }
        }
    }
    val s = if (lit) 0.82f else 1f
    group(50f, 96f, motion = { t -> scaleX = s; scaleY = s; turn = 8f * sin(4 * PI * part(t, 0f, 0.7f)).toFloat() * (1f - part(t, 0f, 0.7f)) }) {
        fun glass(color: Color, k: Float, left: Float = k) = shape(color) {
            move(50f - 15f * left, 72f)
            curve(50f - 16f * left, 58f, 50f - 33f * left, 55f, 50f - 33f * left, 35f)
            curve(50f - 33f * left, 15f, 50f - 18f * left, 3f, 50f, 3f)
            curve(50f + 18f * k, 3f, 50f + 33f * k, 15f, 50f + 33f * k, 35f)
            curve(50f + 33f * k, 55f, 50f + 16f * k, 58f, 50f + 15f * k, 72f)
            close()
        }
        glass(gold.shade, 1f)
        glass(gold.base, 0.62f, 1f)
        shape(gold.gleam) {
            move(27f, 37f)
            curve(27f, 22f, 36f, 13f, 48f, 11f)
            curve(50f, 11f, 50f, 17f, 48f, 17f)
            curve(39f, 19f, 34f, 26f, 34f, 37f)
            curve(34f, 41f, 27f, 41f, 27f, 37f)
            close()
        }
        // The filament.
        shape(gold.dark) { rounded(40f, 72f, 0f, 36f, 47f, 2f, 45f, 55f, 2f, 50f, 45f, 2f, 55f, 55f, 2f, 64f, 47f, 2f, 60f, 72f, 0f, 55f, 72f, 0f, 58f, 58f, 1f, 54f, 63f, 1f, 50f, 54f, 1f, 46f, 63f, 1f, 42f, 58f, 1f, 45f, 72f, 0f) }
        // The screw.
        box(tones.dark, 50f, 99f, 18f, 8f, 4f)
        box(tones.shade, 50f, 94f, 33f, 11f, 4f)
        box(tones.base, 50f, 84f, 36f, 12f, 4f)
        box(tones.light, 43f, 78f, 16f, 3.4f, 1.7f)
    }
}

/** An eye: the solution. It blinks. */
private fun ArtBuilder.eye() = group(50f, 51f, motion = { t -> scaleY = 1f - 0.9f * nudge(t, 0.05f, 0.45f) }) {
    fun lids(color: Color, k: Float, dy: Float) = shape(color) {
        move(50f - 48f * k, 50f + dy)
        curve(50f - 28f * k, 50f - 34f * k + dy, 50f - 14f * k, 50f - 37f * k + dy, 50f, 50f - 37f * k + dy)
        curve(50f + 14f * k, 50f - 37f * k + dy, 50f + 28f * k, 50f - 34f * k + dy, 50f + 48f * k, 50f + dy)
        curve(50f + 28f * k, 50f + 34f * k + dy, 50f + 14f * k, 50f + 37f * k + dy, 50f, 50f + 37f * k + dy)
        curve(50f - 14f * k, 50f + 37f * k + dy, 50f - 28f * k, 50f + 34f * k + dy, 50f - 48f * k, 50f + dy)
        close()
    }
    lids(tones.dark, 1f, 5f)
    lids(tones.base, 1f, 0f)
    lids(Color.White, 0.8f, 3f)
    oval(tones.dark, 50f, 52f, 25f)
    oval(tones.shade, 50f, 51f, 23f)
    oval(tones.base, 49f, 48.6f, 19f)
    oval(tones.dark, 50f, 51f, 10.6f)
    oval(Color.White, 42f, 42.6f, 6f)
}

/** Bars going up under a gold arrow: how the game went. */
private fun ArtBuilder.rise(gold: PieceTones) {
    for ((i, high) in listOf(26f, 38f, 54f).withIndex()) {
        val x = 18f + 32f * i
        group(x, 97f, motion = { t -> scaleY = springing(part(t, 0.1f * i, 0.1f * i + 0.45f)).coerceAtLeast(0.02f) }) {
            box(tones.dark, x + 1f, 98f, 26f, high, 6f)
            box(tones.shade, x, 95f, 25f, high, 6f)
            box(tones.base, x - 4f, 95f, 17f, high, 6f)
        }
    }
    group(motion = { t -> dx = -u(9f) * (1f - slowing(part(t, 0.2f, 0.8f))); dy = u(7f) * (1f - slowing(part(t, 0.2f, 0.8f))) }) {
        fun way(color: Color, dy: Float) = shape(color) {
            rounded(3f, 52f + dy, 4f, 36f, 26f + dy, 4f, 52f, 36f + dy, 4f, 70f, 19f + dy, 0f, 59f, 8f + dy, 4f, 96f, 1f + dy, 5f, 91f, 38f + dy, 4f, 80f, 28f + dy, 0f, 54f, 52f + dy, 5f, 37f, 41f + dy, 4f, 9f, 63f + dy, 4f)
        }
        way(gold.dark, 4f)
        way(gold.base, 0f)
    }
}

/** A magnifying glass over a pawn: the analysis. */
private fun ArtBuilder.magnifier(gold: PieceTones) = group(motion = { t ->
    dx = u(9f) * sin(2 * PI * part(t, 0f, 0.8f)).toFloat()
    dy = u(6f) * sin(4 * PI * part(t, 0f, 0.8f)).toFloat() * 0.5f
}) {
    group(68f, 68f, motion = { _ -> turn = -45f }) {
        box(gold.dark, 68f, 108f, 19f, 40f, 8f)
        box(gold.base, 66.6f, 107f, 15f, 39f, 7f)
        box(gold.shade, 71f, 107f, 6f, 39f, 3f)
        box(tones.dark, 68f, 76f, 12f, 10f)
    }
    oval(tones.dark, 41f, 44f, 39f)
    oval(tones.base, 40f, 41f, 39f)
    oval(tones.sky, 40f, 41f, 29f)
    oval(Color.White, 40f, 41f, 26.4f)
    at(40f, 62f, 0.44f) { piece(ArtPiece.PAWN, PieceTones(tones)) }
    shape(tones.gleam) {
        move(17f, 38f)
        curve(18f, 26f, 26f, 18f, 37f, 17f)
        curve(39f, 17f, 39f, 21f, 37f, 22f)
        curve(28f, 24f, 23f, 30f, 22f, 39f)
        curve(21f, 41f, 17f, 41f, 17f, 38f)
        close()
    }
}

/** A gold star: the moments that decided the game. */
private fun ArtBuilder.goldStar(gold: PieceTones) = group(50f, 52f, motion = { t -> turn = 144f * slowing(part(t, 0f, 0.9f)) - 144f }) {
    fun points(k: Float) = FloatArray(30).also { xyr ->
        for (i in 0 until 10) {
            val r = (if (i % 2 == 0) 49f else 24f) * k
            val a = PI * i / 5 - PI / 2
            xyr[i * 3] = 50f + r * cos(a).toFloat()
            xyr[i * 3 + 1] = 51f + r * sin(a).toFloat()
            xyr[i * 3 + 2] = if (i % 2 == 0) 9f * k else 3f * k
        }
    }
    raised(gold.base, gold.dark, 5f) { rounded(*points(1f)) }
    val star = points(1f)
    // The right side of each point, in the shade.
    for (i in 0 until 10 step 2) {
        val next = (i + 1) % 10
        poly(gold.shade, 50f, 51f, 50f + (star[i * 3] - 50f) * 0.93f, 51f + (star[i * 3 + 1] - 51f) * 0.93f, star[next * 3], star[next * 3 + 1])
    }
    shape(gold.light) { rounded(*points(0.36f)) }
}
