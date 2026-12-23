package app.notchess.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.notchess.data.Appearance

private fun colorScheme(palette: PagePalette) = (if (palette.isLight) lightColorScheme() else darkColorScheme()).copy(
    primary = Arcade.Cobalt,
    onPrimary = Arcade.OnCobalt,
    secondary = Arcade.Coral,
    onSecondary = Arcade.OnCoral,
    background = palette.page,
    onBackground = palette.ink,
    surface = palette.surface,
    onSurface = palette.ink,
    surfaceVariant = palette.well,
    onSurfaceVariant = palette.muted,
    outline = palette.well,
    error = Arcade.Red,
)

private val AppTypography = Typography(
    displaySmall = ArcadeType.Display,
    headlineSmall = ArcadeType.Headline,
    titleLarge = ArcadeType.Title,
    titleMedium = ArcadeType.TitleSmall,
    bodyLarge = ArcadeType.Body,
    bodyMedium = ArcadeType.BodySmall,
    labelLarge = ArcadeType.Strong,
    labelMedium = ArcadeType.Label,
    labelSmall = ArcadeType.Caption,
)

/** The app in light or dark: the player's choice ([appearance]), or the phone's setting. */
@Composable
fun NotchessTheme(appearance: Appearance = Appearance.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (appearance) {
        Appearance.LIGHT -> false
        Appearance.DARK -> true
        Appearance.SYSTEM -> isSystemInDarkTheme()
    }
    // Set before anything below reads it, so that the whole app changes in one frame.
    val palette = remember(dark) { (if (dark) PagePalette.DARK else PagePalette.LIGHT).also { Arcade.palette = it } }
    MaterialTheme(colorScheme = remember(palette) { colorScheme(palette) }, typography = AppTypography, content = content)
}
