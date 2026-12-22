package app.notchess.core.course

import app.notchess.core.coach.Placement
import app.notchess.core.coach.SelfAssessedLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JourneyPlacementTest {
    private val w = Curriculum.worlds

    /** A rating that starts the player in [world]. */
    private fun eloFor(world: Int): Int = if (world == 1) 400 else w[world - 2].bossElo + Curriculum.PLACEMENT_MARGIN

    @Test
    fun theRatingChoosesTheStartingWorld() {
        assertEquals(1, Curriculum.placementWorld(400))
        val firstBoss = w[0].bossElo
        assertEquals(1, Curriculum.placementWorld(firstBoss + Curriculum.PLACEMENT_MARGIN - 1), "not clearly past the first boss")
        assertEquals(2, Curriculum.placementWorld(firstBoss + Curriculum.PLACEMENT_MARGIN))
        for (world in 1..Curriculum.WORLDS) assertEquals(world, Curriculum.placementWorld(eloFor(world)), "world $world")
        assertEquals(Curriculum.WORLDS, Curriculum.placementWorld(5000))
        var last = 1
        for (elo in 0..4000 step 25) {
            val world = Curriculum.placementWorld(elo)
            assertTrue(world >= last, "$elo: the world never goes down as the rating rises")
            last = world
        }
        // A beginner starts at the beginning; a club player well past it.
        assertEquals(1, Curriculum.placementWorld(Placement.forLevel(SelfAssessedLevel.NEW).gameElo))
        assertTrue(Curriculum.placementWorld(Placement.forLevel(SelfAssessedLevel.CLUB).gameElo) >= 4)
    }

    @Test
    fun thePlacementOpensTheWorldsUpToIt() {
        val p = CourseProgress().placedIn(4)
        assertTrue((1..4).all { p.isOpen(w[it - 1]) })
        assertFalse(p.isOpen(w[4]))
        assertEquals(w[3].stages.first(), p.currentStage, "the journey goes on from the placed world")
        assertEquals(w[3], p.currentWorld)
        assertTrue(p.canChallengeEarly(w[4]), "the next boss can be challenged early")
        // The worlds before stay open, their stages in order.
        assertEquals(StageState.CURRENT, p.stateOf(w[0].stages.first()))
        assertEquals(StageState.LOCKED, p.stateOf(w[0].stages[1]))
        assertEquals(StageState.LOCKED, p.stateOf(w[3].stages[1]))
    }

    @Test
    fun whileTheRatingSettlesThePlacementOnlyGoesDown() {
        var p = CourseProgress().placedIn(5)
        assertTrue(p.placementSettling)
        p = p.afterRatedGame(eloFor(3), settled = false)
        assertEquals(3, p.placedWorld)
        p = p.afterRatedGame(eloFor(8), settled = false)
        assertEquals(3, p.placedWorld, "never up: the player opens what lies above")
        p = p.afterRatedGame(eloFor(2), settled = true)
        assertEquals(2, p.placedWorld)
        assertFalse(p.placementSettling)
        p = p.afterRatedGame(400, settled = true)
        assertEquals(2, p.placedWorld, "fixed once the rating is settled")
        // Without a placement, rated games change nothing.
        assertEquals(CourseProgress(), CourseProgress().afterRatedGame(400, settled = false))
    }

    @Test
    fun goingDownClosesWhatOnlyThePlacementOpened() {
        val begun = w[4].stages.take(2).fold(CourseProgress().placedIn(5)) { p, s -> p.complete(s) }
        val down = begun.afterRatedGame(eloFor(3), settled = false)
        assertFalse(down.isOpen(w[4]), "world 5 was only placed")
        assertFalse(down.isOpen(w[3]))
        assertEquals(StageState.DONE, down.stateOf(w[4].stages.first()), "what was done stays done")
        assertEquals(w[2].stages.first(), down.currentStage)
        // A boss the player beat keeps its world open.
        val earned = begun.complete(w[4].boss).afterRatedGame(eloFor(3), settled = false)
        assertTrue(earned.isOpen(w[4]))
        assertEquals(w[4].stages[2], earned.currentStage)
        // A finished world opens the next one, whatever the placement.
        val finished = w[2].stages.fold(down) { p, s -> p.complete(s) }
        assertTrue(finished.isOpen(w[3]))
    }
}
