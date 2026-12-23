package app.notchess.ui.art

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import app.notchess.ui.theme.PagePalette
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/*
 * The app's illustrations: flat shapes in a few tones of one colour, lit from the left.
 * A picture is laid out once for a size (every path is built then), and each frame only
 * moves its groups: cheap enough to keep whole landscapes alive while they scroll.
 */

/** The tones of a picture: a world's colour from light to deep, by day or by night. */
internal class ArtTones(
    val isNight: Boolean,
    val sky: Color,
    /** The rings around the sun or the moon, then its disc. */
    val halo: Color,
    val disc: Color,
    val cloud: Color,
    /** The land, from the horizon to the front. */
    val far: Color,
    val mid: Color,
    val near: Color,
    val front: Color,
    /** The page the picture stands on: the mist in front of it. */
    val ground: Color,
    /** Objects: gleam, lit side, face, shaded side, and what is darkest. */
    val gleam: Color,
    val light: Color,
    val base: Color,
    val shade: Color,
    val dark: Color,
    /** The one warm note: windows at night, flags, flames and their edge. */
    val warm: Color,
    val ember: Color,
) {
    companion object {
        private val Warm = Color(0xFFFFC857)
        private val Ember = Color(0xFFFF8A3D)
        private val NightInk = Color(0xFF05060F)

        /** [quiet] veils the warm notes too, for what is still closed. */
        fun of(world: WorldColors, palette: PagePalette, quiet: Boolean = false): ArtTones = if (palette.isLight) {
            val sky = sky(world, palette)
            ArtTones(
                isNight = false,
                sky = sky,
                halo = lerp(sky, Color.White, 0.45f),
                disc = Color.White,
                cloud = lerp(sky, Color.White, 0.8f),
                far = lerp(world.tint, world.face, 0.22f),
                mid = lerp(world.tint, world.face, 0.40f),
                near = lerp(world.tint, world.face, 0.62f),
                front = lerp(world.face, world.shadow, 0.15f),
                ground = palette.page,
                gleam = lerp(world.tint, Color.White, 0.6f),
                light = lerp(world.face, Color.White, 0.55f),
                base = lerp(world.face, Color.White, 0.2f),
                shade = lerp(world.face, world.shadow, 0.35f),
                dark = lerp(world.shadow, Color.Black, 0.25f),
                warm = if (quiet) lerp(Warm, palette.lockedInk, 0.7f) else Warm,
                ember = if (quiet) lerp(Ember, palette.lockedInk, 0.7f) else Ember,
            )
        } else {
            val sky = sky(world, palette)
            ArtTones(
                isNight = true,
                sky = sky,
                halo = lerp(sky, world.face, 0.18f),
                disc = lerp(world.tint, Color.White, 0.35f),
                cloud = lerp(sky, world.face, 0.22f),
                far = lerp(palette.page, world.face, 0.46f),
                mid = lerp(palette.page, world.face, 0.33f),
                near = lerp(palette.page, world.face, 0.21f),
                front = lerp(palette.page, world.face, 0.11f),
                ground = palette.page,
                gleam = lerp(world.face, Color.White, 0.72f),
                light = lerp(world.face, Color.White, 0.32f),
                base = lerp(palette.page, world.face, 0.86f),
                shade = lerp(palette.page, world.shadow, 0.82f),
                dark = lerp(lerp(palette.page, world.shadow, 0.4f), NightInk, 0.35f),
                warm = if (quiet) lerp(Warm, palette.lockedInk, 0.7f) else Warm,
                ember = if (quiet) lerp(Ember, palette.lockedInk, 0.7f) else Ember,
            )
        }

        /** The colours of a world still closed: its own, under a veil. */
        fun veiled(world: WorldColors, palette: PagePalette): WorldColors {
            val veil = 0.72f
            return WorldColors(
                face = lerp(world.face, palette.lockedInk, veil),
                shadow = lerp(world.shadow, lerp(palette.lockedInk, Color.Black, 0.25f), veil),
                tint = lerp(world.tint, palette.locked, veil),
                deep = lerp(world.deep, palette.muted, veil),
            )
        }

        /** The sky over [world], which the page's top takes too. */
        fun sky(world: WorldColors, palette: PagePalette): Color =
            if (palette.isLight) lerp(world.tint, world.face, 0.06f) else lerp(palette.page, world.face, 0.16f)
    }
}

/** How a group of shapes is moved at one moment. */
internal class ArtFrame {
    var dx = 0f
    var dy = 0f
    var turn = 0f
    var scaleX = 1f
    var scaleY = 1f
    var alpha = 1f

    fun reset() {
        dx = 0f
        dy = 0f
        turn = 0f
        scaleX = 1f
        scaleY = 1f
        alpha = 1f
    }
}

/** Sets the frame for a time from 0 to 1, the loop shared by a picture's motions. */
internal typealias ArtMotion = ArtFrame.(time: Float) -> Unit

/** A sine that comes back to its start at the end of the loop, after [cycles] turns. */
internal fun wave(time: Float, cycles: Int, phase: Float = 0f): Float = sin(2 * PI * (time * cycles + phase)).toFloat()

internal sealed interface ArtNode

private class ArtShape(val path: Path, val color: Color) : ArtNode

private class ArtGroup(
    val nodes: List<ArtNode>,
    val pivot: Offset,
    /** How far the group stays behind when the page scrolls: 0 moves with it, 1 stays still. */
    val depth: Float,
    val motion: ArtMotion?,
) : ArtNode {
    val frame = ArtFrame()
}

/** A picture laid out for a size. */
internal class Art(internal val nodes: List<ArtNode>)

/**
 * Draws [art] at [time] (0 to 1). [scrolled] is how far the page has moved it up, in
 * pixels; [sunk] how far its layers still are below their place, the far ones the most.
 */
internal fun DrawScope.drawArt(art: Art, time: Float, scrolled: Float = 0f, sunk: Float = 0f) = drawNodes(art.nodes, time, scrolled, sunk, 1f)

private fun DrawScope.drawNodes(nodes: List<ArtNode>, time: Float, scrolled: Float, sunk: Float, alpha: Float) {
    for (i in nodes.indices) {
        when (val node = nodes[i]) {
            is ArtShape -> drawPath(node.path, node.color, alpha = alpha)
            is ArtGroup -> {
                val frame = node.frame
                frame.reset()
                node.motion?.invoke(frame, time)
                val shown = alpha * frame.alpha
                if (shown <= 0.01f) continue
                withTransform({
                    translate(frame.dx, frame.dy + scrolled * node.depth + sunk * (0.4f + node.depth))
                    if (frame.turn != 0f) rotate(frame.turn, node.pivot)
                    if (frame.scaleX != 1f || frame.scaleY != 1f) scale(frame.scaleX, frame.scaleY, node.pivot)
                }) { drawNodes(node.nodes, time, scrolled, 0f, shown) }
            }
        }
    }
}

/**
 * Lays a picture out: coordinates are in units, [unit] pixels each, from the top left
 * corner; [w] by [h] units in all.
 */
internal class ArtBuilder(val unit: Float, val w: Float, val h: Float, val tones: ArtTones) {
    private var nodes = mutableListOf<ArtNode>()

    /** The middle of the width. */
    val cx = w / 2

    fun build() = Art(nodes.toList())

    /** Moves everything drawn in [content] together; [motion] works in pixels, see [u]. */
    fun group(px: Float = 0f, py: Float = 0f, depth: Float = 0f, motion: ArtMotion? = null, content: () -> Unit) {
        val outer = nodes
        nodes = mutableListOf()
        content()
        val inner = nodes
        nodes = outer
        if (inner.isNotEmpty()) nodes += ArtGroup(inner, Offset(px * unit, py * unit), depth, motion)
    }

    /** [value] units in pixels. */
    fun u(value: Float) = value * unit

    fun shape(color: Color, outline: ArtPath.() -> Unit) {
        nodes += ArtShape(ArtPath(unit).apply(outline).path, color)
    }

    fun poly(color: Color, vararg xy: Float) = shape(color) { poly(*xy) }

    fun oval(color: Color, x: Float, y: Float, rx: Float, ry: Float = rx) = shape(color) { oval(x, y, rx, ry) }

    /** A box standing on ([x], [y]), its middle, [bw] wide and [bh] tall, with rounded corners. */
    fun box(color: Color, x: Float, y: Float, bw: Float, bh: Float, round: Float = 0f) = shape(color) { box(x, y, bw, bh, round) }

    /** A picture at another scale and place, in this one: [content] draws around (0, 0). */
    fun at(x: Float, y: Float, scale: Float, content: ArtBuilder.() -> Unit) {
        val inner = ArtBuilder(unit * scale, 0f, 0f, tones).apply(content)
        if (inner.nodes.isEmpty()) return
        val dx = x * unit
        val dy = y * unit
        nodes += ArtGroup(inner.nodes, Offset.Zero, 0f) {
            this.dx = dx
            this.dy = dy
        }
    }
}

/** A path in units. */
internal class ArtPath(private val unit: Float) {
    val path = Path()

    fun move(x: Float, y: Float) = path.moveTo(x * unit, y * unit)
    fun line(x: Float, y: Float) = path.lineTo(x * unit, y * unit)
    fun curve(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) =
        path.cubicTo(x1 * unit, y1 * unit, x2 * unit, y2 * unit, x * unit, y * unit)
    fun close() = path.close()

    fun poly(vararg xy: Float) {
        move(xy[0], xy[1])
        for (i in 2 until xy.size step 2) line(xy[i], xy[i + 1])
        close()
    }

    /** A polygon with rounded corners: x, y and the corner's radius, for each point. */
    fun rounded(vararg xyr: Float) {
        val n = xyr.size / 3
        fun px(i: Int) = xyr[(i % n) * 3]
        fun py(i: Int) = xyr[(i % n) * 3 + 1]
        for (i in 0 until n) {
            val x = px(i)
            val y = py(i)
            fun towards(j: Int): Pair<Float, Float> {
                val length = hypot(px(j) - x, py(j) - y).coerceAtLeast(0.001f)
                val r = minOf(xyr[i * 3 + 2], length / 2)
                return x + (px(j) - x) * r / length to y + (py(j) - y) * r / length
            }
            val (ax, ay) = towards(i + n - 1)
            val (bx, by) = towards(i + 1)
            if (i == 0) move(ax, ay) else line(ax, ay)
            curve(ax + (x - ax) * 0.6f, ay + (y - ay) * 0.6f, bx + (x - bx) * 0.6f, by + (y - by) * 0.6f, bx, by)
        }
        close()
    }

    /** Drawn the same way round as [box], so that shapes laid over each other in one path join up. */
    fun oval(x: Float, y: Float, rx: Float, ry: Float = rx) {
        val kx = rx * ROUND
        val ky = ry * ROUND
        move(x, y - ry)
        curve(x + kx, y - ry, x + rx, y - ky, x + rx, y)
        curve(x + rx, y + ky, x + kx, y + ry, x, y + ry)
        curve(x - kx, y + ry, x - rx, y + ky, x - rx, y)
        curve(x - rx, y - ky, x - kx, y - ry, x, y - ry)
        close()
    }

    fun box(x: Float, y: Float, bw: Float, bh: Float, round: Float = 0f) {
        val left = x - bw / 2
        val right = x + bw / 2
        val top = y - bh
        if (round <= 0f) return poly(left, top, right, top, right, y, left, y)
        val r = minOf(round, bw / 2, bh / 2)
        val k = r * 0.45f
        move(left + r, top)
        line(right - r, top)
        curve(right - k, top, right, top + k, right, top + r)
        line(right, y - r)
        curve(right, y - k, right - k, y, right - r, y)
        line(left + r, y)
        curve(left + k, y, left, y - k, left, y - r)
        line(left, top + r)
        curve(left, top + k, left + k, top, left + r, top)
        close()
    }
}

/** Where the handles of a quarter of a circle go. */
private const val ROUND = 0.5523f

/**
 * A picture of its own, 100 units tall and as wide as its place: [content] lays it out,
 * in [colors] on [palette]'s page.
 */
@Composable
internal fun ArtPicture(colors: WorldColors, palette: PagePalette, modifier: Modifier = Modifier, content: ArtBuilder.() -> Unit) {
    val time = rememberArtTime()
    Spacer(
        modifier.clipToBounds().drawWithCache {
            val unit = size.height / 100f
            val art = ArtBuilder(unit, size.width / unit, 100f, ArtTones.of(colors, palette)).apply(content).build()
            onDrawBehind { drawArt(art, time.value) }
        },
    )
}

/**
 * The clock of the illustrations, from 0 to 1 over and over; read it while drawing only.
 * Its [ticks] over a loop come to 30 a second, enough for things that drift, and half the work.
 */
@Composable
internal fun rememberArtTime(ticks: Int = ART_TICKS): State<Float> {
    val time = rememberInfiniteTransition(label = "art").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(ART_LOOP_MS, easing = LinearEasing)),
        label = "time",
    )
    return remember(time, ticks) { derivedStateOf { floor(time.value * ticks) / ticks } }
}

/** One loop of every picture, and its ticks. */
private const val ART_LOOP_MS = 24_000
private const val ART_TICKS = 720
