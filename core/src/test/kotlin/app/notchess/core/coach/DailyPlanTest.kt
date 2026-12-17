package app.notchess.core.coach

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DailyPlanTest {
    private val today = 20_000L

    /** [days] active days among the last two weeks, each like [day]. */
    private fun history(days: Int, day: (Long) -> DayActivity): List<DayActivity> =
        (1..days).map { today - it }.map(day)

    private fun total(t: DailyTargets) = t.stages + t.reviews + t.puzzles + t.games

    @Test
    fun aNewPlayerGetsAShortPlan() {
        val t = DailyPlanner.targets(today, emptyList(), reviewsDue = 7, hasNextStage = true)
        assertEquals(DailyTargets(stages = 1, reviews = 3, puzzles = 5, games = 1), t)
        val none = DailyPlanner.targets(today, emptyList(), reviewsDue = 0, hasNextStage = false)
        val plan = DailyPlanner.plan(none, DayActivity(today))
        assertEquals(listOf(TaskKind.PUZZLES, TaskKind.GAME), plan.tasks.map { it.kind }, "no stage left, no mistake due")
    }

    @Test
    fun aSlowPlayerGetsALittleMoreThanTheyDid() {
        // Two days out of fourteen, 3 puzzles and a game each time.
        val slow = listOf(today - 1, today - 6).map { DayActivity(it, puzzles = 3, games = 1, ratedGames = 1) }
        val t = DailyPlanner.targets(today, slow, reviewsDue = 30, hasNextStage = true)
        assertEquals(1, t.stages)
        assertEquals(1, t.games)
        assertTrue(t.puzzles in 4..6, "a little more than 3: ${t.puzzles}")
        assertTrue(t.reviews <= 5, "never a wall of reviews: ${t.reviews}")
    }

    @Test
    fun theFastGetMoreThanTheSlowButNeverAWall() {
        val active = history(10) { DayActivity(it, stages = 2, puzzles = 12, games = 2, ratedGames = 2, reviews = 4) }
        val winning = Rating(elo = 1400, ratedGames = 30, winStreak = 3, momentum = 0.2)
        val fast = DailyPlanner.targets(today, active, reviewsDue = 40, hasNextStage = true, gameRating = winning)
        val calm = DailyPlanner.targets(today, active, reviewsDue = 40, hasNextStage = true)
        val struggling = DailyPlanner.targets(
            today, active, reviewsDue = 40, hasNextStage = true,
            gameRating = Rating(elo = 1400, momentum = -0.3), puzzleRating = Rating(momentum = -0.1),
        )
        assertTrue(total(fast) > total(calm), "$fast vs $calm")
        assertTrue(total(calm) > total(struggling), "$calm vs $struggling")
        assertTrue(fast.stages >= 2 && fast.games >= 2)
        // Even a struggling player is pulled a little above what they did.
        assertTrue(struggling.puzzles > 12 && struggling.stages >= 2)
        // The caps.
        val machine = history(14) { DayActivity(it, stages = 9, puzzles = 80, games = 9, ratedGames = 9, reviews = 50) }
        val max = DailyPlanner.targets(today, machine, reviewsDue = 500, hasNextStage = true, gameRating = winning)
        assertEquals(DailyTargets(DailyPlanner.MAX_STAGES, DailyPlanner.MAX_REVIEWS, DailyPlanner.MAX_PUZZLES, DailyPlanner.MAX_GAMES), max)
        // Reviews never exceed what is due.
        assertEquals(2, DailyPlanner.targets(today, machine, reviewsDue = 2, hasNextStage = true).reviews)
    }

    @Test
    fun oldDaysAndTodayDoNotCount() {
        val old = listOf(DayActivity(today - 30, puzzles = 100), DayActivity(today, puzzles = 100))
        assertEquals(DailyPlanner.STARTER.puzzles, DailyPlanner.targets(today, old, 5, true).puzzles)
    }

    @Test
    fun tasksAreDoneAsTheDayGoesOn() {
        val targets = DailyTargets(stages = 1, reviews = 3, puzzles = 5, games = 1)
        val morning = DailyPlanner.plan(targets, DayActivity(today))
        assertEquals(0, morning.doneCount)
        assertFalse(morning.isComplete)
        val evening = DailyPlanner.plan(targets, DayActivity(today, stages = 2, puzzles = 5, reviews = 1, ratedGames = 1))
        assertEquals(3, evening.doneCount)
        assertEquals(1, evening.task(TaskKind.REVIEWS)?.done)
        assertFalse(evening.task(TaskKind.REVIEWS)!!.isDone)
        val done = DailyPlanner.plan(targets, DayActivity(today, stages = 1, puzzles = 9, reviews = 3, ratedGames = 1))
        assertTrue(done.isComplete)
    }

    @Test
    fun encoding() {
        val day = DayActivity(today, 1, 2, 3, 2, 4)
        assertEquals(day, DayActivity.decode(day.encode()))
        assertNull(DayActivity.decode("garbage"))
        val t = DailyTargets(2, 3, 8, 1)
        assertEquals(t, DailyTargets.decode(t.encode()))
        assertNull(DailyTargets.decode(null))
    }
}
