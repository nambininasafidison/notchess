package app.notchess.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.notchess.core.coach.DayActivity
import app.notchess.core.coach.EngineLadder
import app.notchess.core.course.History
import app.notchess.core.notice.Notice
import app.notchess.core.notice.NoticeFacts
import app.notchess.core.notice.NoticeKind
import app.notchess.core.notice.NoticeLog
import app.notchess.core.notice.NoticePolicy
import app.notchess.core.notice.NoticeSlot
import app.notchess.core.notice.NoticeTarget
import app.notchess.core.review.GameKind
import app.notchess.ui.PlayerProfile
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** The phone's part of the notifications: it wakes the app at the hours asked for, and shows them. */
interface NoticePhone {
    /** The player is looking at the app: it says nothing then. */
    val isAppOpen: Boolean

    /** Has the phone call [NoticeRepository.wake] every day at these hours, and at no other. */
    fun schedule(hours: Map<NoticeSlot, Int>)

    /** Shows [notice] to [player], in place of an earlier one. */
    fun show(notice: Notice, player: PlayerProfile)

    /** Takes the notification away: the player is back. */
    fun clear()

    companion object {
        /** No notification (tests, previews). */
        val NONE: NoticePhone = object : NoticePhone {
            override val isAppOpen = true
            override fun schedule(hours: Map<NoticeSlot, Int>) = Unit
            override fun show(notice: Notice, player: PlayerProfile) = Unit
            override fun clear() = Unit
        }
    }
}

/**
 * The notifications that keep the player company: which ones are on, at what hour, and what
 * to say when the phone wakes the app (see [NoticePolicy]). Saved in a [KeyValueStore].
 */
class NoticeRepository(
    private val store: KeyValueStore,
    private val profiles: ProfileRepository,
    private val activity: ActivityRepository,
    private val history: GameHistoryRepository,
    private val phone: NoticePhone = NoticePhone.NONE,
    private val today: () -> LocalDate = LocalDate::now,
) {
    /** The kinds turned on (Compose state). */
    var enabled by mutableStateOf(load())
        private set

    /** The player's hour for them (0 to 23, local time). */
    var hour by mutableStateOf(store.get(KEY_HOUR)?.toIntOrNull()?.coerceIn(0, 23) ?: DEFAULT_HOUR)
        private set

    /** The screen a tapped notification asks for, until the app has opened it. */
    var request by mutableStateOf<NoticeTarget?>(null)
        private set

    fun change(kind: NoticeKind, on: Boolean) = save(if (on) enabled + kind else enabled - kind)

    fun turnOn() = save(NoticeKind.entries.toSet())

    fun changeHour(value: Int) {
        hour = value.coerceIn(0, 23)
        store.put(KEY_HOUR, hour.toString())
        refresh()
    }

    /** Has the phone wake the app at the right hours; it forgets them when it restarts or the app is stopped. */
    fun refresh() = phone.schedule(NoticePolicy.hours(enabled, hour))

    /** The phone wakes the app at [slot]: says what is worth it, if anything. */
    fun wake(slot: NoticeSlot) {
        if (phone.isAppOpen) return
        val log = NoticeLog.decode(store.get(KEY_LOG))
        val facts = facts()
        val notice = NoticePolicy.choose(slot, enabled, hour, facts, log) ?: return
        store.put(KEY_LOG, log.after(notice, facts.today).encode())
        phone.show(notice, profiles.profile)
    }

    /** The player is back in the app. */
    fun clear() = phone.clear()

    fun open(target: NoticeTarget) {
        request = target
    }

    fun opened() {
        request = null
    }

    /**
     * The days the player trained, today's included: the counters of the daily plan, and the
     * games they leave out (online, on the free board).
     */
    fun days(): List<DayActivity> {
        val days = (activity.history + activity.day).filter { it.isActive }.associateByTo(HashMap()) { it.day }
        val zone = ZoneId.systemDefault()
        history.games.filter { it.kind != GameKind.IMPORTED }
            .groupingBy { Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDate().toEpochDay() }
            .eachCount()
            .forEach { (day, games) ->
                val counted = days[day] ?: DayActivity(day)
                days[day] = counted.copy(games = maxOf(counted.games, games))
            }
        return days.values.sortedBy { it.day }
    }

    private fun facts(): NoticeFacts {
        val profile = profiles.profile
        val date = today().toEpochDay()
        return NoticeFacts(
            today = date,
            days = days(),
            plan = if (activity.day.day == date && activity.targets != null) activity.plan() else null,
            progress = profile.progress,
            reviewsDue = profile.reviewsDueAt(profiles.now()),
            elo = profile.elo,
            settled = !profile.isProvisional,
            opponentElo = EngineLadder.playable(profile.rating.nextOpponent),
            lastScore = history.games.firstOrNull { it.kind == GameKind.STOCKFISH || it.kind == GameKind.JOURNEY }?.playerScore,
            champion = History.champions.firstOrNull { it.id !in profile.historyDone },
        )
    }

    private fun save(kinds: Set<NoticeKind>) {
        enabled = kinds
        store.put(KEY_KINDS, kinds.joinToString(",") { it.key })
        refresh()
    }

    private fun load(): Set<NoticeKind> {
        val saved = store.get(KEY_KINDS)
        return when {
            saved != null -> saved.split(',').mapNotNull { key -> NoticeKind.entries.firstOrNull { it.key == key } }.toSet()
            // Before there were several kinds, the player had said yes to the daily reminder.
            store.get(KEY_REMINDER) == "on" -> NoticeKind.entries.toSet()
            else -> emptySet()
        }
    }

    companion object {
        const val DEFAULT_HOUR = 18
        private const val KEY_KINDS = "notices"
        private const val KEY_LOG = "notices_log"
        private const val KEY_REMINDER = "reminder"
        private const val KEY_HOUR = "reminder_hour"
    }
}
