package app.notchess.core.review

import kotlin.math.abs
import kotlin.math.sign

/**
 * A smooth curve through every point ([xs] going up), which never goes past them: a rise
 * stays a rise, and a top stays as high as its point (monotone cubic interpolation).
 */
class SmoothCurve(val xs: FloatArray, val ys: FloatArray) {
    /** The slope at each point; flat at the tops and at the bottoms. */
    val slopes: FloatArray

    init {
        require(xs.size == ys.size && xs.size >= 2) { "a curve needs two points" }
        val n = xs.size
        val steps = FloatArray(n - 1) { (ys[it + 1] - ys[it]) / (xs[it + 1] - xs[it]) }
        slopes = FloatArray(n) { i ->
            when {
                i == 0 -> steps.first()
                i == n - 1 -> steps.last()
                sign(steps[i - 1]) != sign(steps[i]) -> 0f
                else -> {
                    // The harmonic mean of both sides, weighted by their lengths, never overshoots.
                    val before = xs[i] - xs[i - 1]
                    val after = xs[i + 1] - xs[i]
                    val a = 2 * after + before
                    val b = after + 2 * before
                    if (abs(steps[i]) < TINY || abs(steps[i - 1]) < TINY) 0f else (a + b) / (a / steps[i - 1] + b / steps[i])
                }
            }
        }
    }

    /** The height of the curve at [x]. */
    fun at(x: Float): Float {
        if (x <= xs.first()) return ys.first()
        if (x >= xs.last()) return ys.last()
        val found = xs.binarySearch(x)
        val i = if (found >= 0) return ys[found] else -found - 2
        val h = xs[i + 1] - xs[i]
        val t = (x - xs[i]) / h
        val u = 1 - t
        return ys[i] * u * u * (1 + 2 * t) + slopes[i] * h * t * u * u + ys[i + 1] * t * t * (3 - 2 * t) - slopes[i + 1] * h * t * t * u
    }

    companion object {
        private const val TINY = 1e-6f

        /**
         * The points of [xs] and [ys] that give the curve its shape: the small wavering, up
         * to [tolerance] high, is left out. The first, the last and the points at [kept] stay.
         */
        fun shape(xs: FloatArray, ys: FloatArray, tolerance: Float, kept: Set<Int> = emptySet()): List<Int> {
            val stay = sortedSetOf(0, xs.size - 1)
            stay += kept.filter { it in xs.indices }
            val spans = ArrayDeque(stay.zipWithNext())
            while (spans.isNotEmpty()) {
                val (from, to) = spans.removeLast()
                val farthest = (from + 1 until to).maxByOrNull { away(xs, ys, from, to, it) } ?: continue
                if (away(xs, ys, from, to, farthest) <= tolerance) continue
                stay += farthest
                spans += from to farthest
                spans += farthest to to
            }
            return stay.toList()
        }

        /** How far point [i] is from the straight way between [from] and [to]. */
        private fun away(xs: FloatArray, ys: FloatArray, from: Int, to: Int, i: Int): Float =
            abs(ys[i] - (ys[from] + (ys[to] - ys[from]) * (xs[i] - xs[from]) / (xs[to] - xs[from])))
    }
}
