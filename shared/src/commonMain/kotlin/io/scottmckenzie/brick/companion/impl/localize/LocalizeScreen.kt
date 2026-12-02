package io.scottmckenzie.brick.companion.impl.localize

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.applanguage.LanguageName
import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.TranslationListResultType
import io.scottmckenzie.brick.savedtranslation.TranslationWriteResultType

// What the localize screen's list of imported translations shows and what
// its rows do. Each action returns the text to show the user.
internal class LocalizeScreen(private val savedTranslations: SavedTranslations) {
    // The imported translations' languages.
    var languages by mutableStateOf<List<String>>(emptyList())
        private set

    suspend fun refreshLanguages(): ActionResultType = when (val list = savedTranslations.list()) {
        is TranslationListResultType.Found -> {
            languages = list.languages
            ActionResultType.Succeeded()
        }
        is TranslationListResultType.Failed -> {
            languages = emptyList()
            ActionResultType.Failed(DisplayText.Resource(Strings.localize_list_failed, listOf(list.message)))
        }
    }

    suspend fun select(language: String): ActionResultType = when (val set = savedTranslations.setActive(language)) {
        TranslationWriteResultType.Success ->
            ActionResultType.Succeeded(DisplayText.Resource(Strings.localize_selected, listOf(LanguageName.of(language))))
        is TranslationWriteResultType.Failed -> ActionResultType.Failed(
            DisplayText.Resource(Strings.localize_select_failed, listOf(LanguageName.of(language), set.message)),
        )
    }

    suspend fun selectDefault(): ActionResultType = when (val set = savedTranslations.setActive(null)) {
        TranslationWriteResultType.Success -> ActionResultType.Succeeded(DisplayText.Resource(Strings.localize_default_selected))
        is TranslationWriteResultType.Failed ->
            ActionResultType.Failed(DisplayText.Resource(Strings.localize_default_select_failed, listOf(set.message)))
    }

    suspend fun delete(language: String): ActionResultType {
        val deleted = savedTranslations.delete(language)
        val problems = listOfNotNull(refreshLanguages().message)
        return when (deleted) {
            TranslationWriteResultType.Success -> ActionResultType.Succeeded(
                DisplayText.Resource(Strings.localize_deleted, listOf(LanguageName.of(language))),
                problems,
            )
            is TranslationWriteResultType.Failed -> ActionResultType.Failed(
                DisplayText.Resource(Strings.localize_delete_failed, listOf(LanguageName.of(language), deleted.message)),
                problems,
            )
        }
    }
}
