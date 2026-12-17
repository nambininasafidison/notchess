package app.notchess.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.notchess.ui.theme.Arcade
import app.notchess.ui.theme.ArcadeType

/**
 * What a move list shows before the first move. Only the moves scroll sideways: a sentence
 * wraps onto a second line, it never runs off the screen.
 */
@Composable
fun MoveListHint(text: String, minHeight: Dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().heightIn(min = minHeight), contentAlignment = Alignment.CenterStart) {
        Text(text, style = ArcadeType.BodySmall, color = Arcade.Muted)
    }
}
