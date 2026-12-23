package app.notchess.core.review

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SmoothCurveTest {
    @Test
    fun goesThroughEveryPoint() {
        val curve = SmoothCurve(floatArrayOf(0f, 1f, 2f, 5f), floatArrayOf(50f, 60f, 12f, 80f))
        for (i in curve.xs.indices) assertEquals(curve.ys[i], curve.at(curve.xs[i]), 0.001f)
        assertEquals(50f, curve.at(-3f))
        assertEquals(80f, curve.at(9f))
    }

    @Test
    fun neverShowsAnAdvantageThatWasNotThere() {
        val random = Random(4)
        repeat(300) {
            val n = random.nextInt(2, 60)
            var x = 0f
            val xs = FloatArray(n) { x += random.nextInt(1, 4); x }
            val ys = FloatArray(n) { if (random.nextInt(4) == 0) 100f else random.nextInt(0, 101).toFloat() }
            val curve = SmoothCurve(xs, ys)
            for (i in 0 until n - 1) for (k in 1..9) {
                val y = curve.at(xs[i] + (xs[i + 1] - xs[i]) * k / 10f)
                assertTrue(y in minOf(ys[i], ys[i + 1]) - 0.01f..maxOf(ys[i], ys[i + 1]) + 0.01f, "$y between ${ys[i]} and ${ys[i + 1]}")
            }
        }
    }

    @Test
    fun hasNoCorner() {
        val curve = SmoothCurve(floatArrayOf(0f, 1f, 2f, 3f, 4f), floatArrayOf(50f, 55f, 90f, 20f, 25f))
        val e = 0.001f
        for (i in 1..3) {
            val x = curve.xs[i]
            val before = (curve.at(x) - curve.at(x - e)) / e
            val after = (curve.at(x + e) - curve.at(x)) / e
            assertEquals(before, after, 0.8f, "a corner at $x")
        }
    }

    @Test
    fun itsShapeForgetsTheWaveringButNoTurn() {
        val xs = FloatArray(9) { it.toFloat() }
        val ys = floatArrayOf(50f, 52f, 49f, 51f, 50f, 90f, 50f, 51f, 50f)
        assertEquals(listOf(0, 4, 5, 6, 8), SmoothCurve.shape(xs, ys, tolerance = 4f))
        // A key moment stays, however quiet.
        assertTrue(2 in SmoothCurve.shape(xs, ys, tolerance = 4f, kept = setOf(2)))
        // What is left out is never further than the tolerance.
        val random = Random(9)
        val long = FloatArray(120) { random.nextInt(0, 101).toFloat() }
        val at = FloatArray(120) { it.toFloat() }
        val shape = SmoothCurve.shape(at, long, tolerance = 6f)
        for ((a, b) in shape.zipWithNext()) for (i in a..b) {
            val straight = long[a] + (long[b] - long[a]) * (i - a) / (b - a)
            assertTrue(kotlin.math.abs(long[i] - straight) <= 6.01f)
        }
    }
}
