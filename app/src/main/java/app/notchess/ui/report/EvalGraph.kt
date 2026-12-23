package app.notchess.ui.report

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.notchess.core.coach.MoveQuality
import app.notchess.core.review.KeyMoment
import app.notchess.core.review.SmoothCurve
import app.notchess.ui.art.Art
import app.notchess.ui.art.MarkTones
import app.notchess.ui.art.MoveMark
import app.notchess.ui.art.drawMoveMark
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.SideColors
import app.notchess.ui.theme.WorldColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * White's winning chances along the game ([curve]: ply to percentage), White's side rising
 * from the bottom. The key [moments] are planted on the curve with the usual mark of their
 * move, each where it hides neither the curve nor another one. It draws itself once; a tap
 * opens the move under the finger.
 */
@Composable
internal fun EvalGraph(curve: List<Pair<Int, Double>>, plies: Int, moments: List<KeyMoment>, select: (Int) -> Unit) {
    val description = tr("Evaluation graph", "Graphique d'évaluation")
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drawn.animateTo(1f, tween(DRAW_MS, easing = FastOutSlowInEasing)) }
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = description }
            .pointerInput(curve, plies, moments) {
                val plan = GraphPlan(curve, plies, moments, Size(size.width.toFloat(), size.height.toFloat()), this)
                detectTapGestures { select(plan.plyAt(it)) }
            }
            .drawWithCache {
                val plan = GraphPlan(curve, plies, moments, size, this)
                val art = plan.pins.associate { it.mark to it.mark.picture(plan.pinSize, rim = true) }
                val crest = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val haze = Stroke(15.dp.toPx(), join = StrokeJoin.Round)
                onDrawBehind {
                    // Black's sky goes just under White's land: each has its own corners.
                    val reached = size.width * drawn.value
                    if (reached < size.width) clipRect(left = reached) { drawRect(SideColors.Black) }
                    clipRect(right = reached) {
                        translate(top = 1.dp.toPx()) { drawPath(plan.sky, SideColors.Black) }
                        // White's land, over its own haze.
                        drawPath(plan.line, Haze, style = haze)
                        drawPath(plan.land, SideColors.White)
                    }
                    level()
                    clipRect(right = reached) {
                        translate(top = 2.dp.toPx()) { drawPath(plan.line, CrestShade, style = crest) }
                        drawPath(plan.line, Crest, style = crest)
                    }
                    for (pin in plan.pins) {
                        val shown = ((drawn.value * (1f + POP) - pin.point.x / size.width) / POP).coerceIn(0f, 1f)
                        drawPin(pin, art.getValue(pin.mark), plan.pinSize, shown)
                    }
                }
            },
    )
}

private const val DRAW_MS = 1_100

/** The share of the drawing a mark takes to come out, once the curve has reached it. */
private const val POP = 0.3f

/** The height of the wavering that says nothing of the game, in dp. */
private const val WAVERING = 5f

/** How much the turns are eased, in steps of the curve. */
private const val EASE = 2.2f

private val Crest = WorldColors.of(1).face
private val CrestShade = lerp(Crest, SideColors.Black, 0.55f)
private val Haze = lerp(SideColors.Black, SideColors.White, 0.2f)

/** The height of a level game: a row of small beads. */
private fun DrawScope.level() {
    val gap = 9.dp.toPx()
    val count = (size.width / gap).toInt()
    val start = (size.width - gap * (count - 1)) / 2
    for (i in 0 until count) drawCircle(SideColors.Even.copy(alpha = 0.7f), 1.2.dp.toPx(), Offset(start + i * gap, size.height / 2))
}

/** A mark and its tapered foot, which grow out of their point of the curve. */
private fun DrawScope.drawPin(pin: Pin, art: Art, side: Float, shown: Float) {
    if (shown <= 0f) return
    val tones = MarkTones(pin.mark.face, rim = true)
    val medal = pin.medal
    if (medal != null) {
        val center = lerp(pin.point, medal, shown)
        val foot = center - pin.point
        val length = foot.getDistance()
        if (length > 1f) {
            val across = Offset(-foot.y, foot.x) / length
            fun taper(edge: Float) = Path().apply {
                val tip = across * (0.6.dp.toPx() + edge)
                val base = across * (side * 0.2f + edge)
                for ((k, corner) in listOf(pin.point + tip, center + base, center - base, pin.point - tip).withIndex()) {
                    if (k == 0) moveTo(corner.x, corner.y) else lineTo(corner.x, corner.y)
                }
                close()
            }
            drawPath(taper(1.6.dp.toPx()), Color.White)
            drawPath(taper(0f), tones.shade)
        }
    }
    // Its place on the curve.
    drawCircle(Color.White, 4.6.dp.toPx() * shown, pin.point)
    drawCircle(tones.face, 3.dp.toPx() * shown, pin.point)
    if (medal != null) drawMoveMark(art, lerp(pin.point, medal, shown), side, shown)
}

/** A key moment on the graph: its [point] of the curve, and where its [medal] stands, null when there is no room left. */
internal class Pin(val ply: Int, val mark: MoveMark, val point: Offset, val medal: Offset?)

/** Where everything stands on a graph of [size]. */
internal class GraphPlan(curve: List<Pair<Int, Double>>, private val plies: Int, moments: List<KeyMoment>, private val size: Size, density: Density) {
    val line: Path
    val land: Path
    val sky: Path
    val pinSize: Float
    val pins: List<Pin>
    private val smooth: SmoothCurve
    private val last: Float
    private val unit = density.density

    init {
        // A won game still leaves the curve in sight, and the last move its mark.
        val inset = 5f * unit
        last = size.width - 14f * unit
        fun x(ply: Int) = (ply + 1f) / plies * last
        fun y(win: Double) = inset + (size.height - 2 * inset) * (1f - win.toFloat() / 100f)
        // Level before the first move.
        val points = listOf(-1 to 50.0) + curve.filter { it.first >= 0 }.distinctBy { it.first }.sortedBy { it.first }
        val xs = FloatArray(points.size) { x(points[it].first) }
        val ys = FloatArray(points.size) { y(points[it].second) }
        val marked = moments.map { it.ply }.toSet()
        val shape = SmoothCurve.shape(xs, ys, WAVERING * unit, kept = points.indices.filter { points[it].first in marked }.toSet())
        // Past the last move, the curve goes on level to the edge.
        smooth = rounded(SmoothCurve(shape.map { xs[it] }.toFloatArray() + size.width, shape.map { ys[it] }.toFloatArray() + ys.last()))
        line = Path().apply { follow() }
        land = Path().apply { follow(); close(size.height + 8f * unit) }
        sky = Path().apply { follow(); close(-8f * unit) }
        val known = moments.filter { m -> points.any { it.first == m.ply } }
        pinSize = (if (known.size <= 6) 28f else 23f) * unit
        pins = place(known, ::x)
    }

    /** [curve] with its sharp turns eased, as a pen would draw them. */
    private fun rounded(curve: SmoothCurve): SmoothCurve {
        val step = 1.5f * unit
        val count = (size.width / step).toInt().coerceAtLeast(2)
        val reach = 6
        val weights = FloatArray(2 * reach + 1) { exp(-(it - reach) * (it - reach) / (2f * EASE * EASE)) }
        val total = weights.sum()
        val xs = FloatArray(count + 1) { size.width * it / count }
        val ys = FloatArray(count + 1) { i ->
            // The two ends stay where they are: the turn is eased as if it went on straight.
            var sum = 0f
            for (k in -reach..reach) {
                val at = i + k
                val y = when {
                    at < 0 -> 2 * curve.ys.first() - curve.at(-size.width * at / count)
                    at > count -> 2 * curve.ys.last() - curve.at(size.width * (2 * count - at) / count)
                    else -> curve.at(size.width * at / count)
                }
                sum += y * weights[k + reach]
            }
            (sum / total).coerceIn(5f * unit, size.height - 5f * unit)
        }
        return SmoothCurve(xs, ys)
    }

    private fun Path.close(edge: Float) {
        lineTo(size.width, edge)
        lineTo(0f, edge)
        close()
    }

    private fun Path.follow() {
        val xs = smooth.xs
        val ys = smooth.ys
        moveTo(xs[0], ys[0])
        for (i in 0 until xs.size - 1) {
            val third = (xs[i + 1] - xs[i]) / 3
            cubicTo(xs[i] + third, ys[i] + smooth.slopes[i] * third, xs[i + 1] - third, ys[i + 1] - smooth.slopes[i + 1] * third, xs[i + 1], ys[i + 1])
        }
    }

    /** The moments that count most choose their place first. */
    private fun place(moments: List<KeyMoment>, x: (Int) -> Float): List<Pin> {
        val points = moments.associateWith { Offset(x(it.ply), smooth.at(x(it.ply))) }
        val placed = mutableListOf<Pin>()
        for (moment in moments.sortedWith(compareBy({ rank(it.quality) }, { -abs(it.swing ?: 0.0) }))) {
            val point = points.getValue(moment)
            val others = points.values.filter { it != point }
            placed += Pin(moment.ply, MoveMark.of(moment.quality), point, room(point, others, placed))
        }
        return placed.sortedBy { it.point.x }
    }

    private fun rank(quality: MoveQuality) = when (quality) {
        MoveQuality.BRILLIANT -> 0
        MoveQuality.BLUNDER -> 1
        MoveQuality.GREAT -> 2
        else -> 3
    }

    /** The best place for a medal around [point]: straight above or below it if nothing is hidden there. */
    private fun room(point: Offset, others: List<Offset>, placed: List<Pin>): Offset? {
        val radius = pinSize * 0.47f
        val margin = radius + 2f * unit
        var best: Offset? = null
        var bestCost = Float.MAX_VALUE
        for (reach in listOf(0f, 7f, 15f, 25f, 38f, 54f)) for (lean in listOf(0f, 20f, -20f, 40f, -40f, 60f, -60f, 80f, -80f)) for (up in listOf(-1f, 1f)) {
            val far = radius + (8f + reach) * unit
            val angle = lean * PI.toFloat() / 180f
            val spot = point + Offset(sin(angle) * far, up * cos(angle) * far)
            if (spot.x < margin || spot.x > size.width - margin || spot.y < margin || spot.y > size.height - margin) continue
            if (placed.any { it.medal != null && (it.medal - spot).getDistance() < 2 * radius + unit }) continue
            var cost = reach + abs(lean) * 0.25f
            // What it would hide: the curve, the points of the others, their feet.
            cost += 60f * hidden(radius, curveDistance(spot, radius))
            for (other in others) cost += 40f * hidden(radius + 4f * unit, (other - spot).getDistance())
            for (pin in placed) if (pin.medal != null) {
                cost += 40f * hidden(radius, distanceToFoot(spot, pin.point, pin.medal))
                cost += 40f * hidden(radius, distanceToFoot(pin.medal, point, spot))
                if (cross(point, spot, pin.point, pin.medal)) cost += 45f
            }
            if (cost < bestCost) {
                bestCost = cost
                best = spot
            }
        }
        return best
    }

    private fun hidden(within: Float, distance: Float) = if (distance >= within) 0f else 0.4f + 0.6f * (1f - distance / within)

    private fun curveDistance(spot: Offset, radius: Float): Float {
        var least = Float.MAX_VALUE
        val steps = 24
        for (i in 0..steps) {
            val x = (spot.x - radius + 2 * radius * i / steps).coerceIn(0f, size.width)
            least = minOf(least, (Offset(x, smooth.at(x)) - spot).getDistance())
        }
        return least
    }

    private fun cross(a: Offset, b: Offset, c: Offset, d: Offset): Boolean {
        fun side(p: Offset, q: Offset, r: Offset) = (q.x - p.x) * (r.y - p.y) - (q.y - p.y) * (r.x - p.x)
        return side(a, b, c) * side(a, b, d) < 0f && side(c, d, a) * side(c, d, b) < 0f
    }

    private fun distanceToFoot(spot: Offset, from: Offset, to: Offset): Float {
        val foot = to - from
        val along = (((spot - from).x * foot.x + (spot - from).y * foot.y) / foot.getDistanceSquared()).coerceIn(0f, 1f)
        return (from + foot * along - spot).getDistance()
    }

    /** The move under a tap at [offset]: the one of the mark touched, or the one at this moment of the game. */
    fun plyAt(offset: Offset): Int {
        val touched = pins.filter { it.medal != null }.minByOrNull { (it.medal!! - offset).getDistance() }
        if (touched != null && (touched.medal!! - offset).getDistance() <= pinSize * 0.6f) return touched.ply
        return ((offset.x / last * plies).roundToInt() - 1).coerceIn(0, plies - 1)
    }
}
