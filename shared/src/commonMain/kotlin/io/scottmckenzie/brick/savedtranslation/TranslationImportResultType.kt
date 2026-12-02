package io.scottmckenzie.brick.savedtranslation

import io.scottmckenzie.brick.directive.DirectiveProblemType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.userlocale.LocaleProblemType

sealed interface TranslationImportResultType {
    // The problems name the parts of the file that couldn't be used.
    data class Imported(
        val fileProblems: List<LocaleProblemType>,
        val directiveProblems: List<DirectiveProblemType>,
    ) : TranslationImportResultType

    data object NoLanguage : TranslationImportResultType

    data class Failed(val message: DisplayText) : TranslationImportResultType
}
