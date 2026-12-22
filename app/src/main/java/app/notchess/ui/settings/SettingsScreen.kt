package app.notchess.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.notchess.core.Language
import app.notchess.core.play.PremoveMode
import app.notchess.data.Appearance
import app.notchess.data.Reminders
import app.notchess.data.SettingsRepository
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.Panel
import app.notchess.ui.components.RoundIconButton
import app.notchess.ui.i18n.tr
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/** The player's settings. */
@Composable
fun SettingsScreen(
    settings: SettingsRepository,
    reminders: Reminders,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    /** The "Accounts" section (Lichess, chess.com). */
    accounts: @Composable () -> Unit = {},
    /** The "Updates" section, in a build that updates itself. */
    updates: @Composable () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Arcade.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIconButton(AppIcons.Back, tr("Back", "Retour"), onBack)
            Text(tr("Settings", "Réglages"), style = ArcadeType.Headline, color = Arcade.Text)
        }

        Panel {
            Text(tr("Language", "Langue"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            for (language in Language.entries) {
                LanguageOption(
                    language = language,
                    selected = language == settings.language,
                    onSelect = { settings.selectLanguage(language) },
                )
            }
            Text(
                tr(
                    "Moves are written with the pieces' letters of the chosen language.",
                    "Les coups s'écrivent avec les lettres des pièces de la langue choisie.",
                ),
                style = ArcadeType.Caption,
                color = Arcade.Muted,
            )
        }

        Panel {
            Text(tr("Board", "Échiquier"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            ToggleRow(
                title = tr("Sounds", "Sons"),
                detail = tr("Moves, captures and the coach's answers.", "Coups, prises et réponses du coach."),
                checked = settings.soundsEnabled,
                onChange = settings::setSounds,
            )
            ToggleRow(
                title = tr("Coordinates", "Coordonnées"),
                detail = tr("Files and ranks along the board.", "Colonnes et rangées au bord de l'échiquier."),
                checked = settings.showCoordinates,
                onChange = settings::setCoordinates,
            )
            PremoveSetting(settings.premoveMode, settings::selectPremoveMode)
        }

        Panel {
            Text(tr("Appearance", "Apparence"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            ChoiceSetting(
                title = tr("Journey", "Parcours"),
                detail = tr("The map of the worlds, light or dark.", "La carte des mondes, claire ou sombre."),
                options = Appearance.entries,
                selected = settings.appearance,
                tag = "appearance",
                label = { option ->
                    when (option) {
                        Appearance.SYSTEM -> tr("System", "Système")
                        Appearance.LIGHT -> tr("Light", "Clair")
                        Appearance.DARK -> tr("Dark", "Sombre")
                    }
                },
                onSelect = settings::selectAppearance,
            )
        }

        Panel {
            Text(tr("Daily reminder", "Rappel quotidien"), style = ArcadeType.Label, color = Arcade.CobaltLight)
            ToggleRow(
                title = tr("Remind me to train", "Me rappeler de m'entraîner"),
                detail = tr("One notification a day, never more.", "Une notification par jour, jamais plus."),
                checked = settings.reminderEnabled,
                onChange = { enabled ->
                    if (!enabled) {
                        settings.setReminder(false)
                        reminders.schedule(false, settings.reminderHour)
                    } else {
                        reminders.requestPermission { granted ->
                            settings.setReminder(granted)
                            reminders.schedule(granted, settings.reminderHour)
                        }
                    }
                },
            )
            if (settings.reminderEnabled) {
                HourPicker(
                    hour = settings.reminderHour,
                    onChange = { hour ->
                        settings.setReminder(true, hour)
                        reminders.schedule(true, hour)
                    },
                )
            }
        }

        accounts()
        updates()

        Panel {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button, onClick = onOpenAbout)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr("About Notchess", "À propos de Notchess"), style = ArcadeType.Strong, color = Arcade.Text)
                    Text(
                        tr("Credits, licenses and privacy", "Crédits, licences et confidentialité"),
                        style = ArcadeType.Caption,
                        color = Arcade.Muted,
                    )
                }
                Icon(AppIcons.ChevronRight, contentDescription = null, tint = Arcade.Muted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Moves played in advance, while the opponent thinks: none, one, or several in a row. */
@Composable
private fun PremoveSetting(mode: PremoveMode, onSelect: (PremoveMode) -> Unit) {
    ChoiceSetting(
        title = tr("Premoves", "Coups anticipés"),
        detail = tr("Play your next moves while the opponent thinks.", "Joue tes prochains coups pendant que l'adversaire réfléchit."),
        options = PremoveMode.entries,
        selected = mode,
        tag = "premove-mode",
        label = { option ->
            when (option) {
                PremoveMode.OFF -> tr("Off", "Désactivés")
                PremoveMode.SINGLE -> tr("One move", "Un coup")
                PremoveMode.MULTIPLE -> tr("Several", "Plusieurs")
            }
        },
        onSelect = onSelect,
    )
}

/** A setting with a few choices side by side. */
@Composable
private fun <T> ChoiceSetting(
    title: String,
    detail: String,
    options: List<T>,
    selected: T,
    tag: String,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        Column {
            Text(title, style = ArcadeType.Strong, color = Arcade.Text)
            Text(detail, style = ArcadeType.Caption, color = Arcade.Muted)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Arcade.Surface2)
                .padding(4.dp)
                .testTag(tag),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (option in options) {
                val isSelected = option == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) Arcade.CobaltDeep else Color.Transparent)
                        .semantics { this.selected = isSelected }
                        .clickable(role = Role.RadioButton) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label(option), style = ArcadeType.Label, color = if (isSelected) Arcade.Text else Arcade.TextSoft, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LanguageOption(language: Language, selected: Boolean, onSelect: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(if (selected) Arcade.CobaltDeep else Arcade.Surface2)
            .semantics { this.selected = selected }
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(language.nativeName, style = ArcadeType.Strong, color = Arcade.Text, modifier = Modifier.weight(1f))
        Text(
            if (language == Language.FRENCH) "Cf3" else "Nf3",
            style = ArcadeType.Label,
            color = Arcade.Muted,
        )
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (selected) Icon(AppIcons.Check, contentDescription = null, tint = Arcade.GreenLight, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
internal fun ToggleRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val on = tr("On", "Activé")
    val off = tr("Off", "Désactivé")
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { stateDescription = if (checked) on else off }
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = ArcadeType.Strong, color = Arcade.Text)
            Text(detail, style = ArcadeType.Caption, color = Arcade.Muted)
        }
        Switch(checked)
    }
}

/** A pill switch in the arcade colors. */
@Composable
private fun Switch(checked: Boolean) {
    val track by animateColorAsState(if (checked) Arcade.Coral else Arcade.Surface2, label = "track")
    val knob by animateDpAsState(if (checked) 22.dp else 2.dp, label = "knob")
    Box(
        Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(track),
    ) {
        Box(
            Modifier
                .padding(start = knob, top = 2.dp)
                .size(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Arcade.Text),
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
        StepButton("−", tr("Earlier", "Plus tôt")) { onChange((hour + 23) % 24) }
        Text("${hour.toString().padStart(2, '0')}:00", style = ArcadeType.Title, color = Arcade.Text)
        StepButton("+", tr("Later", "Plus tard")) { onChange((hour + 1) % 24) }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Arcade.Surface2)
            .semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = ArcadeType.Title, color = Arcade.Text)
    }
}
