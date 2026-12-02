package io.scottmckenzie.brick.savedtranslation

import io.scottmckenzie.brick.applanguage.AppLanguageSetting
import io.scottmckenzie.brick.directive.DirectiveExpander
import io.scottmckenzie.brick.directive.DirectiveProblemType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.TranslationType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.storage.FileDeleteResultType
import io.scottmckenzie.brick.storage.FileInfoResultType
import io.scottmckenzie.brick.storage.FileListResultType
import io.scottmckenzie.brick.storage.FileReadResultType
import io.scottmckenzie.brick.storage.FileStorage
import io.scottmckenzie.brick.storage.FileWriteResultType
import io.scottmckenzie.brick.storage.KeyValueStorage
import io.scottmckenzie.brick.storage.StoreGetResultType
import io.scottmckenzie.brick.storage.StoreWriteResultType
import io.scottmckenzie.brick.userlocale.LocaleFile
import io.scottmckenzie.brick.userlocale.LocaleFormat
import io.scottmckenzie.brick.userlocale.LocaleProblemType
import io.scottmckenzie.brick.userlocale.LocaleStringType
import io.scottmckenzie.brick.userlocale.PageKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val PREFIX = "translation-"
private const val EXTENSION = ".locale.md"

// Holds the language of the active translation; absent means none.
private const val ACTIVE_KEY = "savedtranslation.active"

// The platform's language setting when the active translation was chosen.
private const val SETTING_KEY = "savedtranslation.platform_setting"

private fun fileName(language: String) = "$PREFIX$language$EXTENSION"

private fun isTranslationFile(fileName: String) =
    fileName.startsWith(PREFIX) && fileName.endsWith(EXTENSION) &&
        fileName.length > PREFIX.length + EXTENSION.length

// The translations the user imported, one per language, kept in
// [fileStorage]. At most one is active, showing in place of the shipped
// text. [readEnglish] reads the English locale file, null when it can't.
// [platformSetting] is the platform's own per-app language setting, null when
// it has none. Each app root loads it for itself.
class SavedTranslations(
    private val fileStorage: FileStorage,
    private val keyValueStorage: KeyValueStorage,
    private val readEnglish: suspend () -> String?,
    private val platformSetting: AppLanguageSetting? = null,
) {
    private val mutex = Mutex()
    private val current = MutableStateFlow<SavedTranslationsStateType>(SavedTranslationsStateType.Loading)

    // The active translation's language and its file's info when last read.
    private var shown: Pair<String, FileInfoResultType>? = null

    val state: StateFlow<SavedTranslationsStateType> = current.asStateFlow()

    // Reads the active translation again only when it changed since the last
    // load, keeping what's loaded when that can't be told. Its problems were
    // shown when it was imported, so they're skipped here. Changing the
    // platform's setting makes the platform's language active instead.
    suspend fun load() = mutex.withLock {
        val language = when (val stored = keyValueStorage.get(ACTIVE_KEY)) {
            is StoreGetResultType.Found -> stored.value
            StoreGetResultType.Missing -> null
            is StoreGetResultType.Failed ->
                if (current.value is SavedTranslationsStateType.Loaded) return@withLock else null
        }
        if (language == null || settingChanged()) {
            if (language != null) clearActiveUnlocked()
            shown = null
            current.value = SavedTranslationsStateType.Loaded(null)
            return@withLock
        }
        val info = fileStorage.info(fileName(language))
        val last = shown
        if (last != null && last.first == language && (info == last.second || info is FileInfoResultType.Failed)) {
            return@withLock
        }
        val translation = when (val read = fileStorage.read(fileName(language))) {
            is FileReadResultType.Found -> build(read.contents)?.translation
            is FileReadResultType.Missing, is FileReadResultType.Failed -> null
        }
        shown = if (info is FileInfoResultType.Failed) null else language to info
        current.value = SavedTranslationsStateType.Loaded(translation)
    }


    // Stores [text] as the translation for its language, replacing any
    // stored before, and makes it active.
    suspend fun import(text: String): TranslationImportResultType = mutex.withLock {
        val built = build(text) ?: return@withLock TranslationImportResultType.NoLanguage
        val language = built.translation.language
        val written = fileStorage.write(fileName(language), text)
        if (written is FileWriteResultType.Failed) return@withLock TranslationImportResultType.Failed(written.message)
        when (val active = activateUnlocked(built.translation)) {
            TranslationWriteResultType.Success ->
                TranslationImportResultType.Imported(built.fileProblems, built.directiveProblems)
            is TranslationWriteResultType.Failed -> TranslationImportResultType.Failed(active.message)
        }
    }

    // Null makes no translation active.
    suspend fun setActive(language: String?): TranslationWriteResultType = mutex.withLock {
        if (language == null) return@withLock clearActiveUnlocked()
        val translation = when (val read = fileStorage.read(fileName(language))) {
            is FileReadResultType.Found -> build(read.contents)?.translation
                ?: return@withLock TranslationWriteResultType.Failed(DisplayText.Resource(Strings.localize_no_language))
            FileReadResultType.Missing -> return@withLock TranslationWriteResultType.Failed(
                DisplayText.Resource(Strings.saved_translation_missing, listOf(language)),
            )
            is FileReadResultType.Failed -> return@withLock TranslationWriteResultType.Failed(read.message)
        }
        activateUnlocked(translation)
    }

    // The languages of the stored translations.
    suspend fun list(): TranslationListResultType = mutex.withLock {
        when (val list = fileStorage.list()) {
            is FileListResultType.Found -> TranslationListResultType.Found(
                list.names.filter(::isTranslationFile)
                    .map { it.removePrefix(PREFIX).removeSuffix(EXTENSION) }
                    .sorted(),
            )
            is FileListResultType.Failed -> TranslationListResultType.Failed(list.message)
        }
    }

    // Deleting the active translation makes no translation active.
    suspend fun delete(language: String): TranslationWriteResultType = mutex.withLock {
        when (val active = keyValueStorage.get(ACTIVE_KEY)) {
            is StoreGetResultType.Found -> if (active.value == language) {
                val cleared = clearActiveUnlocked()
                if (cleared is TranslationWriteResultType.Failed) return@withLock cleared
            }
            StoreGetResultType.Missing -> {}
            is StoreGetResultType.Failed -> return@withLock TranslationWriteResultType.Failed(active.message)
        }
        when (val deleted = fileStorage.delete(fileName(language))) {
            FileDeleteResultType.Deleted, FileDeleteResultType.Missing -> TranslationWriteResultType.Success
            is FileDeleteResultType.Failed -> TranslationWriteResultType.Failed(deleted.message)
        }
    }

    // [translation] must already be stored.
    private suspend fun activateUnlocked(translation: TranslationType): TranslationWriteResultType {
        val language = translation.language
        platformSetting?.let {
            val saved = keyValueStorage.set(SETTING_KEY, it.read())
            if (saved is StoreWriteResultType.Failed) return TranslationWriteResultType.Failed(saved.message)
        }
        val set = keyValueStorage.set(ACTIVE_KEY, language)
        if (set is StoreWriteResultType.Failed) return TranslationWriteResultType.Failed(set.message)
        shown = fileStorage.info(fileName(language)).takeIf { it !is FileInfoResultType.Failed }?.let { language to it }
        current.value = SavedTranslationsStateType.Loaded(translation)
        return TranslationWriteResultType.Success
    }

    private suspend fun clearActiveUnlocked(): TranslationWriteResultType {
        val removed = keyValueStorage.remove(ACTIVE_KEY)
        if (removed is StoreWriteResultType.Failed) return TranslationWriteResultType.Failed(removed.message)
        shown = null
        current.value = SavedTranslationsStateType.Loaded(null)
        return TranslationWriteResultType.Success
    }

    // False when there's no platform setting, or its saved value can't be read.
    private suspend fun settingChanged(): Boolean {
        val setting = platformSetting ?: return false
        val saved = keyValueStorage.get(SETTING_KEY) as? StoreGetResultType.Found ?: return false
        return saved.value != setting.read()
    }


    // Null when [text] has no language.
    private suspend fun build(text: String): Built? {
        val read = LocaleFormat.read(text)
        val language = read.file.language ?: return null
        val english = readEnglish()?.let { LocaleFormat.read(it).file }
        val strings = english?.strings.orEmpty() + read.file.strings
        val expansion = DirectiveExpander.expand(LocaleFile(language, strings, english?.pages.orEmpty() + read.file.pages))
        val pages = expansion.pages.entries.associate { (path, page) -> PageKey.of(path) to LocaleStringType.Text(page) }
        return Built(
            translation = TranslationType(language, strings + pages),
            fileProblems = read.problems,
            directiveProblems = expansion.problems,
        )
    }

    private class Built(
        val translation: TranslationType,
        val fileProblems: List<LocaleProblemType>,
        val directiveProblems: List<DirectiveProblemType>,
    )
}
