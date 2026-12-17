package app.chesscoach.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

/** The phone's back button. */
@Composable
fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}
