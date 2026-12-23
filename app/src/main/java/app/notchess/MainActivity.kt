package app.notchess

import android.app.UiModeManager
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import app.notchess.core.online.LichessApi
import app.notchess.data.Appearance
import app.notchess.platform.AndroidNotices
import app.notchess.platform.AndroidNotifications
import app.notchess.platform.AndroidServices
import app.notchess.platform.AndroidUpdateNotices
import app.notchess.ui.NotchessApp
import app.notchess.ui.theme.NotchessTheme

class MainActivity : ComponentActivity() {
    private var permissionResult: ((Boolean) -> Unit)? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionResult?.invoke(granted)
        permissionResult = null
    }

    /** Asks for the notification permission (Android 13+). */
    fun requestNotificationPermission(onResult: (Boolean) -> Unit) {
        permissionResult = onResult
        notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidNotifications.currentActivity = java.lang.ref.WeakReference(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val services = AndroidServices.get(applicationContext)
        // Started by a notification, or by the browser at the end of the Lichess login (the app had been closed).
        if (savedInstanceState == null) handle(intent)
        setContent {
            val appearance = services.settings.appearance
            LaunchedEffect(appearance) { followAppearance(appearance) }
            NotchessTheme(appearance) {
                NotchessApp(services)
            }
        }
    }

    /** Android 12+: the launch screen, drawn before the app, follows the player's choice too. */
    private fun followAppearance(appearance: Appearance) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
            when (appearance) {
                Appearance.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                Appearance.LIGHT -> UiModeManager.MODE_NIGHT_NO
                Appearance.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }

    override fun onStart() {
        super.onStart()
        // The player is here: nothing left to remind them of, and the next times start from now.
        AndroidServices.get(applicationContext).notices.run {
            clear()
            refresh()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        // Reopened from the recent apps: this was already dealt with.
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (intent.action == AndroidUpdateNotices.ACTION_OPEN_UPDATE) AndroidServices.get(applicationContext).updates.open()
        AndroidNotices.target(intent.action)?.let { AndroidServices.get(applicationContext).notices.open(it) }
        handleLoginRedirect(intent)
    }

    /** The browser comes back from the Lichess login on [LichessApi.REDIRECT_URI]?code=…&state=…. */
    private fun handleLoginRedirect(intent: Intent) {
        val uri = intent.data ?: return
        if (uri.scheme != LichessApi.REDIRECT_SCHEME || uri.host != LichessApi.REDIRECT_HOST) return
        AndroidServices.get(applicationContext).lichessLogin.handleRedirect(uri.toString())
    }
}
