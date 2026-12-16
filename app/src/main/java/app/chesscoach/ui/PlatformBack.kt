package app.chesscoach.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

/** Bouton retour du téléphone. */
@Composable
fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}
