package app.chesscoach

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Une vraie partie contre Stockfish, jouée au doigt : coup, réponse du moteur, retour du
 * coach, abandon, bilan, puis la révision. Les captures vont dans le dossier externe de l'app
 * (la CI les récupère).
 */
@RunWith(AndroidJUnit4::class)
class GameFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun playAGameWithTheCoach() {
        context.getSharedPreferences("chess_coach", Context.MODE_PRIVATE).edit().clear().commit()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            shot("01-parcours")

            compose.onNodeWithText("Jouer").performClick()
            compose.waitForIdle()
            shot("02-jouer")
            press("Jouer")

            waitPhase("PLAYER_TURN:0")
            shot("03-partie")

            // 1.e4, puis Stockfish répond.
            tap("e2"); tap("e4")
            continueAfterFeedback(waitPhase("PLAYER_TURN:2", "FEEDBACK:1"))
            waitPhase("PLAYER_TURN:2")
            shot("04-reponse")

            // 2.Re2 : un coup douteux, le coach doit réagir.
            tap("e1"); tap("e2")
            val after = waitPhase("FEEDBACK:3", "PLAYER_TURN:4")
            shot("05-coach")
            continueAfterFeedback(after)
            waitPhase("PLAYER_TURN:4")
            shot("06-suite")

            press("Abandon")
            shot("07-abandon")
            press("Abandonner")
            waitPhase("OVER")
            shot("08-bilan")
            assertTrue(exists("Défaite"))

            press("Retour")
            compose.onNodeWithText("Révisions").performClick()
            compose.waitForIdle()
            shot("09-revisions")
            compose.onNodeWithText("Coach").performClick()
            compose.waitForIdle()
            shot("10-coach")
        }
    }

    /** Touche un bouton, après l'avoir fait défiler à l'écran s'il est dans une zone qui défile. */
    private fun press(text: String) {
        val button = compose.onNode(hasText(text) and hasClickAction() and !isSelectable())
        runCatching { button.performScrollTo() }
        button.performClick()
        compose.waitForIdle()
    }

    private fun exists(text: String) = runCatching { compose.onNodeWithText(text).assertExists() }.isSuccess

    private fun phase(): String = runCatching {
        compose.onNodeWithTag("partie").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    }.getOrNull() ?: "?"

    /** Attend l'une des phases (« PHASE » ou « PHASE:coups ») et la renvoie. */
    private fun waitPhase(vararg expected: String, timeoutMs: Long = 120_000): String {
        var seen = ""
        try {
            compose.waitUntil(timeoutMs) {
                seen = phase()
                expected.any { seen == it || seen.startsWith("$it:") }
            }
        } catch (e: Throwable) {
            shot("echec-${expected.first().replace(':', '-')}")
            throw AssertionError("phase attendue ${expected.joinToString(" ou ")}, vue : $seen", e)
        }
        return seen
    }

    private fun continueAfterFeedback(phase: String) {
        if (phase.startsWith("FEEDBACK") && exists("Continuer")) {
            press("Continuer")
        }
    }

    /** Touche une case (Blancs en bas). */
    private fun tap(square: String) {
        val board = compose.onNodeWithContentDescription("Échiquier")
        val size = board.fetchSemanticsNode().size
        val sq = size.width / 8f
        val file = square[0] - 'a'
        val rank = square[1] - '1'
        board.performTouchInput { click(Offset(file * sq + sq / 2, (7 - rank) * sq + sq / 2)) }
        compose.waitForIdle()
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File(context.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
