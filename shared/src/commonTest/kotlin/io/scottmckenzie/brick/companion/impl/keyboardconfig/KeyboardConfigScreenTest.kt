package io.scottmckenzie.brick.companion.impl.keyboardconfig

import io.scottmckenzie.brick.companion.impl.ActionResultType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.flat
import io.scottmckenzie.brick.savedconfig.ActiveConfigResultType
import io.scottmckenzie.brick.savedconfig.ActiveConfigType
import io.scottmckenzie.brick.savedconfig.ActiveNameResultType
import io.scottmckenzie.brick.savedconfig.ConfigListResultType
import io.scottmckenzie.brick.savedconfig.ConfigReadResultType
import io.scottmckenzie.brick.savedconfig.DefaultConfigTextResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigs
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import io.scottmckenzie.brick.userfiles.FileReadResultType
import io.scottmckenzie.brick.userfiles.FileWriteResultType
import io.scottmckenzie.brick.userfiles.PickedFile
import io.scottmckenzie.brick.userfiles.PickedSaveLocation
import io.scottmckenzie.brick.userfiles.PickedText
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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

// Parses fine as TOML but has no layouts, so config checking rejects it.
private const val NO_LAYOUTS_TOML = """
    [global.layouts_config]
    gesture_threshold = 20
"""

private class PickedFileFake(private val result: FileReadResultType) : PickedFile {
    var askedMaxBytes: Int? = null

    override suspend fun read(maxBytes: Int): FileReadResultType {
        askedMaxBytes = maxBytes
        return result
    }
}

private class PickedSaveLocationFake(private val result: FileWriteResultType) : PickedSaveLocation {
    var written: String? = null

    override suspend fun write(text: String): FileWriteResultType {
        written = text
        return result
    }
}

class KeyboardConfigScreenTest {
    private val fileStorage = FileStorageFake()
    private val keyValueStorage = KeyValueStorageFake()
    private val savedConfigs = SavedConfigs(
        fileStorage,
        keyValueStorage,
        readDefault = { DefaultConfigTextResultType.Found(DEFAULT_TOML) },
    )
    private val screen = KeyboardConfigScreen(savedConfigs)

    private fun picked(name: String?, text: String) =
        PickedFileFake(FileReadResultType.Read(PickedText(name, text)))

    private suspend fun assertActive(expected: ActiveConfigType) {
        assertEquals(ActiveNameResultType.Found(expected), savedConfigs.active())
    }

    private fun firstResource(message: DisplayText?): DisplayText.Resource = assertIs<DisplayText.Resource>(message)

    @Test
    fun refreshActiveName_nothingActive_isDefault() = runTest {
        assertEquals(ActionResultType.Succeeded(), screen.refreshActiveName())
        assertNull(screen.activeName)
    }

    @Test
    fun refreshActiveName_savedActive_isItsName() = runTest {
        savedConfigs.saveAsActive("work", VALID_TOML)

        assertEquals(ActionResultType.Succeeded(), screen.refreshActiveName())
        assertEquals("work", screen.activeName)
    }

    @Test
    fun refreshActiveName_invalidActiveKey_isDefaultWithNotice() = runTest {
        keyValueStorage.values["savedconfig.active"] = "garbage"

        val result = screen.refreshActiveName()

        assertIs<ActionResultType.Succeeded>(result)
        assertEquals(DisplayText.Resource("saved_config_active_reset"), result.message)
        assertNull(screen.activeName)
    }

    @Test
    fun refreshActiveName_storageFails_isDefaultWithProblem() = runTest {
        keyValueStorage.failReads = true

        val result = screen.refreshActiveName()

        assertIs<ActionResultType.Failed>(result)
        assertEquals("keyboard_config_read_active_failed", firstResource(result.message).key)
        assertNull(screen.activeName)
    }

    @Test
    fun refreshSavedNames_listsSavedConfigs() = runTest {
        savedConfigs.save("b", VALID_TOML)
        savedConfigs.save("a", VALID_TOML)

        assertEquals(ActionResultType.Succeeded(), screen.refreshSavedNames())
        assertEquals(listOf("a", "b"), screen.savedNames)
    }

    @Test
    fun refreshSavedNames_storageFails_isEmptyWithProblem() = runTest {
        savedConfigs.save("a", VALID_TOML)
        screen.refreshSavedNames()
        fileStorage.failAll = true

        val result = screen.refreshSavedNames()

        assertIs<ActionResultType.Failed>(result)
        assertEquals("keyboard_config_list_failed", firstResource(result.message).key)
        assertEquals(emptyList(), screen.savedNames)
    }

    @Test
    fun import_validFile_savesItAsActiveUnderFileNameWithoutExtension() = runTest {
        val file = picked("mine.toml", VALID_TOML)

        val result = screen.import(file)

        assertEquals(ActionResultType.Succeeded(DisplayText.Resource("keyboard_config_imported", listOf("mine"))), result)
        assertEquals(SavedConfigs.MAX_BYTES, file.askedMaxBytes)
        assertActive(ActiveConfigType.Saved("mine"))
        assertEquals(VALID_TOML, (savedConfigs.load("mine") as ConfigReadResultType.Found).text)
        assertEquals("mine", screen.activeName)
    }

    @Test
    fun import_fileWithoutName_usesDefaultName() = runTest {
        val result = screen.import(picked(null, VALID_TOML))

        assertEquals(
            ActionResultType.Succeeded(DisplayText.Resource("keyboard_config_imported", listOf(SavedConfigs.DEFAULT_NAME))),
            result,
        )
    }

    @Test
    fun import_tooLarge_failsWithLimitInKb() = runTest {
        val result = screen.import(PickedFileFake(FileReadResultType.TooLarge(512 * 1024)))

        assertEquals(
            ActionResultType.Failed(DisplayText.Resource("keyboard_config_import_too_large", listOf(512))),
            result,
        )
        assertActive(ActiveConfigType.Default)
    }

    @Test
    fun import_readFails_failsWithItsMessage() = runTest {
        val result = screen.import(PickedFileFake(FileReadResultType.Failed(DisplayText.Plain("disk gone"))))

        assertEquals(ActionResultType.Failed(DisplayText.Resource("keyboard_config_import_failed", listOf(DisplayText.Plain("disk gone")))), result)
    }

    @Test
    fun import_notToml_failsAndKeepsActive() = runTest {
        val result = screen.import(picked("bad.toml", "this is = = not toml"))

        assertIs<ActionResultType.Failed>(result)
        assertActive(ActiveConfigType.Default)
        assertEquals(emptyList(), (savedConfigs.list() as ConfigListResultType.Found).names)
    }

    @Test
    fun import_configWithNoLayouts_failsAndKeepsActive() = runTest {
        val result = screen.import(picked("bad.toml", NO_LAYOUTS_TOML))

        assertIs<ActionResultType.Failed>(result)
        val message = firstResource(result.message)
        assertEquals("keyboard_config_import_failed", message.key)
        assertTrue((message.args.single() as DisplayText).flat().contains("config_no_layouts"))
        assertActive(ActiveConfigType.Default)
    }

    @Test
    fun import_saveFails_failsWithItsMessage() = runTest {
        fileStorage.failAll = true

        val result = screen.import(picked("mine.toml", VALID_TOML))

        assertEquals(ActionResultType.Failed(DisplayText.Resource("keyboard_config_import_failed", listOf(DisplayText.Plain("fake failure")))), result)
    }

    @Test
    fun export_writesActiveConfigText() = runTest {
        val location = PickedSaveLocationFake(FileWriteResultType.Written)

        val result = screen.export(location)

        assertEquals(ActionResultType.Succeeded(DisplayText.Resource("keyboard_config_exported")), result)
        assertEquals(DEFAULT_TOML, location.written)
    }

    @Test
    fun export_writeFails_failsWithItsMessage() = runTest {
        val result = screen.export(PickedSaveLocationFake(FileWriteResultType.Failed(DisplayText.Plain("no space"))))

        assertEquals(ActionResultType.Failed(DisplayText.Resource("keyboard_config_export_failed", listOf(DisplayText.Plain("no space")))), result)
    }

    @Test
    fun export_cancelled_succeedsWithNoMessage() = runTest {
        val result = screen.export(PickedSaveLocationFake(FileWriteResultType.Cancelled))

        assertEquals(ActionResultType.Succeeded(), result)
    }

    @Test
    fun export_activeConfigUnreadable_failsWithoutWriting() = runTest {
        savedConfigs.saveAsActive("work", VALID_TOML)
        fileStorage.files.clear()
        val location = PickedSaveLocationFake(FileWriteResultType.Written)

        val result = screen.export(location)

        assertIs<ActionResultType.Failed>(result)
        assertNull(location.written)
    }

    @Test
    fun select_validSavedConfig_becomesActive() = runTest {
        savedConfigs.save("work", VALID_TOML)

        val result = screen.select("work")

        assertEquals(ActionResultType.Succeeded(DisplayText.Resource("keyboard_config_loaded", listOf("work"))), result)
        assertActive(ActiveConfigType.Saved("work"))
        assertEquals("work", screen.activeName)
    }

    @Test
    fun select_configWithNoLayouts_failsAndKeepsActive() = runTest {
        savedConfigs.save("work", NO_LAYOUTS_TOML)

        val result = screen.select("work")

        assertIs<ActionResultType.Failed>(result)
        val message = firstResource(result.message)
        assertEquals("keyboard_config_load_failed", message.key)
        assertEquals("work", message.args[0])
        assertTrue((message.args[1] as DisplayText).flat().contains("config_no_layouts"))
        assertActive(ActiveConfigType.Default)
    }

    @Test
    fun select_missingConfig_fails() = runTest {
        val result = screen.select("ghost")

        assertEquals(
            ActionResultType.Failed(DisplayText.Resource("keyboard_config_load_missing", listOf("ghost"))),
            result,
        )
    }

    @Test
    fun resetToDefault_makesDefaultActive() = runTest {
        savedConfigs.saveAsActive("work", VALID_TOML)

        val result = screen.resetToDefault()

        assertEquals(ActionResultType.Succeeded(DisplayText.Resource("keyboard_config_reset")), result)
        assertActive(ActiveConfigType.Default)
        assertNull(screen.activeName)
    }

    @Test
    fun resetToDefault_storageFails_fails() = runTest {
        keyValueStorage.failWrites = true

        val result = screen.resetToDefault()

        assertIs<ActionResultType.Failed>(result)
        assertEquals("keyboard_config_reset_failed", firstResource(result.message).key)
    }

    @Test
    fun delete_removesConfigAndRefreshesNames() = runTest {
        savedConfigs.save("work", VALID_TOML)
        savedConfigs.save("other", VALID_TOML)
        screen.refreshSavedNames()

        val result = screen.delete("work")

        assertEquals(ActionResultType.Succeeded(DisplayText.Resource("keyboard_config_deleted", listOf("work"))), result)
        assertEquals(listOf("other"), screen.savedNames)
        assertEquals(ConfigReadResultType.Missing, savedConfigs.load("work"))
    }

    @Test
    fun delete_activeConfig_resetsActiveToDefault() = runTest {
        savedConfigs.saveAsActive("work", VALID_TOML)
        screen.refreshActiveName()

        screen.delete("work")

        assertNull(screen.activeName)
        assertActive(ActiveConfigType.Default)
        assertEquals(
            ActiveConfigResultType.Found(ActiveConfigType.Default, DEFAULT_TOML),
            savedConfigs.loadActive(),
        )
    }

    @Test
    fun delete_storageFails_fails() = runTest {
        savedConfigs.save("work", VALID_TOML)
        fileStorage.failAll = true

        val result = screen.delete("work")

        assertIs<ActionResultType.Failed>(result)
        val message = firstResource(result.message)
        assertEquals("keyboard_config_delete_failed", message.key)
        assertEquals("work", message.args[0])
    }
}
