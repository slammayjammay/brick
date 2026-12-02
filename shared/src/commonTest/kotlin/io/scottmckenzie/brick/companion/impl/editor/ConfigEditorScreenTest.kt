package io.scottmckenzie.brick.companion.impl.editor

import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.savedconfig.ActiveConfigType
import io.scottmckenzie.brick.savedconfig.ActiveNameResultType
import io.scottmckenzie.brick.savedconfig.ConfigReadResultType
import io.scottmckenzie.brick.savedconfig.ConfigSourceType
import io.scottmckenzie.brick.savedconfig.CurrentConfigResultType
import io.scottmckenzie.brick.savedconfig.DefaultConfigTextResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val DEFAULT_TOML = """
    [layouts.default.cells.r0c0]
    center = "d"
"""

private const val VALID_TOML = """
    [layouts.test.cells.r0c0]
    center = "a"
"""

class ConfigEditorScreenTest {
    private val fileStorage = FileStorageFake()
    private val keyValueStorage = KeyValueStorageFake()
    private val savedConfigs = SavedConfigs(
        fileStorage,
        keyValueStorage,
        readDefault = { DefaultConfigTextResultType.Found(DEFAULT_TOML) },
    )
    private val screen = ConfigEditorScreen(savedConfigs)

    private suspend fun openedEditor() = run {
        screen.open()
        assertNotNull(screen.editor)
    }

    @Test
    fun open_nothingSaved_opensTheDefaultConfig() = runTest {
        screen.open()

        assertNotNull(screen.editor)
        assertNull(screen.loadError)
    }

    @Test
    fun open_savedActive_opensIt() = runTest {
        savedConfigs.saveAsActive("work", VALID_TOML)

        screen.open()

        assertTrue(screen.editor!!.draft.layoutsByName.containsKey("test"))
    }

    @Test
    fun open_activeIsNotToml_hasNoEditorAndSaysWhy() = runTest {
        savedConfigs.saveAsActive("broken", "not valid toml [[[")

        screen.open()

        assertNull(screen.editor)
        assertNotNull(screen.loadError)
    }

    @Test
    fun open_storageFails_hasNoEditorAndSaysWhy() = runTest {
        keyValueStorage.failReads = true

        screen.open()

        assertNull(screen.editor)
        assertNotNull(screen.loadError)
    }

    @Test
    fun saveNamePrefill_defaultActive_isDefaultName() = runTest {
        assertEquals(SavedConfigs.DEFAULT_NAME, screen.saveNamePrefill())
    }

    @Test
    fun saveNamePrefill_savedActive_isItsName() = runTest {
        savedConfigs.saveAsActive("work", VALID_TOML)

        assertEquals("work", screen.saveNamePrefill())
    }

    @Test
    fun saveNamePrefill_invalidActiveKey_isDefaultName() = runTest {
        keyValueStorage.values["savedconfig.active"] = "garbage"

        assertEquals(SavedConfigs.DEFAULT_NAME, screen.saveNamePrefill())
    }

    @Test
    fun saveNamePrefill_storageFails_isDefaultName() = runTest {
        keyValueStorage.failReads = true

        assertEquals(SavedConfigs.DEFAULT_NAME, screen.saveNamePrefill())
    }

    @Test
    fun saveAs_savesDraftAsActiveAndMarksItSaved() = runTest {
        openedEditor()
        val editor = screen.editor!!
        editor.addLayout("extra")
        assertTrue(editor.hasUnsavedChanges)

        val result = screen.saveAs("mine")

        assertEquals(ActionResultType.Succeeded(DisplayText.Resource("editor_saved_as", listOf("mine"))), result)
        assertEquals(ActiveNameResultType.Found(ActiveConfigType.Saved("mine")), savedConfigs.active())
        assertEquals(editor.draftToml(), (savedConfigs.load("mine") as ConfigReadResultType.Found).text)
        assertFalse(editor.hasUnsavedChanges)
    }

    @Test
    fun saveAs_blankName_usesDefaultName() = runTest {
        openedEditor()

        val result = screen.saveAs("  ")

        assertEquals(
            ActionResultType.Succeeded(DisplayText.Resource("editor_saved_as", listOf(SavedConfigs.DEFAULT_NAME))),
            result,
        )
    }

    @Test
    fun saveAs_storageFails_failsAndKeepsChangesUnsaved() = runTest {
        openedEditor()
        val editor = screen.editor!!
        editor.addLayout("extra")
        fileStorage.failAll = true

        val result = screen.saveAs("mine")

        assertEquals(
            ActionResultType.Failed(DisplayText.Resource("editor_save_failed", listOf(DisplayText.Plain("fake failure")))),
            result,
        )
        assertTrue(editor.hasUnsavedChanges)
    }

    @Test
    fun saveAs_noEditorOpen_fails() = runTest {
        val result = screen.saveAs("mine")

        assertIs<ActionResultType.Failed>(result)
        assertEquals(ActiveNameResultType.Found(ActiveConfigType.Default), savedConfigs.active())
    }

    @Test
    fun startPreview_makesTheDraftTheCurrentConfig() = runTest {
        openedEditor()
        screen.editor!!.addLayout("extra")

        assertEquals(ActionResultType.Succeeded(), screen.startPreview())

        val current = savedConfigs.loadCurrent()
        assertIs<CurrentConfigResultType.Found>(current)
        assertEquals(screen.editor!!.draftToml(), current.text)
    }

    @Test
    fun stopPreview_goesBackToTheActiveConfig() = runTest {
        openedEditor()
        screen.editor!!.addLayout("extra")
        screen.startPreview()

        assertEquals(ActionResultType.Succeeded(), screen.stopPreview())

        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Default, DEFAULT_TOML), savedConfigs.loadCurrent())
    }

    @Test
    fun startPreview_storageFails_saysWhy() = runTest {
        openedEditor()
        fileStorage.failAll = true

        assertEquals(
            ActionResultType.Failed(DisplayText.Resource("editor_preview_start_failed", listOf(DisplayText.Plain("fake failure")))),
            screen.startPreview(),
        )
    }

    @Test
    fun startPreview_noEditorOpen_saysWhy() = runTest {
        assertIs<ActionResultType.Failed>(screen.startPreview())
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Default, DEFAULT_TOML), savedConfigs.loadCurrent())
    }

    @Test
    fun stopPreview_storageFails_saysWhy() = runTest {
        keyValueStorage.failWrites = true

        assertEquals(
            ActionResultType.Failed(DisplayText.Resource("editor_preview_stop_failed", listOf(DisplayText.Plain("fake failure")))),
            screen.stopPreview(),
        )
    }
}
