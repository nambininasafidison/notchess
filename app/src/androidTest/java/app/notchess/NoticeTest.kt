package app.notchess

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.frenchSpacing
import app.notchess.core.notice.Notice
import app.notchess.core.notice.NoticeKind
import app.notchess.core.notice.NoticePicture
import app.notchess.core.notice.NoticeSlot
import app.notchess.core.notice.NoticeTarget
import app.notchess.platform.AndroidNotices
import app.notchess.platform.AndroidServices
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The notifications as the phone takes them: their picture, their words, their button, the alarms behind them. */
@RunWith(AndroidJUnit4::class)
class NoticeTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    private val phone by lazy { AndroidNotices(context) { Language.FRENCH } }

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT < 33) return
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun leaveNothingBehind() {
        phone.clear()
        phone.schedule(emptyMap())
    }

    @Test
    fun everyPictureIsShownWithItsWordsAndItsButton() {
        val player = AndroidServices.get(context).profiles.profile
        for (picture in NoticePicture.entries) {
            val title = frenchSpacing("Le boss du monde 2 t'attend (${picture.ordinal})")
            val text = frenchSpacing("Stockfish 769 : 2 victoires sur 3 ouvrent le monde 3, et la suite du Parcours.")
            phone.show(
                Notice(NoticeKind.GOALS, LocalizedText("", title), LocalizedText("", text), LocalizedText("", "Jouer"), NoticeTarget.PLAY, picture),
                player,
            )
            val shown = shown(title)
            assertNotNull("$picture is not shown", shown)
            assertEquals("Jouer", shown!!.actions.single().title.toString())
            assertNotNull("$picture has no icon", shown.getLargeIcon())
            instrumentation.runOnMainSync { draw(shown, picture, title, text) }
            // Android drops what comes too fast.
            Thread.sleep(300)
        }
        phone.clear()
        Thread.sleep(500)
        assertTrue(manager.activeNotifications.none { it.id == AndroidNotices.NOTIFICATION_ID })
    }

    /** The open notification, laid out by Android at the width of a phone: its words must be whole. */
    private fun draw(notification: Notification, picture: NoticePicture, title: String, text: String) {
        val density = context.resources.displayMetrics.density
        val parent = FrameLayout(context)
        val view = Notification.Builder.recoverBuilder(context, notification).createBigContentView().apply(context, parent)
        parent.addView(view)
        parent.measure(
            View.MeasureSpec.makeMeasureSpec((380 * density).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        parent.layout(0, 0, parent.measuredWidth, parent.measuredHeight)
        val bitmap = Bitmap.createBitmap(parent.width, parent.height, Bitmap.Config.ARGB_8888)
        parent.draw(Canvas(bitmap))
        val dir = File(context.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "40-notice-${picture.name.lowercase()}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        for (words in listOf(title, text)) {
            val line = texts(parent).firstOrNull { it.text.toString() == words && it.visibility == View.VISIBLE }
            assertNotNull("$picture does not say \"$words\"", line)
            val layout = line!!.layout
            assertEquals("$picture cuts \"$words\"", 0, layout.getEllipsisCount(layout.lineCount - 1))
        }
    }

    private fun texts(view: View): List<TextView> = when (view) {
        is TextView -> listOf(view)
        is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
        else -> emptyList()
    }

    private fun shown(title: String): Notification? {
        repeat(20) {
            manager.activeNotifications.map { it.notification }
                .firstOrNull { it.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() == title }
                ?.let { return it }
            Thread.sleep(150)
        }
        return null
    }

    @Test
    fun theAlarmsFollowTheSettings() {
        phone.schedule(mapOf(NoticeSlot.MAIN to 18, NoticeSlot.EVENING to 20))
        val waiting = alarms()
        assertTrue("no alarm at the player's hour", "MAIN" in waiting)
        assertTrue("no alarm in the evening", "EVENING" in waiting)
        assertTrue("an alarm nobody asked for", "SPARE" !in waiting)
        phone.schedule(emptyMap())
        assertEquals("an alarm is left", emptySet<String>(), alarms())
    }

    /** The slots Android will wake the app for. */
    private fun alarms(): Set<String> {
        val dump = instrumentation.uiAutomation.executeShellCommand("dumpsys alarm")
        val text = android.os.ParcelFileDescriptor.AutoCloseInputStream(dump).bufferedReader().use { it.readText() }
        // The alarms removed lately are listed after those still to come, in the same words.
        val pending = Regex("""tag=\*walarm\*:${Regex.escape(AndroidNotices.ACTION_WAKE)}([A-Z]+)""")
        return pending.findAll(text.substringBefore("Removal history:")).map { it.groupValues[1] }.toSet()
    }

    @Test
    fun aTapOpensItsScreen() {
        context.getSharedPreferences("notchess", Context.MODE_PRIVATE).edit().clear().putString("onboarded", "yes").commit()
        AndroidServices.resetForTests()
        val tap = Intent(context, MainActivity::class.java)
            .setAction(AndroidNotices.ACTION_OPEN + NoticeTarget.COACH.key)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ActivityScenario.launch<MainActivity>(tap).use {
            compose.waitUntil(20_000) { compose.onAllNodesWithText("Your coach").fetchSemanticsNodes().isNotEmpty() }
            assertNull(AndroidServices.get(context).notices.request)
        }
    }
}
