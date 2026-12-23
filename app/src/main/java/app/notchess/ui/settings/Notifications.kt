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
import app.notchess.data.NotificationAccess
import app.notchess.data.Reminders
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

/** The settings' notifications: the daily reminder, and new versions in a build that updates itself. */
@Composable
fun NotificationsSection(settings: SettingsRepository, reminders: Reminders, access: NotificationAccess, updates: UpdateRepository) {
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
        val reminding = settings.reminderEnabled && allowed
        ToggleRow(
            title = tr("Daily reminder", "Rappel quotidien"),
            detail = tr("One notification a day, never more.", "Une notification par jour, jamais plus."),
            checked = reminding,
            onChange = { enabled -> if (enabled) withAccess { settings.remind(true, reminders) } else settings.remind(false, reminders) },
            icon = ActionIcon.CALENDAR,
        )
        if (reminding) {
            HourPicker(
                hour = settings.reminderHour,
                onChange = { hour ->
                    settings.setReminder(true, hour)
                    reminders.schedule(true, hour)
                },
            )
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
        }
    }
}

/** Proposes the notifications once, to a player who has started: what they are, before the phone asks. */
@Composable
fun NotificationsSheet(
    visible: Boolean,
    settings: SettingsRepository,
    reminders: Reminders,
    access: NotificationAccess,
    updates: UpdateRepository,
) {
    val versions = updates.isEnabled && updates.automatic
    ArtSheet(visible, tag = "notifications-sheet", onDismiss = settings::markNotificationsProposed, picture = { chime() }) {
        SheetTitle(tr("Notifications", "Notifications"), tr("Keep your rhythm", "Garde le rythme"))
        val hour = settings.reminderHour.toString().padStart(2, '0') + ":00"
        SheetPoints(
            listOfNotNull(
                tr("A reminder to train, every day at $hour", "Un rappel chaque jour à $hour"),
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
                        settings.remind(true, reminders)
                        if (versions) updates.changeNotifies(true)
                    }
                }
            },
            dismiss = tr("No thanks", "Non merci"),
            onDismiss = settings::markNotificationsProposed,
        )
    }
}

private fun SettingsRepository.remind(enabled: Boolean, reminders: Reminders) {
    setReminder(enabled)
    reminders.schedule(enabled, reminderHour)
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
