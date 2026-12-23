package app.notchess

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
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
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * First launch in English (the default): the welcome, a level picked, then a real game
 * against Stockfish played by touch: move, engine reply, a look back at the moves played,
 * resignation, the whole game analysed once it is over, then its report and the reviews.
 * Then, in French, puzzles from the real pack: a look back at the setup move, a wrong move,
 * the solution found, the next puzzle. Screenshots go to the app's external folder
 * (CI collects them).
 */
@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    /** Already allowed, the notifications are not proposed over the tabs after the first game. */
    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT < 33) return
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
    }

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

            // 1.e4, then Stockfish replies at once: nobody judges the move during the game.
            tap("e2"); tap("e4")
            waitPhase("PLAYER_TURN:2")
            shot("04-reply")

            // A look back at the start, then forward again: never past the last move.
            action("Previous"); action("Previous")
            waitMoves("shown=-1/2")
            shot("05-looking-back")
            action("Next"); action("Next")
            waitMoves("shown=live/2")

            // 2.Ke2: a dubious move; the coach says so after the game.
            tap("e1"); tap("e2")
            waitPhase("PLAYER_TURN:4")
            shot("06-next")

            // Resigning waits in the options, as on chess sites.
            action("Options")
            shot("07-options")
            press("Resign")
            shot("07-resign")
            press("Yes, resign")
            waitPhase("OVER")
            shot("08-summary")
            assertTrue(exists("Defeat"))

            // The whole game is analysed once, after the end.
            try {
                compose.waitUntil(180_000) {
                    // The report button comes with the saved game; "…" stays in the tiles until the analysis is in.
                    exists("Game report") && !exists("…") && !exists("Analysing the game", substring = true)
                }
            } catch (e: Throwable) {
                shot("failure-analysis")
                throw AssertionError("the game analysis did not finish", e)
            }
            assertTrue("the analysis worked", !exists("The analysis couldn't be completed."))
            shot("09-summary-analysed")

            // The report: its summary first, then the game move by move with the coach.
            press("Game report")
            waitReport("summary")
            shot("10-report")
            press("Review the game")
            waitReport("ply=-1/4")
            step("Next move")
            waitReport("ply=0/4")
            press("Next")
            waitReport("ply=1/4")
            shot("11-report-review")

            // Back to the summary, then out of the report.
            step("Back")
            waitReport("summary")
            step("Back")
            tab("Reviews")
            shot("12-reviews")
            tab("Coach")
            shot("13-coach")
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
            shot("20-tactics-home")
            press("Résoudre")
            var solved = 0
            var wrongShown = false
            repeat(6) { attempt ->
                if (solved == 2) return@repeat
                val id = waitStage("SOLVING").substringAfter(':')
                val puzzle = pack.puzzles.first { it.id == id }
                val black = puzzle.playerSide == Side.BLACK
                if (attempt == 0) {
                    shot("21-tactics")
                    // The setup move can be looked back at, not the solution.
                    action("Précédent")
                    waitMoves("shown=-1/1")
                    shot("22-tactics-looking-back")
                    action("Suivant")
                    waitMoves("shown=live/1")
                }
                if (puzzle.solution.any { it.promotion != null }) {
                    // Promotions go through a piece picker: let the app play this one.
                    while (waitStage("SOLVING", "SOLVED").startsWith("SOLVING")) action("Solution")
                } else {
                    val wrong = puzzle.start.legalMoves.firstOrNull {
                        it != puzzle.solution.first() && it.promotion == null && !puzzle.start.play(it).isCheckmate
                    }
                    if (!wrongShown && wrong != null) {
                        tap(Squares.name(wrong.from), black); tap(Squares.name(wrong.to), black)
                        waitStage("WRONG")
                        shot("23-tactics-wrong")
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
                    shot("24-tactics-solved-$solved")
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

    /** Opens a tab of the bottom bar (an icon alone, known by its name). */
    private fun tab(label: String) {
        compose.onNode(hasContentDescription(label) and isSelectable()).performClick()
        compose.waitForIdle()
    }

    private fun exists(text: String, substring: Boolean = false) =
        runCatching { compose.onNodeWithText(text, substring = substring).assertExists() }.isSuccess

    /** A tool of the bar under the board (an icon alone), by its name. */
    private fun action(label: String) {
        compose.onNode(hasContentDescription(label) and hasClickAction() and hasAnyAncestor(hasTestTag("actions"))).performClick()
        compose.waitForIdle()
    }

    /** Taps a button known by its description (an icon button). */
    private fun step(description: String) {
        compose.onNode(hasContentDescription(description) and hasClickAction()).performClick()
        compose.waitForIdle()
    }

    private fun stateOf(tag: String): String = runCatching {
        compose.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    }.getOrNull() ?: "?"

    /** Waits for the move list to show [expected] ("shown=live/2", "shown=-1/2"…). */
    private fun waitMoves(expected: String) = waitState("moves", expected)

    /** Waits for the report to show [expected] ("ply=3/4"…). */
    private fun waitReport(expected: String) = waitState("report", expected)

    private fun waitState(tag: String, expected: String, timeoutMs: Long = 20_000) {
        try {
            compose.waitUntil(timeoutMs) { stateOf(tag).startsWith(expected) }
        } catch (e: Throwable) {
            shot("failure-$tag")
            throw AssertionError("expected $tag $expected, seen: ${stateOf(tag)}", e)
        }
    }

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
