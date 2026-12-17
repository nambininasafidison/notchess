package app.notchess.core.coach

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlacementTestTest {
    @Test
    fun theTestNarrowsDownOnTheRightLevel() {
        for (strength in listOf(500, 700, 1200, 1800, 2400, 2700)) {
            val errors = (0 until 200).map { seed ->
                val random = Random(seed)
                val test = PlacementTest()
                while (!test.isDone) test.record(random.nextDouble() < Elo.expectedScore(strength, test.estimate))
                test.estimate - strength
            }
            val median = errors.sorted()[errors.size / 2]
            assertTrue(kotlin.math.abs(median) <= 150, "strength $strength: median error $median")
        }
    }

    @Test
    fun alwaysRightOrAlwaysWrongReachesTheEnds() {
        val strong = PlacementTest().apply { repeat(LENGTH_ALL) { record(true) } }
        val weak = PlacementTest().apply { repeat(LENGTH_ALL) { record(false) } }
        assertTrue(strong.estimate >= 2000, "${strong.estimate}")
        assertTrue(weak.estimate <= 600, "${weak.estimate}")
        assertTrue(strong.isDone && weak.isDone)
    }

    @Test
    fun gameRatingStartsBelowPuzzleRating() {
        assertEquals(1050, Placement.fromPuzzleRating(1300).gameElo)
        assertEquals(400, Placement.fromPuzzleRating(450).gameElo)
        assertEquals(800, Placement.forLevel(SelfAssessedLevel.KNOWS_RULES).gameElo)
    }

    private companion object {
        const val LENGTH_ALL = PlacementTest.LENGTH
    }
}
