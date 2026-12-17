package app.notchess.platform

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import app.notchess.MainActivity
import app.notchess.R
import app.notchess.data.Reminders
import java.lang.ref.WeakReference
import java.util.Calendar

/**
 * The daily reminder: an inexact daily alarm (no exact-alarm permission needed) that
 * posts a notification in the player's language. Rescheduled after a reboot.
 */
class AndroidReminders(private val context: Context) : Reminders {
    override val needsPermission: Boolean
        get() = Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    override fun requestPermission(onResult: (Boolean) -> Unit) {
        val activity = currentActivity?.get()
        if (activity == null || !needsPermission) {
            onResult(!needsPermission)
            return
        }
        activity.requestNotificationPermission(onResult)
    }

    override fun schedule(enabled: Boolean, hour: Int) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = pendingIntent(context)
        alarms.cancel(intent)
        if (!enabled) return
        alarms.setInexactRepeating(AlarmManager.RTC_WAKEUP, nextTime(hour), AlarmManager.INTERVAL_DAY, intent)
    }

    companion object {
        private const val CHANNEL = "training"
        private const val NOTIFICATION_ID = 1

        /** The visible activity, to ask for permissions. */
        @Volatile
        var currentActivity: WeakReference<MainActivity>? = null

        private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** Next time it is [hour]:00, today or tomorrow. */
        fun nextTime(hour: Int, now: Calendar = Calendar.getInstance()): Long {
            val next = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!next.after(now)) next.add(Calendar.DAY_OF_YEAR, 1)
            return next.timeInMillis
        }

        /** Posts the reminder now. */
        fun notify(context: Context) {
            val services = AndroidServices.get(context)
            val language = services.settings.language
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    language.pick("Daily training", "Entraînement du jour"),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
            val due = services.profiles.profile.reviewsDue
            val text = when {
                due > 0 -> language.pick(
                    "$due position${if (due > 1) "s" else ""} to review, then your next step. Five minutes is enough.",
                    "$due position${if (due > 1) "s" else ""} à revoir, puis ta prochaine étape. Cinq minutes suffisent.",
                )
                else -> language.pick(
                    "Your next step is waiting. Five minutes is enough.",
                    "Ta prochaine étape t'attend. Cinq minutes suffisent.",
                )
            }
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = android.app.Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(language.pick("Time to train", "C'est l'heure de t'entraîner"))
                .setContentText(text)
                .setStyle(android.app.Notification.BigTextStyle().bigText(text))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            runCatching { manager.notify(NOTIFICATION_ID, notification) }
        }

    }
}

/** Fires once a day; also reschedules the reminder after a reboot or an app update. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = AndroidServices.get(context).settings
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED ->
                AndroidReminders(context).schedule(settings.reminderEnabled, settings.reminderHour)
            else -> if (settings.reminderEnabled) AndroidReminders.notify(context)
        }
    }
}
