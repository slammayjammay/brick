package io.scottmckenzie.brick.uilocalization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import io.scottmckenzie.brick.localization.TranslationType
import io.scottmckenzie.brick.uilocalization.impl.TranslationText

// Shows [content] with [translation] in place of the shipped text, or the
// shipped text when [translation] is null.
@Composable
fun TranslationUI(translation: TranslationType?, content: @Composable () -> Unit) {
    val text = remember(translation) { translation?.let(::TranslationText) }
    CompositionLocalProvider(Localized.translation provides text) {
        content()
    }
}
