package app.notchess.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.notchess.core.notice.NoticeKind
import app.notchess.core.notice.NoticePolicy
import app.notchess.data.NoticeRepository
import app.notchess.data.NotificationAccess
import app.notchess.data.SettingsRepository
import app.notchess.data.UpdateRepository
import app.notchess.ui.PlatformResumeEffect
import app.notchess.ui.art.ActionIcon
import app.notchess.ui.art.ActionPicture
import app.notchess.ui.art.chime
import app.notchess.ui.components.ArtSheet
import app.notchess.ui.components.Panel
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.SectionLabel
import app.notchess.ui.components.SheetActions
import app.notchess.ui.components.SheetPoints
import app.notchess.ui.components.SheetTitle
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** The settings' notifications: each kind by itself, their hour, and new versions in a build that updates itself. */
@Composable
fun NotificationsSection(notices: NoticeRepository, access: NotificationAccess, updates: UpdateRepository) {
    var allowed by remember { mutableStateOf(access.isAllowed) }
    // The player wanted one, and the phone said no.
    var refused by remember { mutableStateOf(false) }
    PlatformResumeEffect {
        allowed = access.isAllowed
        if (allowed) refused = false
    }
    fun withAccess(change: () -> Unit) = access.request { granted ->
        allowed = granted
        refused = !granted
        if (granted) change()
    }

    Panel {
        SectionLabel(ActionIcon.BELL, tr("Notifications", "Notifications"))
        for (kind in NoticeKind.entries) {
            val words = noticeWords(kind)
            ToggleRow(
                title = words.title,
                detail = words.detail,
                checked = kind in notices.enabled && allowed,
                onChange = { on -> if (on) withAccess { notices.change(kind, true) } else notices.change(kind, false) },
                icon = words.icon,
            )
            // Just under the reminder, which it is first of all for.
            if (kind == NoticeKind.DAILY && allowed && notices.enabled.any { it in NoticePolicy.AT_MAIN_HOUR }) {
                HourPicker(notices.hour, notices::changeHour)
            }
        }
        if (updates.isEnabled) {
            ToggleRow(
                title = tr("New versions", "Nouvelles versions"),
                detail = tr("One notification per version.", "Une notification par version."),
                checked = updates.notifies && updates.automatic && allowed,
                onChange = { enabled -> if (enabled) withAccess { updates.changeNotifies(true) } else updates.changeNotifies(false) },
                icon = ActionIcon.ROCKET,
            )
        }
        if (refused) {
            Text(
                tr("Your phone blocks Notchess's notifications.", "Ton téléphone bloque les notifications de Notchess."),
                style = ArcadeType.Caption,
                color = Arcade.TextSoft,
            )
            QuietButton(
                tr("Open the phone's settings", "Ouvrir les réglages du téléphone"),
                onClick = access::openSettings,
                icon = ActionIcon.BELL,
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (allowed && notices.enabled.isNotEmpty()) {
            Text(
                tr("Never more than two reminders a day.", "Jamais plus de deux rappels par jour."),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
            )
        }
    }
}

private class NoticeSettingWords(val icon: ActionIcon, val title: String, val detail: String)

@Composable
private fun noticeWords(kind: NoticeKind): NoticeSettingWords = when (kind) {
    NoticeKind.DAILY -> NoticeSettingWords(
        ActionIcon.CALENDAR,
        tr("Daily reminder", "Rappel quotidien"),
        tr("What is left of your day's plan.", "Ce qu'il te reste du plan du jour."),
    )
    NoticeKind.STREAK -> NoticeSettingWords(
        ActionIcon.STREAK,
        tr("Streak", "Série de jours"),
        tr("In the evening, when it is about to end.", "Le soir, quand elle va s'arrêter."),
    )
    NoticeKind.REVIEWS -> NoticeSettingWords(
        ActionIcon.REVIEW,
        tr("Reviews", "Révisions"),
        tr("When positions are due.", "Quand des positions sont à revoir."),
    )
    NoticeKind.GOALS -> NoticeSettingWords(
        ActionIcon.VICTORY,
        tr("Goals and encouragement", "Défis et encouragements"),
        tr("A goal within reach, every other day at most.", "Un objectif à ta portée, un jour sur deux au plus."),
    )
    NoticeKind.WEEK -> NoticeSettingWords(
        ActionIcon.REPORT,
        tr("Your week", "Ta semaine"),
        tr("On Sundays, what you did.", "Le dimanche, ce que tu as accompli."),
    )
}

/** Proposes the notifications once, to a player who has started: what they are, before the phone asks. */
@Composable
fun NotificationsSheet(
    visible: Boolean,
    settings: SettingsRepository,
    notices: NoticeRepository,
    access: NotificationAccess,
    updates: UpdateRepository,
) {
    val versions = updates.isEnabled && updates.automatic
    ArtSheet(visible, tag = "notifications-sheet", onDismiss = settings::markNotificationsProposed, picture = { chime() }) {
        SheetTitle(tr("Notifications", "Notifications"), tr("Keep your rhythm", "Garde le rythme"))
        val hour = notices.hour.toString().padStart(2, '0') + ":00"
        SheetPoints(
            listOfNotNull(
                tr("A reminder of your day's plan at $hour", "Un rappel de ton plan du jour à $hour"),
                tr("Your streak, your reviews and goals within reach", "Ta série, tes révisions et des défis à ta portée"),
                if (versions) tr("New versions, as soon as they are out", "Les nouvelles versions, dès leur sortie") else null,
            ),
        )
        Text(tr("You can change this in the settings.", "Tu peux changer cela dans les réglages."), style = ArcadeType.Caption, color = Arcade.Muted)
        SheetActions(
            accept = tr("Turn on", "Activer"),
            icon = ActionIcon.BELL,
            onAccept = {
                settings.markNotificationsProposed()
                access.request { granted ->
                    if (granted) {
                        notices.turnOn()
                        if (versions) updates.changeNotifies(true)
                    }
                }
            },
            dismiss = tr("No thanks", "Non merci"),
            onDismiss = settings::markNotificationsProposed,
        )
    }
}

@Composable
private fun HourPicker(hour: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(tr("Every day at", "Chaque jour à"), style = ArcadeType.Body, color = Arcade.TextSoft, modifier = Modifier.weight(1f))
        StepButton(ActionIcon.LESS, tr("Earlier", "Plus tôt")) { onChange((hour + 23) % 24) }
        Text("${hour.toString().padStart(2, '0')}:00", style = ArcadeType.Title, color = Arcade.Text)
        StepButton(ActionIcon.MORE, tr("Later", "Plus tard")) { onChange((hour + 1) % 24) }
    }
}

@Composable
private fun StepButton(icon: ActionIcon, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Arcade.Surface2)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ActionPicture(icon, Modifier.size(20.dp))
    }
}
