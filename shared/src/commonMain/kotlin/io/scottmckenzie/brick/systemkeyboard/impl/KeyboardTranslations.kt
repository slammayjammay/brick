package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// The translation the keyboard shows, checked again each time the keyboard
// starts to catch changes made outside the keyboard.
internal class KeyboardTranslations(
    private val savedTranslations: SavedTranslations,
    private val scope: CoroutineScope,
) {
    val state: StateFlow<SavedTranslationsStateType> get() = savedTranslations.state

    // Called when a field gains focus.
    fun start() {
        scope.launch { savedTranslations.load() }
    }
}
