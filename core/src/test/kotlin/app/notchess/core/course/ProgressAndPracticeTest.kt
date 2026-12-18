package app.notchess.core.course

import app.notchess.core.Move
import app.notchess.core.puzzle.Puzzle
import app.notchess.core.puzzle.PuzzleLibrary
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SkipAheadTest {
    private val w = Curriculum.worlds

    private fun done(vararg worlds: Int, plus: List<String> = emptyList()) =
        CourseProgress(worlds.flatMap { n -> w[n - 1].stages.map { it.id } }.toSet() + plus)

    @Test
    fun aSavedProgressReadsAsBefore() {
        // Before skipping existed, progress was always a prefix of the journey.
        val prefix = Curriculum.allStages.take(25).map { it.id }.toSet()
        val p = CourseProgress(prefix)
        assertEquals(Curriculum.allStages[25], p.currentStage)
        Curriculum.allStages.forEachIndexed { i, stage ->
            val expected = when {
                i < 25 -> StageState.DONE
                i == 25 -> StageState.CURRENT
                else -> StageState.LOCKED
            }
            assertEquals(expected, p.stateOf(stage), stage.id)
        }
    }

    @Test
    fun theNextWorldsBossCanBeChallengedEarly() {
        val p = done(1, 2, plus = w[2].stages.take(3).map { it.id })
        assertTrue(p.isOpen(w[2]))
        assertFalse(p.isOpen(w[3]))
        assertTrue(p.canChallengeEarly(w[3]), "world 4's boss, right after the open world 3")
        assertFalse(p.canChallengeEarly(w[4]), "not two worlds ahead")
        assertFalse(p.canChallengeEarly(w[2]), "world 3 is already open")
        assertTrue(p.canStart(w[3].boss))
        assertFalse(p.canStart(w[3].stages.first()))
        assertEquals(StageState.LOCKED, p.stateOf(w[3].boss))
    }

    @Test
    fun beatingTheBossOpensItsWorld() {
        val before = done(1, 2, plus = w[2].stages.take(3).map { it.id })
        val after = before.complete(w[3].boss)
        assertTrue(after.isOpen(w[3]))
        assertEquals(StageState.DONE, after.stateOf(w[3].boss))
        assertEquals(StageState.CURRENT, after.stateOf(w[3].stages.first()))
        assertEquals(StageState.LOCKED, after.stateOf(w[3].stages[1]), "in order within the world")
        // The journey goes on from the new world; what was left behind stays open.
        assertEquals(w[3].stages.first(), after.currentStage)
        assertEquals(w[3], after.currentWorld)
        assertEquals(StageState.CURRENT, after.stateOf(w[2].stages[3]))
        assertEquals(StageState.LOCKED, after.stateOf(w[2].stages[4]))
        // World 5 is not open yet, but its boss can be challenged in turn.
        assertFalse(after.isOpen(w[4]))
        assertTrue(after.canChallengeEarly(w[4]))
        // The rest of world 4, the boss already beaten, opens world 5.
        val world4 = w[3].stages.dropLast(1).fold(after) { p, s -> p.complete(s) }
        assertTrue(world4.isOpen(w[4]))
        assertEquals(w[4].stages.first(), world4.currentStage)
        assertEquals(StageState.CURRENT, world4.stateOf(w[2].stages[3]), "world 3 can still be finished")
    }

    @Test
    fun theEndOfTheJourney() {
        val all = CourseProgress(Curriculum.allStages.map { it.id }.toSet())
        assertEquals(null, all.currentStage)
        assertFalse(Curriculum.worlds.any { all.canChallengeEarly(it) })
        // Everything but a stage left behind in world 2: the coach points back to it.
        val almost = CourseProgress(all.completed - "w02-03")
        assertEquals("w02-03", almost.currentStage?.id)
    }
}

class PracticeSetsTest {
    @Test
    fun everyPracticeStageHasASet() {
        val practice = Curriculum.allStages.filter { it.kind == StageKind.PRACTICE }
        for (stage in practice) {
            if (stage.id in Lessons.authoredPractice) {
                assertEquals(null, PracticeSets.forStage(stage.id), "${stage.id} is authored")
            } else {
                assertNotNull(PracticeSets.forStage(stage.id), "${stage.id} (${stage.title(app.notchess.core.Language.ENGLISH)})")
            }
        }
        for (stage in Curriculum.allStages.filter { it.kind != StageKind.PRACTICE }) {
            assertEquals(null, PracticeSets.forStage(stage.id), stage.id)
        }
    }

    @Test
    fun everyThemeExists() {
        val known = PracticeSets.knownThemes
        for (stage in Curriculum.allStages) {
            val set = PracticeSets.forStage(stage.id) ?: continue
            for (theme in set.themes) assertTrue(theme in known, "${stage.id}: unknown theme $theme")
        }
        for (world in Curriculum.worlds) {
            val set = PracticeSets.forWorld(world)
            assertTrue(set.anyOf.isNotEmpty(), "world ${world.number} has themes")
            for (theme in set.themes) assertTrue(theme in known, "world ${world.number}: unknown theme $theme")
        }
        // Only the master-game tags are outside the motifs, phases and the pack's length/evaluation tags.
        val outside = PracticeSets.packTags - setOf("master", "masterVsMaster")
        assertTrue(outside.all { it in setOf("short", "long", "veryLong", "oneMove", "crushing", "advantage", "equality", "mate") })
    }

    @Test
    fun setsMatchTheirTitles() {
        fun themes(id: String) = PracticeSets.forStage(id)!!.anyOf
        assertEquals(listOf("fork"), themes("w03-03"))
        assertEquals(listOf("mateIn1"), themes("w02-08"))
        assertEquals(listOf("pawnEndgame"), themes("w05-04"))
        assertEquals(listOf("long"), themes("w07-03"))
        assertEquals(listOf("veryLong"), themes("w07-08"))
        assertEquals(listOf("defensiveMove"), themes("w08-06"))
        assertTrue("smotheredMate" in themes("w08-08"))
        assertTrue("hangingPiece" in themes("w01-05"))
        assertEquals(listOf("opening"), PracticeSets.forStage("w04-06")!!.allOf)
        assertEquals(listOf("middlegame"), PracticeSets.forStage("w06-04")!!.allOf)
    }

    @Test
    fun bandsGrowWithTheWorlds() {
        val bands = Curriculum.worlds.map { PracticeSets.band(it) }
        assertEquals(bands.map { it.first }.sorted(), bands.map { it.first })
        assertEquals(bands.map { it.last }.sorted(), bands.map { it.last })
        assertTrue(bands.first().last <= 1100 && bands.last().first >= 2800, "from beginners to the hardest puzzles")
        assertTrue(bands.all { it.last <= PracticeSets.MAX_PUZZLE })
        val set = PracticeSets.forStage("w01-08")!!
        assertEquals(1100 + PracticeSet.ABOVE_BAND, set.target(1800), "a strong player gets world 1's themes, a notch harder")
        assertEquals(700, set.target(700))
        assertEquals(500, set.target(250))
        assertEquals(700, set.testTarget, "the test stays at the world's level")
    }

    private fun puzzle(id: String, rating: Int, vararg themes: String) = Puzzle(
        id, "6k1/5ppp/8/8/8/8/5PPP/R5K1 b - - 0 1", listOf(Move.fromUci("g8h8"), Move.fromUci("a1a8")), rating, themes.toList(),
    )

    @Test
    fun picksTheThemeInTheBandAndFallsBack() {
        val library = PuzzleLibrary(
            listOf(
                puzzle("fork-600", 600, "fork"),
                puzzle("fork-1400", 1400, "fork"),
                puzzle("fork-2500", 2500, "fork"),
                puzzle("pin-1000", 1000, "pin"),
                puzzle("opening-900", 900, "opening", "fork"),
                puzzle("sac-2000", 2000, "sacrifice"),
                puzzle("mate-700", 700, "mateIn1"),
            ),
        )
        val forks = PracticeSets.forStage("w03-03")!!
        val random = Random(1)
        assertEquals("fork-1400", PracticeSets.pick(library, forks, forks.target(1450), random = random)?.id)
        assertEquals("opening-900", PracticeSets.pick(library, forks, forks.target(700), exclude = setOf("fork-600"), random = random)?.id)
        // Every fork in the band seen: the nearest one outside it, then seen ones again.
        assertEquals("fork-2500", PracticeSets.pick(library, forks, 1500, exclude = setOf("fork-1400", "opening-900", "fork-600"), random = random)?.id)
        val everything = library.puzzles.map { it.id }.toSet()
        assertNotNull(PracticeSets.pick(library, forks, 1500, exclude = everything, random = random))
        // No master game in the pack: the fallback themes.
        val masters = PracticeSets.forStage("w10-03")!!
        assertEquals("sac-2000", PracticeSets.pick(library, masters, 2100, random = random)?.id)
        // A theme the pack lacks entirely still gives a puzzle.
        val defence = PracticeSets.forStage("w08-06")!!
        assertNotNull(PracticeSets.pick(library, defence, 1600, random = random))
        assertEquals(null, PracticeSets.pick(PuzzleLibrary(emptyList()), forks, 1000))
    }
}
