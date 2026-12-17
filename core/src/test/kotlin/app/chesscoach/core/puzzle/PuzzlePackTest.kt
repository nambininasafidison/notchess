package app.chesscoach.core.puzzle

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail
import org.junit.Assume.assumeTrue

/**
 * Checks the puzzle pack built by tools/build-puzzles.sh. Skipped when the pack is
 * missing, except with REQUIRE_PUZZLES=1 (CI).
 */
class PuzzlePackTest {
    private val pack = File(System.getProperty("user.dir"), "../app/src/main/assets/puzzles/puzzles.csv")

    @Test
    fun everyPuzzleInThePackIsLegal() {
        if (!pack.exists()) {
            if (System.getenv("REQUIRE_PUZZLES") == "1") fail("missing puzzle pack: ${pack.path}")
            assumeTrue(false)
        }
        val library = pack.useLines { PuzzleLibrary.parse(it) }
        val lines = pack.useLines { lines -> lines.count { it.isNotBlank() } } - 1
        assertTrue(library.size == lines, "${lines - library.size} lines could not be read")
        assertTrue(library.size >= 10_000, "only ${library.size} puzzles")
        val invalid = library.puzzles.filterNot { it.isValid() }
        assertTrue(invalid.isEmpty(), "illegal puzzles: ${invalid.take(5).map { it.id }}")
        assertTrue(library.puzzles.first().rating <= 600 && library.puzzles.last().rating >= 2600, "ratings must cover 600 to 2600")
        val known = PuzzleThemes.motifs.keys + PuzzleThemes.phases.keys
        for (theme in listOf("fork", "pin", "skewer", "mateIn2", "backRankMate", "discoveredAttack", "rookEndgame")) {
            assertTrue(library.puzzles.count { theme in it.themes } >= 100, "not enough puzzles for $theme")
            assertTrue(theme in known)
        }
    }
}
