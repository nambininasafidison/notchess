package app.notchess

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.notchess.core.Side
import app.notchess.core.Squares
import app.notchess.core.puzzle.PuzzleLibrary
import app.notchess.platform.AndroidServices
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * First launch in English (the default): the welcome, a level picked, then a real game
 * against Stockfish played by touch: move, engine reply, coach feedback, resignation,
 * summary, then the review. Then, in French, puzzles from the real pack: a wrong move,
 * the solution found, the next puzzle. Screenshots go to the app's external folder
 * (CI collects them).
 */
@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun playAGameWithTheCoach() {
        context.getSharedPreferences("notchess", Context.MODE_PRIVATE).edit().clear().commit()
        AndroidServices.resetForTests()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            shot("00-welcome")
            press("Let's go")
            shot("00-level")
            press("I know the rules")
            compose.waitForIdle()
            shot("01-journey")

            tab("Play")
            shot("02-play")
            press("Play")

            waitPhase("PLAYER_TURN:0")
            shot("03-game")

            // 1.e4, then Stockfish replies.
            tap("e2"); tap("e4")
            continueAfterFeedback(waitPhase("PLAYER_TURN:2", "FEEDBACK:1"))
            waitPhase("PLAYER_TURN:2")
            shot("04-reply")

            // 2.Ke2: a dubious move, the coach must react.
            tap("e1"); tap("e2")
            val after = waitPhase("FEEDBACK:3", "PLAYER_TURN:4")
            shot("05-coach")
            continueAfterFeedback(after)
            waitPhase("PLAYER_TURN:4")
            shot("06-next")

            press("Resign")
            shot("07-resign")
            press("Yes, resign")
            waitPhase("OVER")
            shot("08-summary")
            assertTrue(exists("Defeat"))

            press("Back")
            tab("Reviews")
            shot("09-reviews")
            tab("Coach")
            shot("10-coach")
        }
    }

    @Test
    fun solvePuzzlesFromThePack() {
        // A returning French player.
        context.getSharedPreferences("notchess", Context.MODE_PRIVATE).edit().clear()
            .putString("onboarded", "yes").putString("language", "fr").commit()
        AndroidServices.resetForTests()
        val pack = context.assets.open("puzzles/puzzles.csv").bufferedReader().useLines { PuzzleLibrary.parse(it) }
        assertTrue("the puzzle pack is in the APK", pack.size > 10_000)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            tab("Tactiques")
            var solved = 0
            var wrongShown = false
            repeat(6) { attempt ->
                if (solved == 2) return@repeat
                val id = waitStage("SOLVING").substringAfter(':')
                val puzzle = pack.puzzles.first { it.id == id }
                val black = puzzle.playerSide == Side.BLACK
                if (attempt == 0) shot("11-tactics")
                if (puzzle.solution.any { it.promotion != null }) {
                    // Promotions go through a piece picker: let the app play this one.
                    while (waitStage("SOLVING", "SOLVED").startsWith("SOLVING")) press("Solution")
                } else {
                    val wrong = puzzle.start.legalMoves.firstOrNull {
                        it != puzzle.solution.first() && it.promotion == null && !puzzle.start.play(it).isCheckmate
                    }
                    if (!wrongShown && wrong != null) {
                        tap(Squares.name(wrong.from), black); tap(Squares.name(wrong.to), black)
                        waitStage("WRONG")
                        shot("12-tactics-wrong")
                        press("Réessayer")
                        wrongShown = true
                    }
                    for (i in puzzle.solution.indices step 2) {
                        waitStage("SOLVING")
                        val move = puzzle.solution[i]
                        tap(Squares.name(move.from), black); tap(Squares.name(move.to), black)
                    }
                    waitStage("SOLVED")
                    solved++
                    shot("13-tactics-solved-$solved")
                }
                press("Puzzle suivant")
            }
            assertTrue("two puzzles solved by touch", solved == 2)
        }
    }

    private fun stage(): String = runCatching {
        compose.onNodeWithTag("puzzles").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    }.getOrNull() ?: "?"

    /** Waits for one of the puzzle stages and returns "STAGE:id". */
    private fun waitStage(vararg expected: String, timeoutMs: Long = 20_000): String {
        var seen = ""
        try {
            compose.waitUntil(timeoutMs) {
                seen = stage()
                expected.any { seen.startsWith("$it:") }
            }
        } catch (e: Throwable) {
            shot("failure-tactics-${expected.first()}")
            throw AssertionError("expected stage ${expected.joinToString(" or ")}, seen: $seen", e)
        }
        return seen
    }

    /** Taps a button, scrolling it on screen first if it is in a scrolling area. */
    private fun press(text: String) {
        val button = compose.onNode(hasText(text) and hasClickAction() and !isSelectable())
        runCatching { button.performScrollTo() }
        button.performClick()
        compose.waitForIdle()
    }

    /** Opens a tab of the bottom bar. */
    private fun tab(label: String) {
        compose.onNode(hasText(label) and isSelectable()).performClick()
        compose.waitForIdle()
    }

    private fun exists(text: String) = runCatching { compose.onNodeWithText(text).assertExists() }.isSuccess

    private fun phase(): String = runCatching {
        compose.onNodeWithTag("game").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    }.getOrNull() ?: "?"

    /** Waits for one of the phases ("PHASE" or "PHASE:moves") and returns it. */
    private fun waitPhase(vararg expected: String, timeoutMs: Long = 120_000): String {
        var seen = ""
        try {
            compose.waitUntil(timeoutMs) {
                seen = phase()
                expected.any { seen == it || seen.startsWith("$it:") }
            }
        } catch (e: Throwable) {
            shot("failure-${expected.first().replace(':', '-')}")
            throw AssertionError("expected phase ${expected.joinToString(" or ")}, seen: $seen", e)
        }
        return seen
    }

    private fun continueAfterFeedback(phase: String) {
        if (phase.startsWith("FEEDBACK") && exists("Continue")) {
            press("Continue")
        }
    }

    /** Taps a square (White at the bottom, unless [flipped]). */
    private fun tap(square: String, flipped: Boolean = false) {
        val board = compose.onNode(hasContentDescription("Chessboard") or hasContentDescription("Échiquier"))
        val size = board.fetchSemanticsNode().size
        val sq = size.width / 8f
        val file = square[0] - 'a'
        val rank = square[1] - '1'
        val col = if (flipped) 7 - file else file
        val row = if (flipped) rank else 7 - rank
        board.performTouchInput { click(Offset(col * sq + sq / 2, row * sq + sq / 2)) }
        compose.waitForIdle()
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(context.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
