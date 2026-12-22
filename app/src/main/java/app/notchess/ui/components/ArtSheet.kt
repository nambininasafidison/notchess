package app.notchess.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.notchess.ui.art.ArtBuilder
import app.notchess.ui.art.ArtPicture
import app.notchess.ui.art.ArtTones
import app.notchess.ui.theme.ArcadeType
import app.notchess.ui.theme.JourneyPalette
import app.notchess.ui.theme.WorldColors

/** Something proposed at the bottom of the screen, under a [picture]; a tap outside is a "no". */
@Composable
internal fun ArtSheet(
    visible: Boolean,
    palette: JourneyPalette,
    tag: String,
    onDismiss: () -> Unit,
    picture: ArtBuilder.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .testTag(tag)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(palette.sheet)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val colors = WorldColors.of(1)
                val page = palette.copy(page = palette.sheet)
                Box(Modifier.fillMaxWidth().background(ArtTones.sky(colors, page))) {
                    ArtPicture(colors, page, Modifier.fillMaxWidth().height(150.dp), picture)
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.lockedInk),
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
            }
        }
    }
}

@Composable
internal fun SheetTitle(label: String, title: String, palette: JourneyPalette) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = ArcadeType.Label, color = palette.accent)
        Text(title, style = ArcadeType.Headline, color = palette.ink)
    }
}

/** What is proposed, a line each. */
@Composable
internal fun SheetPoints(points: List<String>, palette: JourneyPalette) {
    if (points.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (point in points) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(AppIcons.Check, contentDescription = null, tint = palette.green, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Text(point, style = ArcadeType.Body, color = palette.inkSoft, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The player's choice: [accept], or [dismiss]. */
@Composable
internal fun SheetActions(
    accept: String,
    icon: ImageVector,
    onAccept: () -> Unit,
    dismiss: String,
    onDismiss: () -> Unit,
    palette: JourneyPalette,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ArcadeButton(accept, onClick = onAccept, icon = icon, modifier = Modifier.fillMaxWidth())
        QuietButton(dismiss, onClick = onDismiss, color = palette.well, contentColor = palette.ink, modifier = Modifier.fillMaxWidth())
    }
}
