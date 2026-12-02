package io.scottmckenzie.brick.companion

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.scottmckenzie.brick.applanguage.AppLanguageSettingAndroid
import io.scottmckenzie.brick.configtoml.parseOrThrow
import io.scottmckenzie.brick.savedconfig.ActiveConfigResultType
import io.scottmckenzie.brick.savedconfig.ActiveConfigType
import io.scottmckenzie.brick.savedconfig.ActiveNameResultType
import io.scottmckenzie.brick.savedconfig.ConfigListResultType
import io.scottmckenzie.brick.savedconfig.ConfigReadResultType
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConfigEditorScreenUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val savedConfigs = SavedConfigsAndroid.get(context)
    private val clipboard = ClipboardAndroid(context)

    @Before
    @After
    fun clearConfigs() = runBlocking {
        savedConfigs.clearPreview()
        savedConfigs.setActive(null)
        val list = savedConfigs.list() as ConfigListResultType.Found
        list.names.forEach { savedConfigs.delete(it) }
    }

    // Opens the app and taps through to the config editor screen.
    private fun openConfigEditor() {
        val platform = CompanionPlatform(
            savedConfigs = savedConfigs,
            clipboard = clipboard,
            userFiles = UserFilesAndroid,
            systemKeyboardSetup = {},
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
        composeTestRule.onNodeWithText("Config Editor").performClick()
        composeTestRule.waitForIdle()
    }

    private fun activeIs(name: String) = ActiveNameResultType.Found(ActiveConfigType.Saved(name))

    private fun activeUserText(): String? = runBlocking {
        (savedConfigs.loadActive() as? ActiveConfigResultType.Found)
            ?.takeIf { it.active is ActiveConfigType.Saved }
            ?.text
    }

    // The config loads asynchronously (LaunchedEffect reads the bundled
    // asset/custom file); wait for it before interacting.
    private fun waitForLoad() {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithTag("configEditorCurrentlyEditingDropdown")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    // The Save dialog opens asynchronously: its click handler works out
    // the prefilled name off the main thread first, so the dialog is not
    // on screen the instant performClick() returns.
    private fun waitForSaveDialog() {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithTag("saveAsNameField")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    // Saving writes on a background thread and only then posts the
    // snackbar, so waiting for the snackbar also means the save is done.
    private fun waitForText(text: String) {
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText(text)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    // null until the active config both exists and parses.
    private fun savedCellLabel(): String? = runCatching {
        val parsed = parseOrThrow(activeUserText()!!)
        parsed.layoutsByName.getValue("az").cells[0][0].label
    }.getOrNull()

    // Guards against a serialization regression silently corrupting a
    // user's real config: what Save writes to disk must round-trip
    // through the parser and match what was actually loaded.
    @Test
    fun save_withoutEdits_writesParseableFileMatchingLoadedConfig() {
        openConfigEditor()
        waitForLoad()

        composeTestRule.onNodeWithText("Save").performClick()
        waitForSaveDialog()
        composeTestRule.onNodeWithTag("saveAsConfirm").performClick()
        waitForText("Saved as \"custom_config\".")
        composeTestRule.onNodeWithText("Saved as \"custom_config\".").assertExists()

        assertEquals(activeIs("custom_config"), runBlocking { savedConfigs.active() })
        val parsed = parseOrThrow(activeUserText()!!)
        assertTrue(parsed.layoutsByName.containsKey("az"))
    }

    // End-to-end regression check for the cell screen's draft/apply flow: an
    // edit made two screens deep (a cell's label, committed via the cell
    // screen's own Apply) must actually reach the file the root
    // Save button writes. The Save button writes on a background thread, so
    // this waits on the saved config itself.
    @Test
    fun save_afterEditingCellLabelViaCellEditor_persistsEditToFile() {
        openConfigEditor()
        waitForLoad()

        composeTestRule.onNodeWithTag("brick-key-0-0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cellEditorLabel").performTextReplacement("zz")
        composeTestRule.onNodeWithTag("cellEditorApply").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Save").performClick()
        waitForSaveDialog()
        composeTestRule.onNodeWithTag("saveAsConfirm").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) { savedCellLabel() == "zz" }

        assertEquals("zz", savedCellLabel())
    }

    // The name prompt defaults to "custom_config" for the untouched
    // bundled layout (or the active saved config's own name, once one
    // exists); typing over it saves under that name and makes it active.
    @Test
    fun save_withCustomName_savesNamedConfigAndMakesItActive() {
        openConfigEditor()
        waitForLoad()

        composeTestRule.onNodeWithText("Save").performClick()
        waitForSaveDialog()
        composeTestRule.onNodeWithTag("saveAsNameField").performTextReplacement("my_layout")
        composeTestRule.onNodeWithTag("saveAsConfirm").performClick()
        waitForText("Saved as \"my_layout\".")
        composeTestRule.onNodeWithText("Saved as \"my_layout\".").assertExists()

        assertEquals(activeIs("my_layout"), runBlocking { savedConfigs.active() })
        assertTrue(runBlocking { savedConfigs.load("my_layout") } is ConfigReadResultType.Found)
    }

    // D3: when the active config cannot be parsed, the editor body never
    // composes. The screen must say so with a persistent inline banner, and
    // it must not offer Save / Try out buttons that would silently no-op.
    @Test
    fun load_ofUnparseableConfig_showsPersistentBannerAndDisablesButtons() {
        runBlocking { savedConfigs.saveAsActive("broken", "not valid toml [[[") }
        openConfigEditor()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodesWithText("Could not open config", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithText("Could not open config", substring = true).assertExists()

        composeTestRule.onNodeWithText("Save").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Try out").assertIsNotEnabled()
    }
}
