package app.notchess.core.course

import app.notchess.core.Language
import app.notchess.core.Side
import app.notchess.core.coach.EngineLadder
import app.notchess.core.frenchSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CurriculumTest {
    @Test
    fun structure() {
        assertEquals(Curriculum.WORLDS, Curriculum.worlds.size)
        val ids = Curriculum.allStages.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "unique ids")
        for (world in Curriculum.worlds) {
            // Every world ends the same way: its test, a game, the review, the boss.
            val end = world.stages.takeLast(4).map { it.kind }
            assertEquals(listOf(StageKind.MASTERY, StageKind.GAME, StageKind.REVIEW, StageKind.BOSS), end, "world ${world.number}")
            assertTrue(world.stages.any { it.kind == StageKind.LESSON }, "world ${world.number} teaches")
            val game = world.stages[world.stages.size - 3]
            assertTrue(game.opponentElo!! < world.bossElo, "world ${world.number}: the game comes below the boss")
            assertEquals(world.bossElo, world.boss.opponentElo)
            assertEquals(Curriculum.BOSS_WINS, world.boss.steps)
        }
        val bosses = Curriculum.worlds.map { it.bossElo }
        assertTrue(bosses.zipWithNext().all { (a, b) -> a < b }, "bosses get stronger and stronger: $bosses")
        assertEquals(17, Curriculum.worlds[2].stages.size)
    }

    @Test
    fun bossesAreMeasuredLevelsUpToTheFullEngine() {
        val measured = EngineLadder.levels.map { it.elo }.toSet()
        for (world in Curriculum.worlds) {
            assertTrue(world.bossElo in measured, "world ${world.number}: ${world.bossElo} is a ladder level")
            for (stage in world.stages) stage.opponentElo?.let { assertTrue(it in measured, "${stage.id}: $it") }
        }
        assertEquals(EngineLadder.strongest.elo, Curriculum.worlds.last().bossElo, "the last boss is Stockfish at its best")
        assertTrue(Curriculum.worlds.first().bossElo < 800, "the first boss is for beginners")
        assertTrue(Curriculum.worlds[9].bossElo in 2100..2300, "world 10 ends around expert level")
    }

    @Test
    fun theJourneyClimbsFastestAtTheStart() {
        val climb = (1..Curriculum.WORLDS).map { Curriculum.climb(it) }
        assertEquals(0.0, climb.first())
        assertEquals(1.0, climb.last(), 1e-9)
        val steps = climb.zipWithNext { a, b -> b - a }
        assertTrue(steps.zipWithNext().all { (a, b) -> b < a }, "each step a little smaller than the one before: $steps")
        assertEquals(0.45, steps.last() / steps.first(), 1e-9)
        // The worlds of the first release stand about where their lessons were written for.
        val firstRelease = listOf(400, 600, 900, 1100, 1300, 1500, 1700, 1900, 2100, 2400)
        for ((i, elo) in firstRelease.withIndex().drop(2)) {
            val boss = Curriculum.worlds[i].bossElo
            assertTrue(kotlin.math.abs(boss - elo) <= 250, "world ${i + 1}: $boss, written for $elo")
        }
    }

    @Test
    fun aGameStageRisesToAStrongerPlayer() {
        val game = Curriculum.worlds[2].stages.first { it.kind == StageKind.GAME }
        assertEquals(game.opponentElo, Curriculum.opponentFor(game, 400), "never below the world")
        val boss = Curriculum.worlds[2].boss
        val between = EngineLadder.levels.first { it.elo > game.opponentElo!! }.elo
        assertEquals(between, Curriculum.opponentFor(game, between), "a stronger player meets their level")
        assertEquals(boss.opponentElo, Curriculum.opponentFor(game, 2000), "up to the boss")
        assertEquals(boss.opponentElo, Curriculum.opponentFor(boss, 2000), "a boss keeps the world's strength")
    }

    @Test
    fun everyTitleExistsInBothLanguages() {
        assertEquals(228, Curriculum.allStages.size)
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
        assertEquals("Contrôle du monde 3", third.stages[third.stages.size - 4].title(Language.FRENCH))
        val boss = Language.FRENCH.formatNumber(third.bossElo)
        assertEquals(frenchSpacing("Boss : Stockfish $boss"), third.stages.last().title(Language.FRENCH))
        assertEquals("Boss: Stockfish ${Language.ENGLISH.formatNumber(third.bossElo)}", third.stages.last().title(Language.ENGLISH))
    }

    @Test
    fun idsNeverChange() {
        // Saved progress refers to these ids: the first release's stages keep theirs.
        assertEquals("w01-01", Curriculum.allStages.first().id)
        assertEquals("w03-14", Curriculum.worlds[2].boss.id)
        assertEquals("w03-13", Curriculum.worlds[2].stages[Curriculum.worlds[2].stages.size - 2].id)
        assertEquals("w10-08", Curriculum.worlds[9].boss.id)
        assertEquals(Curriculum.stage("w05-03")?.title(Language.FRENCH), "La règle du carré")
        // What came later takes the numbers after the boss.
        assertEquals(StageKind.MASTERY, Curriculum.stage("w01-14")?.kind)
        assertEquals("w20-08", Curriculum.allStages.last().id)
    }

    @Test
    fun aFirstReleaseSaveKeepsItsFinishedWorlds() {
        // The first release had worlds 1 to 10 without tests nor games; world 1 was finished, world 2 begun.
        val world1 = listOf(1..12).flatten().map { "w01-${it.toString().padStart(2, '0')}" }
        val old = CourseProgress((world1 + "w02-01").toSet())
        val now = old.fromFirstRelease()
        assertTrue(Curriculum.worlds[0].stages.all { it.id in now.completed }, "world 1 stays finished")
        assertTrue(now.isOpen(Curriculum.worlds[1]))
        assertEquals("w02-02", now.currentStage?.id)
        // A world left before its boss gets nothing for free.
        assertEquals(setOf("w02-01"), now.completed.filter { it.startsWith("w02") }.toSet())
        assertEquals(now, now.fromFirstRelease())
    }

    private fun match(vararg scores: Double) = scores.fold(BossMatch(), BossMatch::after)

    @Test
    fun aBossMatchIsFourWinsOutOfFive() {
        assertTrue(match(1.0, 1.0, 1.0, 1.0).isWon, "four wins end it early")
        for (missed in 0..3) {
            for (score in listOf(0.0, 0.5)) {
                val scores = DoubleArray(5) { if (it == missed) score else 1.0 }
                assertTrue(match(*scores).isWon, "one game missed, wherever it comes: ${scores.toList()}")
            }
        }
        val three = match(1.0, 1.0, 0.5, 1.0)
        assertFalse(three.isWon || three.isLost, "the fifth game decides")
        assertEquals(5, three.nextGame)
        assertTrue(three.after(1.0).isWon)
        assertTrue(three.after(0.0).isLost)
    }

    @Test
    fun aBossMatchIsLostAtTheSecondGameWithoutAWin() {
        assertEquals(1, BossMatch().missesLeft)
        assertEquals(1, match(1.0, 1.0).missesLeft)
        val one = match(1.0, 0.0)
        assertEquals(0, one.missesLeft)
        assertFalse(one.isLost)
        assertTrue(one.after(0.0).isLost)
        assertTrue(one.after(0.5).isLost, "a draw is a game without a win")
        assertTrue(match(0.0, 0.0).isLost)
        assertTrue(match(0.5, 0.5).isLost)
        assertTrue(match(1.0, 1.0, 1.0, 0.5, 0.0).isLost, "three wins, a draw and a defeat: four wins are the condition")
        assertFalse(match(0.0, 1.0, 1.0, 1.0).isLost)
    }

    @Test
    fun bossMatchColoursAlternate() {
        var match = BossMatch()
        for (side in listOf(Side.WHITE, Side.BLACK, Side.WHITE, Side.BLACK, Side.WHITE)) {
            assertEquals(side, match.nextSide, "game ${match.nextGame}")
            match = match.after(1.0)
        }
    }

    @Test
    fun bossMatchIsSavedAndReadBack() {
        for (match in listOf(match(1.0), match(0.0, 1.0, 1.0), match(1.0, 0.0, 0.5))) {
            assertEquals(match, BossMatch.decode(match.encode()), "${match.games}")
        }
        for (text in listOf("", "x", "1x", "dx", "1111", "101010", "5/3", "x/1", "1/1/1", "0/0")) assertNull(BossMatch.decode(text), text)
        // A match in progress when two wins out of three were enough goes on under the new rule.
        assertEquals(match(1.0), BossMatch.decode("1/1"))
        assertEquals(match(0.0), BossMatch.decode("1/0"))
        assertEquals(match(1.0, 0.0), BossMatch.decode("2/1"))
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
