package io.scottmckenzie.brick.savedconfig

import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.flat
import io.scottmckenzie.brick.storage.FileStorageFake
import io.scottmckenzie.brick.storage.KeyValueStorageFake
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Minimal valid config whose single layout name identifies which config was
// loaded.
private fun layoutToml(name: String) = """
    [layouts.$name.cells.r0c0]
    center = "a"
"""

// Parses, but its geometry's 'left' + 'width' exceeds 1.0 once resolved.
private const val INVALID_TOML = """
    [global.layouts_config.geometry]
    left = 0.5
    width = 0.6
    [layouts.broken.cells.r0c0]
    center = "a"
"""

class ConfigLoaderTest {
    private val fileStorage = FileStorageFake()
    private val keyValueStorage = KeyValueStorageFake()
    private val configs = SavedConfigs(
        fileStorage,
        keyValueStorage,
        readDefault = { DefaultConfigTextResultType.Found(layoutToml("default")) },
    )
    private val loader = ConfigLoader(configs)

    // The one layout of each new config loaded, in order.
    private val loaded = mutableListOf<String>()
    // The fallback message of each load that fell back to the default.
    private val fallbacks = mutableListOf<DisplayText>()
    private var last: ConfigType? = null

    private suspend fun reload() {
        val result = assertIs<ConfigLoadResultType.Loaded>(loader.load())
        if (result.config !== last) loaded += result.config.layouts.single().name
        last = result.config
        fallbacks += result.notices.filter { (it as? DisplayText.Resource)?.key == "saved_config_load_fallback" }
    }

    // --- active config ---

    @Test
    fun nothingActive_loadsDefault() = runTest {
        reload()
        assertEquals(listOf("default"), loaded)
        assertEquals(0, fallbacks.size)
    }

    @Test
    fun activeUserConfig_loads() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        reload()
        assertEquals(listOf("work"), loaded)
    }

    @Test
    fun preview_loadsOverTheActiveConfig() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        configs.setPreview(layoutToml("preview"))
        reload()
        assertEquals(listOf("preview"), loaded)
    }

    @Test
    fun repeatedReload_isUnchanged() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        reload()
        reload()
        assertEquals(listOf("work"), loaded)
    }

    @Test
    fun resavingActiveConfig_reloads() = runTest {
        configs.saveAsActive("work", layoutToml("v1"))
        reload()
        configs.save("work", layoutToml("v2"))
        reload()
        assertEquals(listOf("v1", "v2"), loaded)
    }

    @Test
    fun switchingActiveConfig_reloads() = runTest {
        configs.saveAsActive("a", layoutToml("a"))
        configs.save("b", layoutToml("b"))
        reload()
        configs.setActive("b")
        reload()
        assertEquals(listOf("a", "b"), loaded)
    }

    @Test
    fun deletingActiveConfig_loadsDefaultWithoutFallingBack() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        reload()
        configs.delete("work")
        reload()
        assertEquals(listOf("work", "default"), loaded)
        assertEquals(0, fallbacks.size)
    }

    @Test
    fun invalidActiveConfig_fallsBackEveryLoad() = runTest {
        configs.saveAsActive("work", INVALID_TOML)
        reload()
        reload()
        assertEquals(listOf("default", "default"), loaded)
        assertEquals(2, fallbacks.size)
    }

    @Test
    fun invalidActiveConfig_givesTheReason() = runTest {
        configs.saveAsActive("work", INVALID_TOML)
        reload()
        assertEquals(
            listOf<DisplayText>(
                DisplayText.Resource(
                    "saved_config_load_fallback",
                    listOf(
                        DisplayText.Resource(
                            "toml_problem_at",
                            listOf("layouts.broken", DisplayText.Resource("config_geometry_left_width")),
                        ),
                    ),
                ),
            ),
            fallbacks,
        )
    }

    @Test
    fun unparseableActiveConfig_givesTheReason() = runTest {
        configs.saveAsActive("work", "[layouts.main.cells.r0c0]\ncenter = 5")
        reload()
        assertEquals(1, fallbacks.size)
        assertTrue(fallbacks.single().flat().startsWith("saved_config_load_fallback("), fallbacks.single().flat())
    }

    @Test
    fun missingActiveFile_givesTheReason() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        fileStorage.files.clear()
        reload()
        assertEquals(listOf<DisplayText>(fellBack(DisplayText.Resource("saved_config_active_missing", listOf("work")))), fallbacks)
    }

    @Test
    fun unreadableActiveConfig_fallsBack() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        fileStorage.failAll = true
        reload()
        assertEquals(listOf("default"), loaded)
        assertEquals(1, fallbacks.size)
    }

    @Test
    fun oversizedActiveConfig_fallsBack() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        fileStorage.files["user-work.toml"] = "#".repeat(SavedConfigs.MAX_BYTES + 1)
        reload()
        assertEquals(listOf("default"), loaded)
        assertEquals(1, fallbacks.size)
    }

    @Test
    fun activeFileMissing_fallsBack() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        fileStorage.files.clear()
        reload()
        assertEquals(listOf("default"), loaded)
        assertEquals(1, fallbacks.size)
    }

    @Test
    fun unreadableStore_fallsBackEveryLoad() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        keyValueStorage.failReads = true
        reload()
        reload()
        assertEquals(listOf("default", "default"), loaded)
        assertEquals(2, fallbacks.size)
    }

    // --- preview ---

    @Test
    fun switchingToAnotherConfig_namesTheNewSource() = runTest {
        configs.saveAsActive("work", layoutToml("same"))
        loader.load()
        configs.saveAsActive("home", layoutToml("same"))
        val second = assertIs<ConfigLoadResultType.Loaded>(loader.load())
        assertEquals(ConfigSourceType.Saved("home"), second.source)
    }

    @Test
    fun preview_winsOverActiveConfig() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        configs.setPreview(layoutToml("preview"))
        reload()
        assertEquals(listOf("preview"), loaded)
    }

    @Test
    fun reloadDuringPreview_isUnchanged() = runTest {
        configs.setPreview(layoutToml("preview"))
        reload()
        reload()
        assertEquals(listOf("preview"), loaded)
    }

    @Test
    fun newPreview_loads() = runTest {
        configs.setPreview(layoutToml("v1"))
        reload()
        configs.setPreview(layoutToml("v2"))
        reload()
        assertEquals(listOf("v1", "v2"), loaded)
    }

    @Test
    fun clearingPreview_restoresActiveConfig() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        configs.setPreview(layoutToml("preview"))
        reload()
        configs.clearPreview()
        reload()
        assertEquals(listOf("preview", "work"), loaded)
    }

    @Test
    fun clearingPreview_restoresDefault() = runTest {
        configs.setPreview(layoutToml("preview"))
        reload()
        configs.clearPreview()
        reload()
        assertEquals(listOf("preview", "default"), loaded)
    }

    @Test
    fun savingActiveConfigDuringPreview_loadsItInsteadOfThePreview() = runTest {
        configs.setPreview(layoutToml("preview"))
        reload()
        configs.saveAsActive("work", layoutToml("work"))
        reload()
        assertEquals(listOf("preview", "work"), loaded)
    }

    @Test
    fun invalidPreview_fallsBack() = runTest {
        configs.setPreview(INVALID_TOML)
        reload()
        assertEquals(listOf("default"), loaded)
        assertEquals(1, fallbacks.size)
    }

    @Test
    fun previewFileMissing_fallsBack() = runTest {
        configs.setPreview(layoutToml("preview"))
        fileStorage.files.remove("preview.toml")
        reload()
        assertEquals(listOf("default"), loaded)
        assertEquals(1, fallbacks.size)
    }

    // --- default config ---

    @Test
    fun unreadableDefault_loadFails() = runTest {
        val loader = ConfigLoader(failingDefault("no default"))
        assertEquals(ConfigLoadResultType.Failed(DisplayText.Plain("no default")), loader.load())
    }

    @Test
    fun failedLoad_isRetried() = runTest {
        var defaultResult: DefaultConfigTextResultType = DefaultConfigTextResultType.Failed(DisplayText.Plain("no default"))
        val loader = ConfigLoader(SavedConfigs(fileStorage, keyValueStorage, readDefault = { defaultResult }))
        assertIs<ConfigLoadResultType.Failed>(loader.load())
        defaultResult = DefaultConfigTextResultType.Found(layoutToml("default"))
        val result = assertIs<ConfigLoadResultType.Loaded>(loader.load())
        assertEquals("default", result.config.layouts.single().name)
    }

    @Test
    fun unreadableDefault_activeConfigStillLoads() = runTest {
        val configs = failingDefault("no default")
        configs.saveAsActive("work", layoutToml("work"))
        val result = assertIs<ConfigLoadResultType.Loaded>(ConfigLoader(configs).load())
        assertEquals("work", result.config.layouts.single().name)
    }

    @Test
    fun unreadableDefault_invalidActiveConfigFails() = runTest {
        val configs = failingDefault("no default")
        configs.saveAsActive("work", INVALID_TOML)
        assertEquals(ConfigLoadResultType.Failed(DisplayText.Plain("no default")), ConfigLoader(configs).load())
    }

    @Test
    fun loadDefault_isTheDefaultEvenWhileASavedConfigIsActive() = runTest {
        configs.saveAsActive("work", layoutToml("work"))
        val result = assertIs<ConfigLoadResultType.Loaded>(loader.loadDefault())
        assertEquals("default", result.config.layouts.single().name)
        assertEquals(emptyList(), result.notices)
    }

    @Test
    fun loadDefault_savedSizeOfTheDefault_isIgnored() = runTest {
        val geometry = GeometryType(left = 0.1f, width = 0.8f, height = 0.3f, lift = 0.1f)
        val weights = GridWeightsType(rowWeights = listOf(1f), colWeights = listOf(1f))
        assertEquals(
            ConfigWriteResultType.Success,
            configs.saveSize(ConfigSourceType.Default, null, "default", geometry, weights),
        )
        val result = assertIs<ConfigLoadResultType.Loaded>(loader.loadDefault())
        assertNotEquals(geometry, result.config.layouts.single().geometry)
    }

    @Test
    fun loadDefault_unreadableDefault_fails() = runTest {
        val loader = ConfigLoader(failingDefault("no default"))
        assertEquals(ConfigLoadResultType.Failed(DisplayText.Plain("no default")), loader.loadDefault())
    }

    @Test
    fun loadDefault_invalidDefault_fails() = runTest {
        val invalid = SavedConfigs(fileStorage, keyValueStorage, readDefault = { DefaultConfigTextResultType.Found(INVALID_TOML) })
        val result = assertIs<ConfigLoadResultType.Failed>(ConfigLoader(invalid).loadDefault())
        assertTrue(result.message.flat().startsWith("saved_config_default_invalid("), result.message.flat())
    }

    private fun failingDefault(message: String) =
        SavedConfigs(fileStorage, keyValueStorage, readDefault = { DefaultConfigTextResultType.Failed(DisplayText.Plain(message)) })

    private fun fellBack(reason: DisplayText): DisplayText = DisplayText.Resource("saved_config_load_fallback", listOf(reason))

    @Test
    fun activeKeyPointingToNoFile_fallsBackEveryLoad() = runTest {
        keyValueStorage.values["savedconfig.active"] = "user-gone.toml"
        reload()
        reload()
        assertEquals(listOf("default", "default"), loaded)
        assertEquals(
            List<DisplayText>(2) { fellBack(DisplayText.Resource("saved_config_active_missing", listOf("gone"))) },
            fallbacks,
        )
    }

    @Test
    fun malformedActiveKey_fallsBackToDefault() = runTest {
        val keys = listOf("", "garbage", "user-", "user-.toml", "user-foo", "preview.toml", "../user-foo.toml")
        val notFallenBack = keys.filter { key ->
            fileStorage.files[key] = layoutToml("stray")
            keyValueStorage.values["savedconfig.active"] = key
            val result = loader.load()
            !(result is ConfigLoadResultType.Loaded &&
                result.source == ConfigSourceType.Default &&
                result.config.layouts.map { it.name } == listOf("default") &&
                result.notices.size == 1)
        }
        assertEquals(emptyList(), notFallenBack)
    }

    @Test
    fun garbageActiveKey_replacedByASavedConfig_loadsItWithoutFallingBack() = runTest {
        keyValueStorage.values["savedconfig.active"] = "garbage"
        reload()
        configs.saveAsActive("work", layoutToml("work"))
        reload()
        assertEquals(listOf("default", "work"), loaded)
        assertEquals(1, fallbacks.size)
    }
}
