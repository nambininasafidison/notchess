package app.chesscoach.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ColorScheme = darkColorScheme(
    primary = Arcade.Cobalt,
    onPrimary = Arcade.Text,
    secondary = Arcade.Coral,
    onSecondary = Arcade.OnCoral,
    background = Arcade.Background,
    onBackground = Arcade.Text,
    surface = Arcade.Surface,
    onSurface = Arcade.Text,
    surfaceVariant = Arcade.Surface2,
    onSurfaceVariant = Arcade.Muted,
    outline = Arcade.Line,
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

@Composable
fun ChessCoachTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = AppTypography, content = content)
}
