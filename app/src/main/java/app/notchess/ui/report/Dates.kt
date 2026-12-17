package app.notchess.ui.report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import app.notchess.core.Language
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Calendar days from [from] to [to], by the phone's time zone (0 = the same day). */
fun daysBetween(from: Long, to: Long): Int {
    val zone = ZoneId.systemDefault()
    val a = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
    val b = Instant.ofEpochMilli(to).atZone(zone).toLocalDate()
    return ChronoUnit.DAYS.between(a, b).toInt()
}

/** "Today", "Yesterday", "Dec 12" or "Dec 12, 2025" (French: "Aujourd'hui", "12 déc."…). */
@Composable
@ReadOnlyComposable
fun shortDate(time: Long, now: Long): String {
    val language = LocalLanguage.current
    return when (daysBetween(time, now)) {
        0 -> tr("Today", "Aujourd'hui")
        1 -> tr("Yesterday", "Hier")
        else -> {
            val zone = ZoneId.systemDefault()
            val date = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
            val sameYear = date.year == Instant.ofEpochMilli(now).atZone(zone).year
            val pattern = when {
                language == Language.FRENCH && sameYear -> "d MMM"
                language == Language.FRENCH -> "d MMM yyyy"
                sameYear -> "MMM d"
                else -> "MMM d, yyyy"
            }
            val locale = if (language == Language.FRENCH) Locale.FRENCH else Locale.ENGLISH
            date.format(DateTimeFormatter.ofPattern(pattern, locale))
        }
    }
}

/** When a review comes back: "Due today", "Back tomorrow", "Back in 3 days"… */
@Composable
@ReadOnlyComposable
fun backText(dueAt: Long, now: Long): String {
    if (dueAt <= now) return tr("Due today", "À revoir aujourd'hui")
    val days = daysBetween(now, dueAt)
    return when {
        days <= 0 -> tr("Back later today", "Revient plus tard aujourd'hui")
        days == 1 -> tr("Back tomorrow", "Revient demain")
        else -> tr("Back in $days days", "Revient dans $days jours")
    }
}
