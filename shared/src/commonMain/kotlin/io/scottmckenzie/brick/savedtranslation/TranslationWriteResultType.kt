package io.scottmckenzie.brick.savedtranslation

import io.scottmckenzie.brick.localization.DisplayText

sealed interface TranslationWriteResultType {
    data object Success : TranslationWriteResultType
    data class Failed(val message: DisplayText) : TranslationWriteResultType
}
