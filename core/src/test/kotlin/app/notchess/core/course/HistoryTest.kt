package app.notchess.core.course

import app.notchess.core.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HistoryTest {
    @Test
    fun theChampionsInOrder() {
        val champions = History.champions
        assertEquals(19, champions.size, "the undisputed world champions, Steinitz to Sindarov")
        assertEquals((1..19).toList(), champions.map { it.number })
        assertEquals(champions.indices.map { "h${(it + 1).toString().padStart(2, '0')}" }, champions.map { it.id })
        assertEquals("Wilhelm Steinitz", champions.first().name.get(Language.ENGLISH))
        assertEquals("Javokhir Sindarov", champions.last().name.get(Language.ENGLISH))
        val firstYears = champions.map { it.reign.take(4).toInt() }
        assertEquals(firstYears.sorted(), firstYears, "reigns in order: $firstYears")
        assertTrue(champions.last().reign.endsWith("–"), "the reigning champion's years stay open")
        assertTrue(champions.dropLast(1).none { it.reign.endsWith("–") }, "past reigns are closed")
    }

    @Test
    fun everyChapterIsAGameOnTheBoard() {
        val problems = mutableListOf<String>()
        for (champion in History.champions) {
            val lesson = Lessons.forStage(champion.id)
            if (lesson == null) {
                problems += "${champion.id}: no lesson"
                continue
            }
            if (lesson.steps.size != History.STEPS) problems += "${champion.id}: ${lesson.steps.size} steps"
            if (lesson.steps.first() !is LessonStep.Show) problems += "${champion.id}: does not open on the game"
            if (lesson.steps.count { it is LessonStep.FindMove } < 3) problems += "${champion.id}: fewer than 3 moves to find"
            if (lesson.steps.any { it is LessonStep.PlayOut }) problems += "${champion.id}: a play-out"
            for (language in Language.entries) {
                if (champion.idea.get(language).length > 120) problems += "${champion.id}: idea too long in $language"
                if (champion.game.get(language).isBlank()) problems += "${champion.id}: no game in $language"
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
        assertEquals(History.champions.map { it.id }.toSet(), History.lessons.map { it.stageId }.toSet())
    }

    @Test
    fun chaptersAreApartFromTheJourney() {
        for (champion in History.champions) {
            assertNull(Curriculum.stage(champion.id), "${champion.id} is not a journey stage")
            assertTrue(History.isChapter(champion.id))
        }
        assertTrue(Curriculum.allStages.none { History.isChapter(it.id) })
        val ids = History.champions.map { it.id }
        assertEquals(ids.drop(1), ids.dropLast(1).map { History.next(it)?.id })
        assertNull(History.next(ids.last()))
        assertEquals(ids[2], History.nextToRead(setOf(ids[0], ids[1], ids[5]))?.id)
        assertNull(History.nextToRead(ids.toSet()))
    }
}
