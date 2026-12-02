package io.scottmckenzie.brick.savedtranslation

import io.scottmckenzie.brick.localization.TranslationType

sealed interface SavedTranslationsStateType {
    data object Loading : SavedTranslationsStateType

    // [translation] is the active one, null when none is active or it can't be read.
    data class Loaded(val translation: TranslationType?) : SavedTranslationsStateType
}
