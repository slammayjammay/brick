package io.scottmckenzie.brick.companion.impl.localize

import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.directive.DirectiveProblemType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.TranslationImportResultType
import io.scottmckenzie.brick.userfiles.FileReadResultType
import io.scottmckenzie.brick.userfiles.PickedFile
import io.scottmckenzie.brick.userlocale.LocaleProblemType

// Stores a file the user picked as a translation and makes it active. A file
// with problems still imports, with its problems listed in the result.
internal object TranslationImport {
    private const val MAX_BYTES = 1024 * 1024

    suspend fun import(file: PickedFile, savedTranslations: SavedTranslations): ActionResultType {
        val text = when (val read = file.read(MAX_BYTES)) {
            is FileReadResultType.Read -> read.file.text
            is FileReadResultType.TooLarge ->
                return failed(DisplayText.Resource(Strings.localize_too_large, listOf(read.maxBytes / 1024)))
            is FileReadResultType.Failed -> return failed(read.message)
        }
        return when (val imported = savedTranslations.import(text)) {
            is TranslationImportResultType.Imported -> ActionResultType.Succeeded(
                message = DisplayText.Resource(Strings.localize_imported),
                problems = imported.fileProblems.map(::message) + imported.directiveProblems.map(::message),
            )
            is TranslationImportResultType.NoLanguage -> failed(DisplayText.Resource(Strings.localize_no_language))
            is TranslationImportResultType.Failed -> failed(imported.message)
        }
    }

    private fun failed(reason: DisplayText): ActionResultType =
        ActionResultType.Failed(DisplayText.Resource(Strings.localize_import_failed, listOf(reason)))

    private fun message(problem: LocaleProblemType): DisplayText = when (problem) {
        is LocaleProblemType.EmptyKey ->
            DisplayText.Resource(Strings.localize_problem_empty_key, listOf(problem.line))
        is LocaleProblemType.DuplicateKey ->
            DisplayText.Resource(Strings.localize_problem_duplicate_key, listOf(problem.line, problem.key))
        is LocaleProblemType.DuplicatePluralForm -> DisplayText.Resource(
            Strings.localize_problem_duplicate_plural_form,
            listOf(problem.line, problem.key, problem.category.name.lowercase()),
        )
        is LocaleProblemType.PluralWithoutOther ->
            DisplayText.Resource(Strings.localize_problem_plural_without_other, listOf(problem.line, problem.key))
    }

    private fun message(problem: DirectiveProblemType): DisplayText = when (problem) {
        is DirectiveProblemType.UnknownDirective ->
            DisplayText.Resource(Strings.localize_problem_unknown_directive, listOf(problem.page, problem.directive))
        is DirectiveProblemType.MissingPath ->
            DisplayText.Resource(Strings.localize_problem_missing_path, listOf(problem.page, problem.directive))
        is DirectiveProblemType.UnknownPage -> DisplayText.Resource(
            Strings.localize_problem_unknown_page,
            listOf(problem.page, problem.directive, problem.path),
        )
        is DirectiveProblemType.Loop ->
            DisplayText.Resource(Strings.localize_problem_loop, listOf(problem.page, problem.directive, problem.path))
    }
}
