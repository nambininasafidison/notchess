package app.notchess.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Label read by TalkBack. */
fun Modifier.semanticsLabel(label: String): Modifier = semantics { contentDescription = label }
