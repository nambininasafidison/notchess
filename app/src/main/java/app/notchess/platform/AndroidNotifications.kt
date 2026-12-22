package app.notchess.platform

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import app.notchess.MainActivity
import app.notchess.data.NotificationAccess
import java.lang.ref.WeakReference

/** The phone's word on the app's notifications; Android 13 and later ask the player first. */
class AndroidNotifications(private val context: Context) : NotificationAccess {
    override val isAvailable = true

    override val isAllowed: Boolean get() = NotificationManagerCompat.from(context).areNotificationsEnabled()

    override fun request(onResult: (Boolean) -> Unit) {
        val activity = currentActivity?.get()
        if (isAllowed || activity == null || Build.VERSION.SDK_INT < 33) {
            onResult(isAllowed)
            return
        }
        activity.requestNotificationPermission(onResult)
    }

    override fun openSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    companion object {
        /** The app's activity, to ask for permissions. */
        @Volatile
        var currentActivity: WeakReference<MainActivity>? = null

        /** The player is looking at the app. */
        val isAppOpen: Boolean
            get() = currentActivity?.get()?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED) == true

        /** What a tap on a notification does: the app comes to the front, told why by [action]. */
        fun openApp(context: Context, action: String? = null): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
