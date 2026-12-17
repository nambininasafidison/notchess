package app.notchess

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Draws the launcher icon as the phone renders it, for the CI screenshots. */
@RunWith(AndroidJUnit4::class)
class IconTest {
    @Test
    fun drawTheLauncherIcon() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val icon = context.getDrawable(R.mipmap.ic_launcher)
        assertNotNull(icon)
        val size = 432
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        icon!!.setBounds(0, 0, size, size)
        icon.draw(Canvas(bitmap))
        val dir = File(context.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "00-icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
