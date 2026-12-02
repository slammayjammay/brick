package io.scottmckenzie.brick.savedtranslation

import io.scottmckenzie.brick.localization.DisplayText

sealed interface TranslationListResultType {
    data class Found(val languages: List<String>) : TranslationListResultType
    data class Failed(val message: DisplayText) : TranslationListResultType
}
