package app.notchess.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import app.notchess.R
import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.notice.Notice
import app.notchess.core.notice.NoticeKind
import app.notchess.core.notice.NoticeSlot
import app.notchess.core.notice.NoticeTarget
import app.notchess.data.NoticePhone
import app.notchess.ui.PlayerProfile
import app.notchess.ui.art.noticeBadge
import app.notchess.ui.art.noticeBanner
import app.notchess.ui.art.noticeColor
import app.notchess.ui.journey.cast
import app.notchess.ui.theme.PagePalette
import java.util.Calendar
import kotlin.concurrent.thread

/**
 * Wakes the app at the hours of [NoticeSlot] and shows what it has to say, with a picture
 * drawn by the app. The alarms are inexact (no permission needed) and go off once: each one
 * sets the next.
 */
class AndroidNotices(private val context: Context, private val language: () -> Language) : NoticePhone {
    override val isAppOpen: Boolean get() = AndroidNotifications.isAppOpen

    override fun schedule(hours: Map<NoticeSlot, Int>) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        cancelFormerReminder(alarms)
        for (slot in NoticeSlot.entries) {
            val alarm = alarm(slot)
            val hour = hours[slot]
            if (hour == null) alarms.cancel(alarm) else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime(hour), alarm)
        }
    }

    override fun show(notice: Notice, player: PlayerProfile) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val chosen = language()
        manager.createNotificationChannel(
            NotificationChannel(channel(notice.kind), channelName(notice.kind).get(chosen), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val world = player.progress.currentWorld.number
        val palette = palette(context)
        val open = AndroidNotifications.openApp(context, ACTION_OPEN + notice.target.key)
        val text = notice.text.get(chosen)
        val notification = NotificationCompat.Builder(context, channel(notice.kind))
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(noticeColor(notice.picture, world).toArgb())
            .setContentTitle(notice.title.get(chosen))
            .setContentText(text)
            .setLargeIcon(noticeBadge(notice.picture, world, BADGE_PX, palette).asAndroidBitmap())
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(noticeBanner(notice.picture, world, player.cast, BANNER_PX, BANNER_PX / 2, palette).asAndroidBitmap())
                    .setSummaryText(text),
            )
            .setContentIntent(open)
            .addAction(0, notice.action.get(chosen), open)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setTimeoutAfter(if (notice.kind == NoticeKind.STREAK) nextTime(0) - System.currentTimeMillis() else LASTS_MS)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    override fun clear() {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    private fun alarm(slot: NoticeSlot): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, NoticeReceiver::class.java).setAction(ACTION_WAKE + slot.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** The one daily alarm of versions 2.4.0 and before, which Android keeps after an update. */
    private fun cancelFormerReminder(alarms: AlarmManager) {
        val former = PendingIntent.getBroadcast(
            context,
            0,
            Intent().setClassName(context, "app.notchess.platform.ReminderReceiver"),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarms.cancel(former)
        former.cancel()
    }

    companion object {
        /** An alarm: the slot follows. */
        const val ACTION_WAKE = "app.notchess.NOTICE."

        /** A tapped notification: the key of its screen follows. */
        const val ACTION_OPEN = "app.notchess.OPEN."

        const val NOTIFICATION_ID = 1

        private const val BANNER_PX = 960
        private const val BADGE_PX = 192

        /** One left there is gone before the next day's. */
        private const val LASTS_MS = 20L * 60 * 60 * 1000

        /** The screen asked for by [action], if it comes from one of these notifications. */
        fun target(action: String?): NoticeTarget? =
            if (action?.startsWith(ACTION_OPEN) == true) NoticeTarget.fromKey(action.removePrefix(ACTION_OPEN)) else null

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

        /** The colours of the phone, where the notification is shown, not those chosen for the app. */
        internal fun palette(context: Context): PagePalette {
            val night = when (context.getSystemService(UiModeManager::class.java)?.nightMode) {
                UiModeManager.MODE_NIGHT_YES -> true
                UiModeManager.MODE_NIGHT_NO -> false
                else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            }
            return if (night) PagePalette.DARK else PagePalette.LIGHT
        }

        /** Each kind has its channel, so that the phone's settings can tell them apart too. */
        private fun channel(kind: NoticeKind): String = if (kind == NoticeKind.DAILY) "training" else kind.key

        private fun channelName(kind: NoticeKind): LocalizedText = when (kind) {
            NoticeKind.DAILY -> LocalizedText("Daily reminder", "Rappel quotidien")
            NoticeKind.STREAK -> LocalizedText("Streak", "Série de jours")
            NoticeKind.REVIEWS -> LocalizedText("Reviews", "Révisions")
            NoticeKind.GOALS -> LocalizedText("Goals and encouragement", "Défis et encouragements")
            NoticeKind.WEEK -> LocalizedText("Your week", "Ta semaine")
        }
    }
}

/** Woken by the alarms, and by what makes Android forget or move them: a restart, an update, another time zone. */
class NoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notices = AndroidServices.get(context).notices
        notices.refresh()
        val name = intent.action.orEmpty().removePrefix(AndroidNotices.ACTION_WAKE)
        val slot = NoticeSlot.entries.firstOrNull { it.name == name } ?: return
        // The picture takes a moment to draw.
        val pending = goAsync()
        thread(name = "notice") {
            try {
                notices.wake(slot)
            } finally {
                pending.finish()
            }
        }
    }
}
