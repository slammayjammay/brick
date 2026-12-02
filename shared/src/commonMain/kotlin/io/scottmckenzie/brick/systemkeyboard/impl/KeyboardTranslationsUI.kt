package io.scottmckenzie.brick.systemkeyboard.impl

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import io.scottmckenzie.brick.uilocalization.TranslationUI

// Shows [content] in the active translation, and nothing until
// [translations] has loaded.
@Composable
internal fun KeyboardTranslationsUI(translations: KeyboardTranslations, content: @Composable () -> Unit) {
    val state = translations.state.collectAsState().value
    if (state is SavedTranslationsStateType.Loaded) {
        TranslationUI(state.translation, content)
    }
}
