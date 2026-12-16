package app.chesscoach.core.course

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurriculumTest {
    @Test
    fun structure() {
        val ids = Curriculum.allStages.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "identifiants uniques")
        for (world in Curriculum.worlds) {
            assertEquals(StageKind.BOSS, world.stages.last().kind)
            assertEquals(StageKind.REVIEW, world.stages[world.stages.size - 2].kind)
        }
        val bosses = Curriculum.worlds.map { it.bossElo }
        assertEquals(bosses.sorted(), bosses, "les boss sont de plus en plus forts")
        assertEquals(14, Curriculum.worlds[2].stages.size)
    }

    @Test
    fun progressUnlocksInOrder() {
        var progress = CourseProgress()
        val first = Curriculum.allStages.first()
        val second = Curriculum.allStages[1]
        assertEquals(first, progress.currentStage)
        assertEquals(StageState.CURRENT, progress.stateOf(first))
        assertEquals(StageState.LOCKED, progress.stateOf(second))

        progress = progress.complete(first)
        assertEquals(StageState.DONE, progress.stateOf(first))
        assertEquals(StageState.CURRENT, progress.stateOf(second))
        assertEquals(1, progress.completedIn(Curriculum.worlds.first()))

        val all = CourseProgress(Curriculum.allStages.map { it.id }.toSet())
        assertNull(all.currentStage)
        assertTrue(all.currentWorld == Curriculum.worlds.last())
    }
}
