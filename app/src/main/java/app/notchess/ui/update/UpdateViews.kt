package app.notchess.ui.update

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.notchess.core.update.AppRelease
import app.notchess.data.UpdateCheck
import app.notchess.data.UpdateRepository
import app.notchess.data.UpdateStage
import app.notchess.ui.art.launch
import app.notchess.ui.components.AppIcons
import app.notchess.ui.components.ArcadeButton
import app.notchess.ui.components.ArtSheet
import app.notchess.ui.components.Panel
import app.notchess.ui.components.ProgressBar
import app.notchess.ui.components.QuietButton
import app.notchess.ui.components.SheetActions
import app.notchess.ui.components.SheetPoints
import app.notchess.ui.components.SheetTitle
import app.notchess.ui.i18n.LocalLanguage
import app.notchess.ui.i18n.tr
import app.notchess.ui.settings.ToggleRow
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.JourneyPalette

/** A new version of the app, at the bottom of the screen: what is new, and the player's choice. */
@Composable
fun UpdateSheet(updates: UpdateRepository, shown: Boolean, palette: JourneyPalette) {
    // Kept while the sheet slides away.
    var last by remember { mutableStateOf<AppRelease?>(null) }
    updates.release?.let { last = it }
    val visible = shown && updates.release != null
    LaunchedEffect(visible, updates.release) { if (visible) updates.seen() }
    ArtSheet(visible, palette, tag = "update-sheet", onDismiss = updates::later, picture = { launch() }) {
        val release = last ?: return@ArtSheet
        SheetTitle(tr("New version", "Nouvelle version"), "Notchess ${release.version}", palette)
        SheetPoints(release.highlights[LocalLanguage.current].orEmpty(), palette)
        Text(downloadNote(updates), style = ArcadeType.Caption, color = palette.muted)
        SheetActions(
            accept = if (updates.stage == UpdateStage.READY) tr("Install", "Installer") else tr("Update", "Mettre à jour"),
            icon = AppIcons.Download,
            onAccept = updates::update,
            dismiss = tr("Later", "Plus tard"),
            onDismiss = updates::later,
            palette = palette,
        )
    }
}

/** What accepting costs and what it keeps. */
@Composable
private fun downloadNote(updates: UpdateRepository): String {
    val kept = tr("Your progress is kept.", "Ta progression est conservée.")
    if (updates.stage == UpdateStage.READY) return tr("Already downloaded. $kept", "Déjà téléchargée. $kept")
    val size = LocalLanguage.current.formatSize(updates.remaining)
    return tr("$size to download. $kept", "$size à télécharger. $kept")
}

/** How the accepted update goes, over the tabs: downloading, ready to install, or stopped by the network. */
@Composable
fun UpdateBanner(updates: UpdateRepository, palette: JourneyPalette) {
    val stage = updates.stage
    val visible = updates.active && !updates.prompt && stage != UpdateStage.NONE && stage != UpdateStage.AVAILABLE
    AnimatedVisibility(visible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Row(
            Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .fillMaxWidth()
                .testTag("update-banner")
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface)
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when (stage) {
                        UpdateStage.READY -> tr("Update ready", "Mise à jour prête")
                        UpdateStage.FAILED -> tr("Update interrupted", "Mise à jour interrompue")
                        else -> tr("Downloading the update", "Téléchargement de la mise à jour")
                    },
                    style = ArcadeType.Label,
                    color = palette.ink,
                )
                if (stage == UpdateStage.DOWNLOADING) DownloadBar(updates, palette)
            }
            when (stage) {
                UpdateStage.READY -> BannerAction(tr("Install", "Installer"), palette, updates::install)
                UpdateStage.FAILED -> BannerAction(tr("Try again", "Réessayer"), palette, updates::update)
                else -> BannerAction(tr("Stop", "Arrêter"), palette, updates::stop)
            }
        }
    }
}

@Composable
private fun BannerAction(text: String, palette: JourneyPalette, onClick: () -> Unit) {
    QuietButton(text, onClick, height = 40.dp, color = palette.raised, contentColor = palette.ink)
}

@Composable
private fun DownloadBar(updates: UpdateRepository, palette: JourneyPalette) {
    val fraction by animateFloatAsState(updates.progress, label = "download")
    ProgressBar(fraction, color = Arcade.Coral, track = palette.locked)
}

/** The settings' "Updates": the version, a look for a newer one, and whether the app looks by itself. */
@Composable
fun UpdatesSection(updates: UpdateRepository, version: String) {
    val language = LocalLanguage.current
    val release = updates.release
    Panel {
        Text(tr("Updates", "Mises à jour"), style = ArcadeType.Label, color = Arcade.CobaltLight)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Notchess $version", style = ArcadeType.Strong, color = Arcade.Text)
                val size = language.formatSize(updates.remaining)
                Text(
                    when {
                        updates.check == UpdateCheck.CHECKING -> tr("Checking…", "Vérification…")
                        updates.stage == UpdateStage.DOWNLOADING -> tr("Downloading version ${release?.version}", "Téléchargement de la version ${release?.version}")
                        updates.stage == UpdateStage.READY -> tr("Version ${release?.version} is ready to install", "La version ${release?.version} est prête à installer")
                        updates.stage == UpdateStage.FAILED -> tr("Update interrupted, $size left", "Mise à jour interrompue, reste $size")
                        release != null -> tr("Version ${release.version} is available, $size", "La version ${release.version} est disponible, $size")
                        updates.check == UpdateCheck.UP_TO_DATE -> tr("You have the latest version", "Tu as la dernière version")
                        updates.check == UpdateCheck.FAILED -> tr("Could not check: is the phone online?", "Vérification impossible : le téléphone est-il connecté ?")
                        else -> tr("Installed version", "Version installée")
                    },
                    style = ArcadeType.Caption,
                    color = if (updates.check == UpdateCheck.UP_TO_DATE && release == null) Arcade.GreenLight else Arcade.Muted,
                )
            }
            if (release != null && updates.stage != UpdateStage.DOWNLOADING) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Arcade.Coral))
            }
        }
        when (updates.stage) {
            UpdateStage.NONE -> QuietButton(
                tr("Check for updates", "Rechercher une mise à jour"),
                onClick = updates::checkNow,
                icon = AppIcons.Restart,
                modifier = Modifier.fillMaxWidth(),
            )
            UpdateStage.DOWNLOADING -> {
                DownloadBar(updates, JourneyPalette.DARK)
                QuietButton(tr("Stop", "Arrêter"), onClick = updates::stop, modifier = Modifier.fillMaxWidth())
            }
            else -> ArcadeButton(
                when (updates.stage) {
                    UpdateStage.READY -> tr("Install", "Installer")
                    UpdateStage.FAILED -> tr("Try again", "Réessayer")
                    else -> tr("Update", "Mettre à jour")
                },
                onClick = updates::update,
                icon = AppIcons.Download,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ToggleRow(
            title = tr("Check automatically", "Vérifier automatiquement"),
            detail = tr("Once a day, without sending any data about you.", "Une fois par jour, sans envoyer de données sur toi."),
            checked = updates.automatic,
            onChange = updates::changeAutomatic,
        )
    }
}
