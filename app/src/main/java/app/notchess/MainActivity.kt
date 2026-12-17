package app.notchess

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import app.notchess.core.online.LichessApi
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
        // Started by the browser at the end of the Lichess login (the app had been closed).
        if (savedInstanceState == null) handleLoginRedirect(intent)
        setContent {
            NotchessTheme {
                NotchessApp(services)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLoginRedirect(intent)
    }

    /** The browser comes back from the Lichess login on [LichessApi.REDIRECT_URI]?code=…&state=…. */
    private fun handleLoginRedirect(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != LichessApi.REDIRECT_SCHEME || uri.host != LichessApi.REDIRECT_HOST) return
        // Reopened from the recent apps: this answer was already used.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        AndroidServices.get(applicationContext).lichessLogin.handleRedirect(uri.toString())
    }
}
