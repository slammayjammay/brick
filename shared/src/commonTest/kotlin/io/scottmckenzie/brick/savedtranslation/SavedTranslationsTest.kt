package io.scottmckenzie.brick.savedtranslation

import io.scottmckenzie.brick.directive.DirectiveProblemType
import io.scottmckenzie.brick.applanguage.AppLanguageSetting
import io.scottmckenzie.brick.localization.TranslationType
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import io.scottmckenzie.brick.userlocale.LocaleProblemType
import io.scottmckenzie.brick.userlocale.LocaleStringType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SavedTranslationsTest {

    private val storage = FileStorageFake()
    private val store = KeyValueStorageFake()
    private val english = "@@ language\nen\n\n@@ button_apply\nApply\n\n@@ button_cancel\nCancel\n\n@@ help.md\nHelp\n\n@@ shared/note.md\nNote\n"

    private class SettingFake(var value: String) : AppLanguageSetting {
        override fun read(): String = value
    }

    private fun SavedTranslations.loaded(): TranslationType? =
        assertIs<SavedTranslationsStateType.Loaded>(state.value).translation

    private fun TranslationType.text(key: String): String? = (strings[key] as? LocaleStringType.Text)?.text

    @Test
    fun `starts loading`() {
        assertIs<SavedTranslationsStateType.Loading>(SavedTranslations(storage, store, { english }).state.value)
    }

    @Test
    fun `nothing stored loads as no translation`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.load()
        assertNull(savedTranslations.loaded())
    }

    @Test
    fun `import makes the translation active and keeps it active for the next load`() = runTest {
        val first = SavedTranslations(storage, store, { english })
        assertIs<TranslationImportResultType.Imported>(first.import("@@ language\nde\n\n@@ button_apply\nAnwenden\n"))
        assertEquals("Anwenden", first.loaded()?.text("button_apply"))

        val second = SavedTranslations(storage, store, { english })
        second.load()
        assertEquals("de", second.loaded()?.language)
        assertEquals("Anwenden", second.loaded()?.text("button_apply"))
    }

    @Test
    fun `file without a language is rejected and not stored`() = runTest {
        assertIs<TranslationImportResultType.NoLanguage>(SavedTranslations(storage, store, { english }).import("@@ button_apply\nAnwenden\n"))
        assertTrue(storage.files.isEmpty())
    }

    @Test
    fun `failed write is reported`() = runTest {
        storage.failWrites = true
        assertIs<TranslationImportResultType.Failed>(SavedTranslations(storage, store, { english }).import("@@ language\nde\n"))
    }

    @Test
    fun `pages are kept under their string resource with directives expanded`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.import(
            "@@ language\nde\n\n@@ tutorial/intro.md\nHallo <%RenderContent path=\"shared/note.md\"%>\n\n@@ shared/note.md\nNotiz\n",
        )
        assertEquals("Hallo Notiz", savedTranslations.loaded()?.text("content_tutorial_intro"))
    }

    @Test
    fun `a string or page the file lacks comes from English`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.import("@@ language\nde\n\n@@ button_apply\nAnwenden\n")
        assertEquals("Anwenden", savedTranslations.loaded()?.text("button_apply"))
        assertEquals("Cancel", savedTranslations.loaded()?.text("button_cancel"))
        assertEquals("Help", savedTranslations.loaded()?.text("content_help"))
    }

    @Test
    fun `directive naming a page the file lacks uses the English page`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.import("@@ language\nde\n\n@@ page.md\nHallo <%RenderContent path=\"shared/note.md\"%>\n")
        assertEquals("Hallo Note", savedTranslations.loaded()?.text("content_page"))
    }

    @Test
    fun `without English the file is used alone`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { null })
        savedTranslations.import("@@ language\nde\n\n@@ button_apply\nAnwenden\n")
        assertEquals("Anwenden", savedTranslations.loaded()?.text("button_apply"))
        assertNull(savedTranslations.loaded()?.text("button_cancel"))
    }

    @Test
    fun `directive naming a page neither the file nor English has is a problem`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        val result = savedTranslations.import("@@ language\nde\n\n@@ page.md\n<%RenderContent path=\"none.md\"%>\n")
        val imported = assertIs<TranslationImportResultType.Imported>(result)
        assertIs<DirectiveProblemType.UnknownPage>(imported.directiveProblems.single())
        assertEquals("<%RenderContent path=\"none.md\"%>", savedTranslations.loaded()?.text("content_page"))
    }

    @Test
    fun `problems in the file are reported and the rest is used`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        val result = savedTranslations.import("@@ language\nde\n\n@@ button_apply\nA\n\n@@ button_apply\nB\n")
        val imported = assertIs<TranslationImportResultType.Imported>(result)
        assertIs<LocaleProblemType.DuplicateKey>(imported.fileProblems.single())
        assertEquals("A", savedTranslations.loaded()?.text("button_apply"))
    }

    @Test
    fun `load reads the file again once it changed`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.import("@@ language\nde\n\n@@ button_apply\nAnwenden\n")
        SavedTranslations(storage, store, { english }).import("@@ language\nde\n\n@@ button_apply\nUbernehmen\n")
        savedTranslations.load()
        assertEquals("Ubernehmen", savedTranslations.loaded()?.text("button_apply"))
    }

    @Test
    fun `load keeps what it has while the file is unchanged`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.import("@@ language\nde\n\n@@ button_apply\nAnwenden\n")
        val before = savedTranslations.loaded()
        savedTranslations.load()
        assertSame(before, savedTranslations.loaded())
    }

    @Test
    fun `load keeps what it has when the file can't be checked`() = runTest {
        val savedTranslations = SavedTranslations(storage, store, { english })
        savedTranslations.import("@@ language\nde\n\n@@ button_apply\nAnwenden\n")
        storage.failAll = true
        savedTranslations.load()
        assertEquals("Anwenden", savedTranslations.loaded()?.text("button_apply"))
    }

    @Test
    fun `list has each imported language once`() = runTest {
        val saved = SavedTranslations(storage, store, { english })
        saved.import("@@ language\nes\n")
        saved.import("@@ language\nde\n")
        saved.import("@@ language\nde\n")
        assertEquals(listOf("de", "es"), assertIs<TranslationListResultType.Found>(saved.list()).languages)
    }

    @Test
    fun `set active switches between imported translations and back to none`() = runTest {
        val saved = SavedTranslations(storage, store, { english })
        saved.import("@@ language\nde\n")
        saved.import("@@ language\nes\n")
        assertEquals(TranslationWriteResultType.Success, saved.setActive("de"))
        assertEquals("de", saved.loaded()?.language)
        assertEquals(TranslationWriteResultType.Success, saved.setActive(null))
        assertNull(saved.loaded())

        val next = SavedTranslations(storage, store, { english })
        next.load()
        assertNull(next.loaded())
    }

    @Test
    fun `set active fails for a language not imported`() = runTest {
        assertIs<TranslationWriteResultType.Failed>(SavedTranslations(storage, store, { english }).setActive("de"))
    }

    @Test
    fun `deleting the active translation makes none active`() = runTest {
        val saved = SavedTranslations(storage, store, { english })
        saved.import("@@ language\nde\n")
        assertEquals(TranslationWriteResultType.Success, saved.delete("de"))
        assertNull(saved.loaded())
        assertEquals(emptyList(), assertIs<TranslationListResultType.Found>(saved.list()).languages)
    }

    @Test
    fun `deleting another translation keeps the active one`() = runTest {
        val saved = SavedTranslations(storage, store, { english })
        saved.import("@@ language\nes\n")
        saved.import("@@ language\nde\n")
        saved.delete("es")
        val next = SavedTranslations(storage, store, { english })
        next.load()
        assertEquals("de", next.loaded()?.language)
    }

    @Test
    fun `changing the platform setting makes none active`() = runTest {
        val setting = SettingFake("de")
        SavedTranslations(storage, store, { english }, setting).import("@@ language\nde\n")
        setting.value = "es"
        val next = SavedTranslations(storage, store, { english }, setting)
        next.load()
        assertNull(next.loaded())
    }

    @Test
    fun `unchanged platform setting keeps the translation active`() = runTest {
        val setting = SettingFake("de")
        SavedTranslations(storage, store, { english }, setting).import("@@ language\nde\n")
        val next = SavedTranslations(storage, store, { english }, setting)
        next.load()
        assertEquals("de", next.loaded()?.language)
    }
}
