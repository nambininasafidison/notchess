package app.notchess.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import app.notchess.core.Language
import app.notchess.core.LocalizedText

/** Language of the screens, provided at the root of the app from the settings. */
val LocalLanguage = compositionLocalOf { Language.DEFAULT }

/** The text for the current language. Both versions sit side by side at the call site. */
@Composable
@ReadOnlyComposable
fun tr(english: String, french: String): String = LocalLanguage.current.pick(english, french)

/** A core [LocalizedText] in the current language. */
@Composable
@ReadOnlyComposable
fun LocalizedText.localized(): String = get(LocalLanguage.current)
