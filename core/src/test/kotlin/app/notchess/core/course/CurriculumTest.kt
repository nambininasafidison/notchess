package app.notchess.core.course

import app.notchess.core.frenchSpacing
import app.notchess.core.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurriculumTest {
    @Test
    fun structure() {
        val ids = Curriculum.allStages.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "unique ids")
        for (world in Curriculum.worlds) {
            assertEquals(StageKind.BOSS, world.stages.last().kind)
            assertEquals(StageKind.REVIEW, world.stages[world.stages.size - 2].kind)
        }
        val bosses = Curriculum.worlds.map { it.bossElo }
        assertEquals(bosses.sorted(), bosses, "bosses get stronger and stronger")
        assertEquals(14, Curriculum.worlds[2].stages.size)
    }

    @Test
    fun everyTitleExistsInBothLanguages() {
        assertEquals(108, Curriculum.allStages.size)
        for (world in Curriculum.worlds) {
            for (language in Language.entries) {
                assertTrue(world.title(language).isNotBlank(), "world ${world.number} in $language")
                assertTrue(world.tagline(language).isNotBlank(), "tagline ${world.number} in $language")
            }
            for (stage in world.stages) {
                for (language in Language.entries) assertTrue(stage.title(language).isNotBlank(), "${stage.id} in $language")
            }
            // Stage titles are unique within a world, in each language.
            for (language in Language.entries) {
                val titles = world.stages.map { it.title(language) }
                assertEquals(titles.size, titles.toSet().size, "world ${world.number} in $language")
            }
        }
        val first = Curriculum.worlds.first()
        assertEquals("Les bases", first.title(Language.FRENCH))
        assertEquals("The basics", first.title(Language.ENGLISH))
        assertEquals("Le pion", first.stages[1].title(Language.FRENCH))
        assertEquals("The pawn", first.stages[1].title(Language.ENGLISH))
        val third = Curriculum.worlds[2]
        assertEquals("Tes erreurs du monde 3", third.stages[third.stages.size - 2].title(Language.FRENCH))
        assertEquals("Your mistakes in World 3", third.stages[third.stages.size - 2].title(Language.ENGLISH))
        assertEquals(frenchSpacing("Boss : Stockfish 900"), third.stages.last().title(Language.FRENCH))
        assertEquals("Boss: Stockfish 900", third.stages.last().title(Language.ENGLISH))
    }

    @Test
    fun idsNeverChange() {
        // Saved progress refers to these ids.
        assertEquals("w01-01", Curriculum.allStages.first().id)
        assertEquals("w03-14", Curriculum.worlds[2].stages.last().id)
        assertEquals("w10-08", Curriculum.allStages.last().id)
        assertEquals(Curriculum.stage("w05-03")?.title(Language.FRENCH), "La règle du carré")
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
