package app.notchess.platform

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import app.notchess.R
import app.notchess.core.Language
import app.notchess.core.update.AppRelease
import app.notchess.data.UpdateNotices
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.iconBadge
import app.notchess.ui.theme.WorldColors
import kotlinx.coroutines.Job

/**
 * New versions while the app is closed: Android runs [UpdateCheckService] a few times a day,
 * when there is a network, and the notification opens the app on the new version.
 */
class AndroidUpdateNotices(private val context: Context, private val language: () -> Language) : UpdateNotices {
    override val isAllowed: Boolean get() = AndroidNotifications(context).isAllowed

    override val isAppOpen: Boolean get() = AndroidNotifications.isAppOpen

    override fun schedule(enabled: Boolean) {
        val jobs = context.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            jobs.cancel(JOB_ID)
            return
        }
        // Scheduling it again would put it off each time the app starts.
        if (jobs.getPendingJob(JOB_ID) != null) return
        val job = JobInfo.Builder(JOB_ID, ComponentName(context, UpdateCheckService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(PERIOD_MS)
            // Still there after a restart.
            .setPersisted(true)
            .build()
        runCatching { jobs.schedule(job) }
    }

    override fun post(release: AppRelease, quiet: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val chosen = language()
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, chosen.pick("New versions", "Nouvelles versions"), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val news = release.highlights[chosen].orEmpty().ifEmpty { listOf(chosen.pick("Tap to update.", "Appuie pour mettre à jour.")) }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(WorldColors.of(1).face.toArgb())
            .setLargeIcon(iconBadge(ActionIcon.ROCKET, world = 1, BADGE_PX, AndroidNotices.palette(context)).asAndroidBitmap())
            .setContentTitle(chosen.pick("Notchess ${release.version} is available", "Notchess ${release.version} est disponible"))
            .setContentText(news.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(news.joinToString("\n")))
            .setContentIntent(AndroidNotifications.openApp(context, ACTION_OPEN_UPDATE))
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setSilent(quiet)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    override fun cancel() {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    companion object {
        /** The app is opened by the notification. */
        const val ACTION_OPEN_UPDATE = "app.notchess.OPEN_UPDATE"

        private const val CHANNEL = "updates"
        private const val NOTIFICATION_ID = 2
        private const val BADGE_PX = 192
        private const val JOB_ID = 1

        /** Android moves it around; [app.notchess.core.update.UpdatePolicy] still looks once a day only. */
        private const val PERIOD_MS = 6L * 60 * 60 * 1000
    }
}

/** Run by Android while the app is closed; declared in the build that updates itself. */
class UpdateCheckService : JobService() {
    private var check: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val running = AndroidServices.get(this).updates.checkInBackground()
        check = running
        running.invokeOnCompletion { jobFinished(params, false) }
        return true
    }

    /** The network left, or Android needs the phone: the next run will do. */
    override fun onStopJob(params: JobParameters): Boolean {
        check?.cancel()
        return false
    }
}
