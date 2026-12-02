package io.scottmckenzie.brick.systemkeyboard.impl

import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.savedtranslation.SavedTranslationsStateType
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class KeyboardTranslationsTest {
    private val storage = FileStorageFake()
    private val store = KeyValueStorageFake()
    private val english = "@@ language\nen\n\n@@ button_apply\nApply\n"

    private fun savedTranslations() = SavedTranslations(storage, store, { english })

    private fun translations() = KeyboardTranslations(savedTranslations(), CoroutineScope(Dispatchers.Unconfined))

    private fun KeyboardTranslations.language(): String? =
        assertIs<SavedTranslationsStateType.Loaded>(state.value).translation?.language

    @Test fun `loading until started`() {
        assertIs<SavedTranslationsStateType.Loading>(translations().state.value)
    }

    @Test fun `start loads the active translation`() = runTest {
        savedTranslations().import("@@ language\nde\n")
        val translations = translations()
        translations.start()
        assertEquals("de", translations.language())
    }

    @Test fun `starting again shows a translation imported elsewhere in between`() = runTest {
        val translations = translations()
        translations.start()
        assertNull(translations.language())

        savedTranslations().import("@@ language\nde\n")
        translations.start()
        assertEquals("de", translations.language())
    }
}
