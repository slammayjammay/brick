package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

class SavedConfigsTest {
    private val fileStorage = FileStorageFake()
    private val keyValueStorage = KeyValueStorageFake()
    private var defaultResult: DefaultConfigTextResultType = DefaultConfigTextResultType.Found("default")
    private val configs = SavedConfigs(fileStorage, keyValueStorage, readDefault = { defaultResult })

    private val defaultActive = ActiveConfigResultType.Found(ActiveConfigType.Default, "default")

    private fun savedActive(name: String, text: String) =
        ActiveConfigResultType.Found(ActiveConfigType.Saved(name), text)

    private fun activeIs(active: ActiveConfigType) = ActiveNameResultType.Found(active)

    @Test
    fun loadActive_nothingActive_returnsDefault() = runTest {
        assertEquals(defaultActive, configs.loadActive())
        assertEquals(activeIs(ActiveConfigType.Default), configs.active())
    }

    @Test
    fun saveThenSetActive_loadActiveReturnsSavedConfig() = runTest {
        configs.save("foo", "text")
        assertEquals(ConfigWriteResultType.Success, configs.setActive("foo"))
        assertEquals(savedActive("foo", "text"), configs.loadActive())
        assertEquals(activeIs(ActiveConfigType.Saved("foo")), configs.active())
    }

    @Test
    fun save_usesPrefixedFileName() = runTest {
        assertEquals(ConfigSaveResultType.Saved("foo"), configs.save("foo", "text"))
        assertEquals(mapOf("user-foo.toml" to "text"), fileStorage.files)
    }

    @Test
    fun save_doesNotChangeActive() = runTest {
        configs.save("foo", "text")
        assertEquals(activeIs(ActiveConfigType.Default), configs.active())
    }

    @Test
    fun saveAsActive_savesAndMakesActive() = runTest {
        assertEquals(ConfigSaveResultType.Saved("foo"), configs.saveAsActive("foo", "text"))
        assertEquals(savedActive("foo", "text"), configs.loadActive())
    }

    @Test
    fun saveAsActive_failedSave_keepsActive() = runTest {
        configs.saveAsActive("foo", "text")
        fileStorage.failAll = true
        assertIs<ConfigSaveResultType.Failed>(configs.saveAsActive("bar", "text"))
        fileStorage.failAll = false
        assertEquals(activeIs(ActiveConfigType.Saved("foo")), configs.active())
    }

    @Test
    fun load_returnsSavedTextOrMissing() = runTest {
        configs.save("foo", "text")
        assertEquals(ConfigReadResultType.Found("text"), configs.load("foo"))
        assertEquals(ConfigReadResultType.Missing, configs.load("bar"))
    }

    @Test
    fun list_returnsOnlySavedConfigNamesSorted() = runTest {
        configs.save("b", "")
        configs.save("a", "")
        fileStorage.files["other.toml"] = ""
        fileStorage.files["user-"] = ""
        fileStorage.files["user-.toml"] = ""
        assertEquals(ConfigListResultType.Found(listOf("a", "b")), configs.list())
    }

    @Test
    fun setActive_unsavedName_failsAndKeepsActive() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        assertIs<ConfigWriteResultType.Failed>(configs.setActive("bar"))
        assertEquals(activeIs(ActiveConfigType.Saved("foo")), configs.active())
    }

    @Test
    fun setActiveNull_makesDefaultActive() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        configs.setActive(null)
        assertEquals(defaultActive, configs.loadActive())
    }

    @Test
    fun delete_activeConfig_makesDefaultActive() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        assertEquals(ConfigWriteResultType.Success, configs.delete("foo"))
        assertEquals(defaultActive, configs.loadActive())
        assertEquals(emptyMap(), fileStorage.files)
    }

    @Test
    fun delete_otherConfig_keepsActive() = runTest {
        configs.save("foo", "")
        configs.save("bar", "")
        configs.setActive("foo")
        configs.delete("bar")
        assertEquals(activeIs(ActiveConfigType.Saved("foo")), configs.active())
    }

    @Test
    fun delete_activeConfigWhenClearingFails_keepsFile() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        keyValueStorage.failWrites = true
        assertIs<ConfigWriteResultType.Failed>(configs.delete("foo"))
        assertEquals(mapOf("user-foo.toml" to "text"), fileStorage.files)
    }

    @Test
    fun loadActive_activeFileMissing_failsAndKeepsActive() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        fileStorage.files.clear()
        assertIs<ActiveConfigResultType.Failed>(configs.loadActive())
        assertEquals(activeIs(ActiveConfigType.Saved("foo")), configs.active())
    }

    @Test
    fun loadActive_readFails_reportsFailed() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        fileStorage.failAll = true
        assertIs<ActiveConfigResultType.Failed>(configs.loadActive())
    }

    @Test
    fun failures_areReported() = runTest {
        fileStorage.failAll = true
        assertIs<ConfigSaveResultType.Failed>(configs.save("foo", ""))
        assertIs<ConfigReadResultType.Failed>(configs.load("foo"))
        assertIs<ConfigListResultType.Failed>(configs.list())
        assertIs<ConfigWriteResultType.Failed>(configs.setActive("foo"))
        assertIs<ConfigWriteResultType.Failed>(configs.delete("foo"))
    }

    // --- names ---

    @Test
    fun save_cleanName_isUnchanged() = runTest {
        assertEquals(ConfigSaveResultType.Saved("my_config-1"), configs.save("my_config-1", ""))
    }

    @Test
    fun save_blankName_usesDefaultName() = runTest {
        assertEquals(ConfigSaveResultType.Saved(SavedConfigs.DEFAULT_NAME), configs.save("", ""))
    }

    @Test
    fun save_allInvalidName_usesDefaultName() = runTest {
        assertEquals(ConfigSaveResultType.Saved(SavedConfigs.DEFAULT_NAME), configs.save("!@#$%^&*()", ""))
    }

    @Test
    fun save_dropsTrailingTomlSuffix() = runTest {
        assertEquals(ConfigSaveResultType.Saved("layout"), configs.save("layout.toml", ""))
    }

    @Test
    fun save_dropsPathSeparators() = runTest {
        assertEquals(ConfigSaveResultType.Saved("etcpasswd"), configs.save("../../etc/passwd", ""))
        assertEquals(setOf("user-etcpasswd.toml"), fileStorage.files.keys)
    }

    @Test
    fun save_dropsSpacesAndPunctuation() = runTest {
        assertEquals(ConfigSaveResultType.Saved("myconfig"), configs.save("my config!", ""))
    }

    @Test
    fun save_capsNameAt64Characters() = runTest {
        assertEquals(ConfigSaveResultType.Saved("a".repeat(64)), configs.save("a".repeat(100), ""))
    }

    @Test
    fun save_tooLongNameThatGoesBlankAfterCleaning_usesDefaultName() = runTest {
        assertEquals(ConfigSaveResultType.Saved(SavedConfigs.DEFAULT_NAME), configs.save("!".repeat(100), ""))
    }

    @Test
    fun saveAsActive_returnsCleanedNameAndActivatesIt() = runTest {
        assertEquals(ConfigSaveResultType.Saved("mylayout"), configs.saveAsActive("my layout!", "text"))
        assertEquals(savedActive("mylayout", "text"), configs.loadActive())
    }

    @Test
    fun load_cleansName() = runTest {
        configs.save("mylayout", "text")
        assertEquals(ConfigReadResultType.Found("text"), configs.load("my layout!"))
    }

    @Test
    fun setActive_cleansName() = runTest {
        configs.save("mylayout", "text")
        assertEquals(ConfigWriteResultType.Success, configs.setActive("my layout!"))
        assertEquals(activeIs(ActiveConfigType.Saved("mylayout")), configs.active())
    }

    @Test
    fun delete_cleansName() = runTest {
        configs.saveAsActive("mylayout", "text")
        assertEquals(ConfigWriteResultType.Success, configs.delete("my layout!"))
        assertEquals(emptyMap(), fileStorage.files)
        assertEquals(activeIs(ActiveConfigType.Default), configs.active())
    }

    // --- default ---

    @Test
    fun loadDefault_returnsDefaultText() = runTest {
        assertEquals(DefaultConfigTextResultType.Found("default"), configs.loadDefault())
    }

    @Test
    fun defaultReadFails_loadDefaultAndLoadActiveFail() = runTest {
        defaultResult = DefaultConfigTextResultType.Failed(DisplayText.Plain("no default"))
        assertEquals(DefaultConfigTextResultType.Failed(DisplayText.Plain("no default")), configs.loadDefault())
        assertEquals(ActiveConfigResultType.Failed(DisplayText.Plain("no default")), configs.loadActive())
        assertEquals(CurrentConfigResultType.Failed(DisplayText.Plain("no default")), configs.loadCurrent())
    }

    @Test
    fun defaultReadFails_savedActiveConfigStillLoads() = runTest {
        configs.saveAsActive("foo", "text")
        defaultResult = DefaultConfigTextResultType.Failed(DisplayText.Plain("no default"))
        assertEquals(savedActive("foo", "text"), configs.loadActive())
    }

    // --- size limit ---

    @Test
    fun save_oversizedText_failsAndWritesNothing() = runTest {
        assertIs<ConfigSaveResultType.Failed>(configs.save("foo", "#".repeat(SavedConfigs.MAX_BYTES + 1)))
        assertEquals(emptyMap(), fileStorage.files)
    }

    @Test
    fun load_oversizedFile_fails() = runTest {
        fileStorage.files["user-foo.toml"] = "#".repeat(SavedConfigs.MAX_BYTES + 1)
        assertIs<ConfigReadResultType.Failed>(configs.load("foo"))
    }

    @Test
    fun setPreview_oversizedText_failsAndSetsNothing() = runTest {
        assertIs<ConfigWriteResultType.Failed>(configs.setPreview("#".repeat(SavedConfigs.MAX_BYTES + 1)))
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Default, "default"), configs.loadCurrent())
        assertEquals(emptyMap(), fileStorage.files)
    }

    // --- preview ---

    @Test
    fun loadCurrent_noPreview_returnsActive() = runTest {
        configs.saveAsActive("foo", "text")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Saved("foo"), "text"), configs.loadCurrent())
    }

    @Test
    fun loadCurrent_withPreview_returnsPreview() = runTest {
        configs.saveAsActive("foo", "text")
        configs.setPreview("preview")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Preview, "preview"), configs.loadCurrent())
    }

    @Test
    fun clearPreview_returnsToActiveAndDeletesFile() = runTest {
        configs.saveAsActive("foo", "text")
        configs.setPreview("preview")
        assertEquals(ConfigWriteResultType.Success, configs.clearPreview())
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Saved("foo"), "text"), configs.loadCurrent())
        assertEquals(setOf("user-foo.toml"), fileStorage.files.keys)
    }

    @Test
    fun clearPreview_whenClearingFlagFails_keepsFile() = runTest {
        configs.setPreview("preview")
        keyValueStorage.failWrites = true
        assertIs<ConfigWriteResultType.Failed>(configs.clearPreview())
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Preview, "preview"), configs.loadCurrent())
    }

    @Test
    fun preview_isNotListed() = runTest {
        configs.setPreview("preview")
        assertEquals(ConfigListResultType.Found(emptyList()), configs.list())
    }

    @Test
    fun loadCurrent_previewFileMissing_fails() = runTest {
        configs.setPreview("preview")
        fileStorage.files.clear()
        assertIs<CurrentConfigResultType.Failed>(configs.loadCurrent())
    }

    // --- changing the active config ends the preview ---

    private suspend fun previewOverSavedConfigs() {
        configs.saveAsActive("foo", "foo text")
        configs.save("bar", "bar text")
        configs.setPreview("preview")
    }

    @Test
    fun setActive_endsPreview() = runTest {
        previewOverSavedConfigs()
        configs.setActive("bar")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Saved("bar"), "bar text"), configs.loadCurrent())
        assertEquals(setOf("user-foo.toml", "user-bar.toml"), fileStorage.files.keys)
    }

    @Test
    fun setActiveNull_endsPreview() = runTest {
        previewOverSavedConfigs()
        configs.setActive(null)
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Default, "default"), configs.loadCurrent())
        assertEquals(setOf("user-foo.toml", "user-bar.toml"), fileStorage.files.keys)
    }

    @Test
    fun saveAsActive_endsPreview() = runTest {
        previewOverSavedConfigs()
        configs.saveAsActive("baz", "baz text")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Saved("baz"), "baz text"), configs.loadCurrent())
        assertEquals(setOf("user-foo.toml", "user-bar.toml", "user-baz.toml"), fileStorage.files.keys)
    }

    @Test
    fun delete_activeConfig_endsPreview() = runTest {
        previewOverSavedConfigs()
        configs.delete("foo")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Default, "default"), configs.loadCurrent())
        assertEquals(setOf("user-bar.toml"), fileStorage.files.keys)
    }

    @Test
    fun delete_otherConfig_keepsPreview() = runTest {
        previewOverSavedConfigs()
        configs.delete("bar")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Preview, "preview"), configs.loadCurrent())
    }

    @Test
    fun save_keepsPreview() = runTest {
        previewOverSavedConfigs()
        configs.save("baz", "baz text")
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Preview, "preview"), configs.loadCurrent())
    }

    @Test
    fun setActive_unsavedName_keepsPreview() = runTest {
        previewOverSavedConfigs()
        assertIs<ConfigWriteResultType.Failed>(configs.setActive("missing"))
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Preview, "preview"), configs.loadCurrent())
    }

    @Test
    fun saveAsActive_failedSave_keepsPreview() = runTest {
        previewOverSavedConfigs()
        assertIs<ConfigSaveResultType.Failed>(
            configs.saveAsActive("baz", "#".repeat(SavedConfigs.MAX_BYTES + 1)),
        )
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Preview, "preview"), configs.loadCurrent())
    }

    // --- version ---

    @Test
    fun currentVersion_unchanged_staysEqual() = runTest {
        configs.saveAsActive("foo", "text")
        assertEquals(configs.currentVersion(), configs.currentVersion())
    }

    @Test
    fun currentVersion_changesWhenActiveConfigIsResaved() = runTest {
        configs.saveAsActive("foo", "text")
        val before = configs.currentVersion()
        configs.save("foo", "text")
        assertNotEquals(before, configs.currentVersion())
    }

    @Test
    fun currentVersion_changesWhenActiveConfigChanges() = runTest {
        configs.save("foo", "text")
        val before = configs.currentVersion()
        configs.setActive("foo")
        assertNotEquals(before, configs.currentVersion())
    }

    @Test
    fun currentVersion_changesWhenPreviewIsSetOrCleared() = runTest {
        val before = configs.currentVersion()
        configs.setPreview("preview")
        val previewing = configs.currentVersion()
        assertNotEquals(before, previewing)
        configs.setPreview("preview")
        assertNotEquals(previewing, configs.currentVersion())
        configs.clearPreview()
        assertEquals(before, configs.currentVersion())
    }

    @Test
    fun storeReadFails_loadCurrentLoadActiveAndActiveFail() = runTest {
        configs.save("foo", "text")
        configs.setActive("foo")
        keyValueStorage.failReads = true
        assertIs<CurrentConfigResultType.Failed>(configs.loadCurrent())
        assertIs<ActiveConfigResultType.Failed>(configs.loadActive())
        assertIs<ActiveNameResultType.Failed>(configs.active())
    }

    @Test
    fun storeReadFails_deleteFailsAndKeepsFile() = runTest {
        configs.save("foo", "text")
        keyValueStorage.failReads = true
        assertIs<ConfigWriteResultType.Failed>(configs.delete("foo"))
        assertEquals(mapOf("user-foo.toml" to "text"), fileStorage.files)
    }

    @Test
    fun storeReadFails_currentVersionIsStable() = runTest {
        keyValueStorage.failReads = true
        assertEquals(configs.currentVersion(), configs.currentVersion())
        keyValueStorage.failReads = false
        val recovered = configs.currentVersion()
        keyValueStorage.failReads = true
        assertNotEquals(recovered, configs.currentVersion())
    }

    // --- garbage active key ---

    // Values the active key can hold that are not the file name of a saved
    // config.
    private val malformedActiveKeys = listOf(
        "",
        "garbage",
        "user-",
        "user-.toml",
        "user-foo",
        "foo.toml",
        "preview.toml",
        "../user-foo.toml",
    )

    private fun setActiveKey(value: String) {
        keyValueStorage.values["savedconfig.active"] = value
    }

    @Test
    fun activeKey_pointingToNoFile_failsToLoadAndNamesIt() = runTest {
        setActiveKey("user-gone.toml")
        assertEquals(ActiveConfigResultType.Failed(DisplayText.Resource("saved_config_active_missing", listOf("gone"))), configs.loadActive())
        assertEquals(CurrentConfigResultType.Failed(DisplayText.Resource("saved_config_active_missing", listOf("gone"))), configs.loadCurrent())
    }

    @Test
    fun activeKey_malformed_neverLoadsAConfig() = runTest {
        val loadedKeys = malformedActiveKeys.filter { key ->
            fileStorage.files[key] = "stray text"
            setActiveKey(key)
            configs.loadActive() !is ActiveConfigResultType.Failed || configs.loadCurrent() !is CurrentConfigResultType.Failed
        }
        assertEquals(emptyList(), loadedKeys)
    }

    @Test
    fun active_invalidKey_selectsTheDefaultWithANotice() = runTest {
        for (key in malformedActiveKeys) {
            setActiveKey(key)
            assertIs<ActiveNameResultType.ResetToDefault>(configs.active(), "key \"$key\"")
            assertEquals(null, keyValueStorage.values["savedconfig.active"], "key \"$key\"")
            assertEquals(activeIs(ActiveConfigType.Default), configs.active(), "key \"$key\"")
            assertEquals(defaultActive, configs.loadActive(), "key \"$key\"")
        }
    }

    @Test
    fun active_keyPointingToNoFile_isReportedAsThatConfig() = runTest {
        setActiveKey("user-gone.toml")
        assertEquals(activeIs(ActiveConfigType.Saved("gone")), configs.active())
        assertEquals("user-gone.toml", keyValueStorage.values["savedconfig.active"])
    }

    @Test
    fun active_invalidKey_whenResettingFails_failsAndKeepsTheKey() = runTest {
        setActiveKey("garbage")
        keyValueStorage.failWrites = true
        assertIs<ActiveNameResultType.Failed>(configs.active())
        assertEquals("garbage", keyValueStorage.values["savedconfig.active"])
    }

    @Test
    fun active_invalidKey_endsPreview() = runTest {
        configs.setPreview("preview")
        setActiveKey("garbage")
        configs.active()
        assertEquals(CurrentConfigResultType.Found(ConfigSourceType.Default, "default"), configs.loadCurrent())
    }

    @Test
    fun activeKey_garbage_isNotListedAsAConfig() = runTest {
        configs.save("foo", "text")
        for (key in malformedActiveKeys + "user-gone.toml") {
            setActiveKey(key)
            assertEquals(ConfigListResultType.Found(listOf("foo")), configs.list(), "key \"$key\"")
        }
    }

    @Test
    fun activeKey_garbage_canBeReplacedBySettingAnActiveConfig() = runTest {
        configs.save("foo", "text")
        for (key in malformedActiveKeys + "user-gone.toml") {
            setActiveKey(key)
            assertEquals(ConfigWriteResultType.Success, configs.setActive("foo"), "key \"$key\"")
            assertEquals(savedActive("foo", "text"), configs.loadActive(), "key \"$key\"")
        }
    }

    @Test
    fun activeKey_garbage_canBeReplacedByTheDefault() = runTest {
        for (key in malformedActiveKeys + "user-gone.toml") {
            setActiveKey(key)
            assertEquals(ConfigWriteResultType.Success, configs.setActive(null), "key \"$key\"")
            assertEquals(defaultActive, configs.loadActive(), "key \"$key\"")
        }
    }

    @Test
    fun activeKey_garbage_canBeReplacedBySaveAsActive() = runTest {
        for (key in malformedActiveKeys + "user-gone.toml") {
            setActiveKey(key)
            assertEquals(ConfigSaveResultType.Saved("foo"), configs.saveAsActive("foo", "text"), "key \"$key\"")
            assertEquals(savedActive("foo", "text"), configs.loadActive(), "key \"$key\"")
        }
    }

    @Test
    fun activeKey_garbage_isNotClearedByDeletingAnotherConfig() = runTest {
        configs.save("foo", "text")
        for (key in malformedActiveKeys + "user-gone.toml") {
            setActiveKey(key)
            assertEquals(ConfigWriteResultType.Success, configs.delete("foo"), "key \"$key\"")
            assertEquals(key, keyValueStorage.values["savedconfig.active"], "key \"$key\"")
            configs.save("foo", "text")
        }
    }

    @Test
    fun delete_activeKeyPointingToNoFile_clearsTheKey() = runTest {
        setActiveKey("user-gone.toml")
        assertEquals(ConfigWriteResultType.Success, configs.delete("gone"))
        assertEquals(defaultActive, configs.loadActive())
    }

    @Test
    fun currentVersion_activeKeyGarbage_changesWhenTheKeyChanges() = runTest {
        for (key in malformedActiveKeys + "user-gone.toml") {
            keyValueStorage.values.remove("savedconfig.active")
            val before = configs.currentVersion()
            setActiveKey(key)
            assertNotEquals(before, configs.currentVersion(), "key \"$key\"")
        }
    }
}
