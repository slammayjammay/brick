package io.scottmckenzie.brick.companion

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.scottmckenzie.brick.applanguage.AppLanguageSettingAndroid
import io.scottmckenzie.brick.savedconfig.ActiveConfigResultType
import io.scottmckenzie.brick.savedconfig.ActiveConfigType
import io.scottmckenzie.brick.savedconfig.ActiveNameResultType
import io.scottmckenzie.brick.savedconfig.ConfigListResultType
import io.scottmckenzie.brick.savedconfig.ConfigReadResultType
import io.scottmckenzie.brick.savedconfig.DefaultConfigTextResultType
import io.scottmckenzie.brick.savedconfig.SavedConfigsAndroid
import io.scottmckenzie.brick.savedtranslation.SavedTranslations
import io.scottmckenzie.brick.storage.FileStorageAndroid
import io.scottmckenzie.brick.storage.KeyValueStorageAndroid
import io.scottmckenzie.brick.textfield.ClipboardAndroid
import io.scottmckenzie.brick.uilocalization.EnglishLocaleFile
import io.scottmckenzie.brick.userfiles.UserFilesAndroid
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeyboardConfigScreenUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val savedConfigs = SavedConfigsAndroid.get(context)

    private val defaultConfigText
        get() = (runBlocking { savedConfigs.loadDefault() } as DefaultConfigTextResultType.Found).text

    private val validToml = """
        [layouts.test.cells.r0c0]
        center = "a"
    """

    // Parses fine as TOML but has no [layouts] table, so
    // ConfigToml.parse rejects it with "config has no layouts".
    private val noLayoutsToml = """
        [global.layouts_config]
        gesture_threshold = 20
    """

    @Before
    @After
    fun clearConfigs() = runBlocking {
        savedConfigs.clearPreview()
        savedConfigs.setActive(null)
        val list = savedConfigs.list() as ConfigListResultType.Found
        list.names.forEach { savedConfigs.delete(it) }
    }

    private fun activeText(): String? = runBlocking {
        when (val active = savedConfigs.loadActive()) {
            is ActiveConfigResultType.Found -> active.text
            is ActiveConfigResultType.Failed -> null
        }
    }

    private fun activeIs(active: ActiveConfigType) = ActiveNameResultType.Found(active)

    private fun saveNamedConfig(text: String) = runBlocking {
        savedConfigs.save("work_layout", text)
    }

    // Opens the app and taps through to the keyboard config screen.
    private fun openKeyboardConfig() {
        val platform = CompanionPlatform(
            savedConfigs = savedConfigs,
            clipboard = ClipboardAndroid(context),
            userFiles = UserFilesAndroid,
            systemKeyboardSetup = null,
            savedTranslations = SavedTranslations(
                FileStorageAndroid(context),
                KeyValueStorageAndroid(context),
                EnglishLocaleFile::read,
                AppLanguageSettingAndroid(context),
            ),
        )
        composeTestRule.setContent { AppNavUI(platform) }
        composeTestRule.onNodeWithText("Edit keyboard config").performClick()
        composeTestRule.waitForIdle()
    }

    // The keyboard config screen does its storage work on a background thread, so
    // dialogs open, lists fill, snackbars appear and configs change some
    // time after the click that triggered them -- never during it. Every
    // step below that depends on one of those has to wait for it.
    private fun waitForTag(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTagToVanish(tag: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
        }
    }

    private fun waitForText(text: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // Waits on storage rather than on a snackbar, for the cases where an
    // earlier snackbar is still on screen and this one is queued behind it
    // for longer than the timeout allows.
    private fun waitForActiveConfig(expected: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) { activeText() == expected }
    }

    // Nothing async here: the button's label is static content, present
    // from the first frame.
    @Test
    fun importButton_alwaysShowsImportText() {
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Import from file").assertExists()
    }

    @Test
    fun selectConfig_defaultResetsToDefaultConfig() {
        runBlocking { savedConfigs.saveAsActive("work_layout", validToml) }
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigDefault")
        composeTestRule.onNodeWithTag("selectConfigDefault").performClick()
        waitForActiveConfig(defaultConfigText)

        assertEquals(activeIs(ActiveConfigType.Default), runBlocking { savedConfigs.active() })
    }

    @Test
    fun selectConfig_loadsNamedSavedConfig() {
        saveNamedConfig(validToml)
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigActivate-work_layout")
        composeTestRule.onNodeWithTag("selectConfigActivate-work_layout").performClick()
        // The snackbar is posted after the write, so this also means the
        // storage assertions below are safe to make.
        waitForText("Loaded \"work_layout\".")
        composeTestRule.onNodeWithText("Loaded \"work_layout\".").assertExists()

        assertEquals(activeIs(ActiveConfigType.Saved("work_layout")), runBlocking { savedConfigs.active() })
        assertEquals(validToml, activeText())
    }

    // C10: a saved config the app would otherwise make active but that does
    // not resolve (no layouts) must be rejected here too, surfacing the
    // "config has no layouts" message, and the active config must be left
    // untouched.
    @Test
    fun selectConfig_rejectsConfigWithNoLayouts() {
        saveNamedConfig(noLayoutsToml)
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigActivate-work_layout")
        composeTestRule.onNodeWithTag("selectConfigActivate-work_layout").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("config has no layouts", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule
            .onNodeWithText("config has no layouts", substring = true)
            .assertExists()

        // The bad config was never made active.
        assertEquals(activeIs(ActiveConfigType.Default), runBlocking { savedConfigs.active() })
    }

    // The active config's name is stored, not recovered by comparing file
    // bytes.
    @Test
    fun selectConfig_storesActiveName() {
        saveNamedConfig(validToml)
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigActivate-work_layout")
        composeTestRule.onNodeWithTag("selectConfigActivate-work_layout").performClick()
        waitForText("Loaded \"work_layout\".")

        assertEquals(activeIs(ActiveConfigType.Saved("work_layout")), runBlocking { savedConfigs.active() })
    }

    @Test
    fun selectConfig_deletesNamedSavedConfig() {
        saveNamedConfig(validToml)
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigDelete-work_layout")
        composeTestRule.onNodeWithTag("selectConfigDelete-work_layout").performClick()
        composeTestRule.onNodeWithTag("selectConfigDeleteConfirm").performClick()
        waitForText("Deleted \"work_layout\".")
        composeTestRule.onNodeWithText("Deleted \"work_layout\".").assertExists()

        assertEquals(ConfigReadResultType.Missing, runBlocking { savedConfigs.load("work_layout") })
    }

    @Test
    fun selectConfig_deletingActiveConfigResetsToDefault() {
        saveNamedConfig(validToml)
        openKeyboardConfig()

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigActivate-work_layout")
        composeTestRule.onNodeWithTag("selectConfigActivate-work_layout").performClick()
        // The picker closes only once the load has actually been written,
        // so its disappearance is also the signal that reopening it is
        // safe -- and that the config really is the active one now, which
        // is the whole point of this test.
        waitForTagToVanish("selectConfigDefault")

        composeTestRule.onNodeWithText("Select saved").performClick()
        waitForTag("selectConfigDelete-work_layout")
        composeTestRule.onNodeWithTag("selectConfigDelete-work_layout").performClick()
        composeTestRule.onNodeWithTag("selectConfigDeleteConfirm").performClick()
        waitForActiveConfig(defaultConfigText)

        assertEquals(activeIs(ActiveConfigType.Default), runBlocking { savedConfigs.active() })
    }
}
