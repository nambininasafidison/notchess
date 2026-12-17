package app.notchess

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import app.notchess.platform.AndroidReminders
import app.notchess.platform.AndroidServices
import app.notchess.ui.NotchessApp
import app.notchess.ui.theme.NotchessTheme

class MainActivity : ComponentActivity() {
    private var permissionResult: ((Boolean) -> Unit)? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionResult?.invoke(granted)
        permissionResult = null
    }

    /** Asks for the notification permission (Android 13+), for the daily reminder. */
    fun requestNotificationPermission(onResult: (Boolean) -> Unit) {
        permissionResult = onResult
        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidReminders.currentActivity = java.lang.ref.WeakReference(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val services = AndroidServices.get(applicationContext)
        setContent {
            NotchessTheme {
                NotchessApp(services)
            }
        }
    }
}
