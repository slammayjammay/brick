package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

// Two layouts, each a 1x2 grid. [azHeight] sizes az, [landscapeHeight] sizes
// az in landscape only, and [containerBg] changes nothing about any size.
private fun configToml(
    azHeight: Float = 0.5f,
    landscapeHeight: Float = 0.6f,
    containerBg: String = "#000000ff",
    withNumbers: Boolean = true,
) = """
    [global.layouts_config.theme]
    container_bg = "$containerBg"

    [layouts.az.config.geometry]
    height = $azHeight

    [layouts.az.config_when.orientation_landscape.geometry]
    height = $landscapeHeight

    [layouts.az.cells.r0c0]
    center = "a"
    [layouts.az.cells.r0c1]
    center = "b"
""" + if (withNumbers) {
    """
    [layouts.numbers.cells.r0c0]
    center = "1"
    [layouts.numbers.cells.r0c1]
    center = "2"
"""
} else {
    ""
}

private val GEOMETRY = GeometryType(left = 0.1f, width = 0.8f, height = 0.3f, lift = 0.1f)
private val WEIGHTS = GridWeightsType(rowWeights = listOf(1f), colWeights = listOf(0.25f, 0.75f))
private val FOO = ConfigSourceType.Saved("foo")

class SavedSizesTest {
    private val fileStorage = FileStorageFake()
    private val keyValueStorage = KeyValueStorageFake()
    private val configs = SavedConfigs(
        fileStorage,
        keyValueStorage,
        readDefault = { DefaultConfigTextResultType.Found(configToml()) },
    )
    private val loader = ConfigLoader(configs)

    private suspend fun loaded(): ConfigLoadResultType.Loaded = assertIs(loader.load())

    private suspend fun layout(name: String, orientation: OrientationType? = null): LayoutType =
        loaded().config.layoutsByNameFor(orientation).getValue(name)

    private suspend fun saveAz(source: ConfigSourceType = FOO, orientation: OrientationType? = null) {
        assertEquals(ConfigWriteResultType.Success, configs.saveSize(source, orientation, "az", GEOMETRY, WEIGHTS))
    }

    // --- loading ---

    @Test
    fun savedSize_replacesThatLayoutsSize() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        assertEquals(GEOMETRY, layout("az").geometry)
        assertEquals(WEIGHTS, layout("az").gridWeights)
        assertNotEquals(GEOMETRY, layout("numbers").geometry)
    }

    @Test
    fun savedSize_appliesOnlyToItsOrientation() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz(orientation = OrientationType.LANDSCAPE)
        assertEquals(GEOMETRY, layout("az", OrientationType.LANDSCAPE).geometry)
        assertEquals(0.5f, layout("az", OrientationType.PORTRAIT).geometry.height)
        assertEquals(0.5f, layout("az").geometry.height)
    }

    @Test
    fun savedSize_appliesOnlyToItsConfig() = runTest {
        configs.save("foo", configToml())
        saveAz()
        configs.saveAsActive("bar", configToml())
        assertEquals(0.5f, layout("az").geometry.height)
    }

    @Test
    fun savedSize_ofTheDefault_appliesWhenNothingIsActive() = runTest {
        saveAz(ConfigSourceType.Default)
        assertEquals(ConfigSourceType.Default, loaded().source)
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun savedSize_ofTheDefault_appliesWhenTheActiveConfigFallsBack() = runTest {
        configs.saveAsActive("foo", "not toml [")
        saveAz(ConfigSourceType.Default)
        assertEquals(ConfigSourceType.Default, loaded().source)
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun savedSize_ofThePreview_isNotASavedConfigNamedPreview() = runTest {
        configs.saveAsActive("preview", configToml())
        saveAz(ConfigSourceType.Preview)
        assertEquals(ConfigSourceType.Saved("preview"), loaded().source)
        assertEquals(0.5f, layout("az").geometry.height)
    }

    @Test
    fun savedGeometry_isClamped() = runTest {
        configs.saveAsActive("foo", configToml())
        configs.saveSize(FOO, null, "az", GEOMETRY.copy(left = 0.5f, width = 0.8f), WEIGHTS)
        assertEquals(0.2f, layout("az").geometry.left, 0.0001f)
    }

    @Test
    fun savedWeights_thatDoNotFitTheGrid_areIgnored() = runTest {
        configs.saveAsActive("foo", configToml())
        val tooMany = GridWeightsType(listOf(1f), listOf(0.2f, 0.3f, 0.5f))
        configs.saveSize(FOO, null, "az", GEOMETRY, tooMany)
        assertEquals(GEOMETRY, layout("az").geometry)
        assertEquals(listOf(0.5f, 0.5f), layout("az").gridWeights.colWeights)
    }

    @Test
    fun savingASize_reloadsTheConfig() = runTest {
        configs.saveAsActive("foo", configToml())
        val before = loaded().config
        saveAz()
        assertNotSame(before, loaded().config)
    }

    @Test
    fun aSizeWrittenStraightToStorage_showsOnTheNextLoad() = runTest {
        configs.saveAsActive("foo", configToml())
        loaded()
        SavedConfigs(fileStorage, keyValueStorage, readDefault = { DefaultConfigTextResultType.Found(configToml()) })
            .saveSize(FOO, null, "az", GEOMETRY, WEIGHTS)
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun nothingChanged_keepsTheSameConfigWithNoNotices() = runTest {
        configs.saveAsActive("foo", configToml())
        keyValueStorage.values["savedconfig.size.user-foo.toml.none.az"] = "not json"
        val first = loaded()
        assertEquals(listOf(DisplayText.Resource("saved_config_sizes_unreadable")), first.notices)
        val second = loaded()
        assertSame(first.config, second.config)
        assertEquals(emptyList(), second.notices)
    }

    @Test
    fun unreadableSize_isLeftOutAndTheOthersApply() = runTest {
        configs.saveAsActive("foo", configToml())
        configs.saveSize(FOO, null, "numbers", GEOMETRY, WEIGHTS)
        keyValueStorage.values["savedconfig.size.user-foo.toml.none.az"] = "not json"
        assertEquals(0.5f, layout("az").geometry.height)
        assertEquals(GEOMETRY, layout("numbers").geometry)
    }

    @Test
    fun loadWithoutSavedSizes_hasTheConfigsOwnSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        val plain = assertIs<ConfigLoadResultType.Loaded>(loader.loadWithoutSavedSizes())
        assertEquals(0.5f, plain.config.layoutsByName.getValue("az").geometry.height)
        assertEquals(FOO, plain.source)
    }

    @Test
    fun deleteSize_goesBackToTheConfigsSize() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        assertEquals(ConfigWriteResultType.Success, configs.deleteSize(FOO, null, "az"))
        assertEquals(0.5f, layout("az").geometry.height)
    }

    // --- saving a config ---

    @Test
    fun savingAConfig_thatResizesALayout_deletesItsSize() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        configs.saveSize(FOO, null, "numbers", GEOMETRY, WEIGHTS)
        configs.save("foo", configToml(azHeight = 0.4f))
        assertEquals(0.4f, layout("az").geometry.height)
        assertEquals(GEOMETRY, layout("numbers").geometry)
    }

    @Test
    fun savingAConfig_thatChangesOnlyColors_keepsSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        configs.save("foo", configToml(containerBg = "#ffffffff"))
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun savingAConfig_deletesOnlyTheOrientationsItResizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz(orientation = null)
        saveAz(orientation = OrientationType.LANDSCAPE)
        configs.save("foo", configToml(landscapeHeight = 0.7f))
        assertEquals(GEOMETRY, layout("az").geometry)
        assertEquals(0.7f, layout("az", OrientationType.LANDSCAPE).geometry.height)
    }

    @Test
    fun savingAConfig_thatRemovesALayout_deletesItsSize() = runTest {
        configs.saveAsActive("foo", configToml())
        configs.saveSize(FOO, null, "numbers", GEOMETRY, WEIGHTS)
        configs.save("foo", configToml(withNumbers = false))
        configs.save("foo", configToml())
        assertEquals(0.5f, layout("numbers").geometry.height)
    }

    @Test
    fun savingANewName_deletesSizesLeftFromAnEarlierConfig() = runTest {
        configs.saveSize(FOO, null, "az", GEOMETRY, WEIGHTS)
        configs.saveAsActive("foo", configToml())
        assertEquals(0.5f, layout("az").geometry.height)
    }

    @Test
    fun savingOverAnUnreadableConfig_keepsSizes() = runTest {
        configs.save("foo", "not toml [")
        saveAz()
        configs.saveAsActive("foo", configToml())
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun savingAConfig_whenDeletingSizesFails_failsAfterWritingIt() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        keyValueStorage.failWrites = true
        assertIs<ConfigSaveResultType.Failed>(configs.save("foo", configToml(azHeight = 0.4f)))
        assertEquals(configToml(azHeight = 0.4f), fileStorage.files["user-foo.toml"])
    }

    @Test
    fun settingThePreview_thatResizesALayout_deletesItsSize() = runTest {
        configs.setPreview(configToml())
        saveAz(ConfigSourceType.Preview)
        configs.setPreview(configToml(azHeight = 0.4f))
        assertEquals(0.4f, layout("az").geometry.height)
    }

    // --- ending a config ---

    @Test
    fun deletingAConfig_deletesItsSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        configs.delete("foo")
        assertEquals(emptyList(), keyValueStorage.values.keys.filter { it.startsWith("savedconfig.size.") })
    }

    @Test
    fun endingThePreview_deletesItsSizes() = runTest {
        configs.setPreview(configToml())
        saveAz(ConfigSourceType.Preview)
        configs.clearPreview()
        assertEquals(emptyList(), keyValueStorage.values.keys.filter { it.startsWith("savedconfig.size.") })
    }

    // --- failed config changes keep sizes ---

    private fun sizeKeys() = keyValueStorage.values.keys.filter { it.startsWith("savedconfig.size.") }

    @Test
    fun savingAConfig_whenWritingItFails_keepsSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        fileStorage.failWrites = true
        assertIs<ConfigSaveResultType.Failed>(configs.save("foo", configToml(azHeight = 0.4f)))
        fileStorage.failWrites = false
        assertEquals(GEOMETRY, layout("az").geometry)
        assertEquals(configToml(), fileStorage.files["user-foo.toml"])
    }

    @Test
    fun savingANewName_whenWritingItFails_keepsSizesLeftFromAnEarlierConfig() = runTest {
        configs.saveSize(FOO, null, "az", GEOMETRY, WEIGHTS)
        fileStorage.failWrites = true
        assertIs<ConfigSaveResultType.Failed>(configs.save("foo", configToml()))
        assertEquals(1, sizeKeys().size)
    }

    @Test
    fun settingThePreview_whenWritingItFails_keepsSizes() = runTest {
        configs.setPreview(configToml())
        saveAz(ConfigSourceType.Preview)
        fileStorage.failWrites = true
        assertIs<ConfigWriteResultType.Failed>(configs.setPreview(configToml(azHeight = 0.4f)))
        fileStorage.failWrites = false
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun deletingAConfig_whenDeletingItsFileFails_keepsSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        fileStorage.failDeletes = true
        assertIs<ConfigWriteResultType.Failed>(configs.delete("foo"))
        assertEquals(1, sizeKeys().size)
    }

    @Test
    fun deletingTheActiveConfig_whenClearingActiveFails_keepsSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        keyValueStorage.failWritesFor += "savedconfig.active"
        assertIs<ConfigWriteResultType.Failed>(configs.delete("foo"))
        keyValueStorage.failWritesFor.clear()
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun deletingAConfig_whenTheActiveKeyCannotBeRead_keepsSizes() = runTest {
        configs.saveAsActive("foo", configToml())
        saveAz()
        keyValueStorage.failReads = true
        assertIs<ConfigWriteResultType.Failed>(configs.delete("foo"))
        keyValueStorage.failReads = false
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun endingThePreview_whenClearingItsFlagFails_keepsSizes() = runTest {
        configs.setPreview(configToml())
        saveAz(ConfigSourceType.Preview)
        keyValueStorage.failWritesFor += "savedconfig.preview"
        assertIs<ConfigWriteResultType.Failed>(configs.clearPreview())
        keyValueStorage.failWritesFor.clear()
        assertEquals(ConfigSourceType.Preview, loaded().source)
        assertEquals(GEOMETRY, layout("az").geometry)
    }

    @Test
    fun changingTheActiveConfig_whenEndingThePreviewFails_keepsThePreviewsSizes() = runTest {
        configs.save("bar", configToml())
        configs.setPreview(configToml())
        saveAz(ConfigSourceType.Preview)
        keyValueStorage.failWritesFor += "savedconfig.preview"
        assertIs<ConfigWriteResultType.Failed>(configs.setActive("bar"))
        keyValueStorage.failWritesFor.clear()
        assertEquals(ConfigSourceType.Preview, loaded().source)
        assertEquals(GEOMETRY, layout("az").geometry)
    }
}
