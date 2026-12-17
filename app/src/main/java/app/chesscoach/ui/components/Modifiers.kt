package app.chesscoach.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Label read by TalkBack. */
fun Modifier.semanticsLabel(label: String): Modifier = semantics { contentDescription = label }

/** Colored strip along the top of a card. */
fun Modifier.topAccent(color: Color): Modifier = drawBehind {
    val h = 3.dp.toPx()
    drawRect(color, topLeft = Offset.Zero, size = Size(size.width, h))
}
