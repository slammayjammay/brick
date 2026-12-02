package io.scottmckenzie.brick.configeditor

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Structural layout mutations (add/rename/delete) touch the whole
// `layouts` list rather than one field, so a regression here has a much
// bigger blast radius than a single-field edit -- worth covering even
// though no other configeditor test exercises ConfigEditorUI itself yet.
@RunWith(AndroidJUnit4::class)
class ConfigEditorUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val twoLayoutToml = """
        [layouts.first.cells.r0c0]
        center = "a"

        [layouts.second.cells.r0c0]
        center = "b"
    """.trimIndent()

    private fun launch(toml: String): ConfigEditor {
        val editor = (ConfigEditor.open(toml) as ConfigEditorOpenResultType.Opened).editor
        composeTestRule.setContent {
            ConfigEditorUI(
                editor = editor,
                onCopyToml = {},
                onMessage = {},
            )
        }
        return editor
    }

    @Test
    fun addLayout_addsNewLayoutWithoutDisturbingExisting() {
        val editor = launch(twoLayoutToml)

        composeTestRule.onNodeWithTag("configEditorCurrentlyEditingDropdown").performClick()
        composeTestRule.onNodeWithTag("configEditorAddLayoutOption").performClick()
        composeTestRule.onNodeWithTag("addLayoutDialogCreate").performClick()
        composeTestRule.waitForIdle()

        val layouts = editor.draft.layoutsByName
        assertEquals(3, layouts.size)
        assertTrue(layouts.containsKey("first"))
        assertTrue(layouts.containsKey("second"))
        assertTrue(layouts.containsKey("new_layout"))
    }

    @Test
    fun renameLayout_renamesKeyAndKeepsOtherLayouts() {
        val editor = launch(twoLayoutToml)

        composeTestRule.onNodeWithTag("configEditorRenameLayout-first").performClick()
        composeTestRule.onNodeWithTag("configEditorRenameLayoutField").performTextReplacement("renamed")
        composeTestRule.onNodeWithTag("configEditorRenameLayoutConfirm").performClick()
        composeTestRule.waitForIdle()

        val layouts = editor.draft.layoutsByName
        assertEquals(2, layouts.size)
        assertFalse(layouts.containsKey("first"))
        assertTrue(layouts.containsKey("renamed"))
        assertTrue(layouts.containsKey("second"))
    }

    @Test
    fun deleteLayout_removesOnlyThatLayout() {
        val editor = launch(twoLayoutToml)

        composeTestRule.onNodeWithTag("configEditorDeleteLayout-first").performClick()
        composeTestRule.onNodeWithTag("configEditorDeleteLayoutConfirm").performClick()
        composeTestRule.waitForIdle()

        val layouts = editor.draft.layoutsByName
        assertEquals(setOf("second"), layouts.keys)
    }

    @Test
    fun rawTomlEditor_prefillsCurrentStateAndAppliesEdits() {
        val editor = launch(twoLayoutToml)

        composeTestRule.onNodeWithTag("configEditorCurrentlyEditingDropdown").performClick()
        composeTestRule.onNodeWithTag("configEditorRawTomlOption").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("rawTomlInput").assertTextContains("first", substring = true)

        composeTestRule.onNodeWithTag("rawTomlInput").performTextReplacement(
            """
            [layouts.first.cells.r0c0]
            center = "a"

            [layouts.second.cells.r0c0]
            center = "b"

            [layouts.third.cells.r0c0]
            center = "c"
            """.trimIndent(),
        )
        composeTestRule.onNodeWithTag("rawTomlApply").performClick()
        composeTestRule.waitForIdle()

        val layouts = editor.draft.layoutsByName
        assertEquals(setOf("first", "second", "third"), layouts.keys)
    }

    // Applying raw TOML that renames the layout the user was on closes that
    // layout's screen and shows the first layout instead.
    @Test
    fun rawTomlEditor_applyThatRenamesActiveLayout_fallsBackToFirstLayout() {
        launch(twoLayoutToml)

        composeTestRule.onNodeWithTag("configEditorCurrentlyEditingDropdown").performClick()
        composeTestRule.onNodeWithTag("configEditorRawTomlOption").performClick()
        composeTestRule.waitForIdle()

        // Rename "first" to "renamed"; keep "second".
        composeTestRule.onNodeWithTag("rawTomlInput").performTextReplacement(
            """
            [layouts.renamed.cells.r0c0]
            center = "a"

            [layouts.second.cells.r0c0]
            center = "b"
            """.trimIndent(),
        )
        composeTestRule.onNodeWithTag("rawTomlApply").performClick()
        composeTestRule.waitForIdle()

        // The body is a real layout editor for the surviving first layout,
        // not a blank screen pointed at the gone "first".
        composeTestRule.onNodeWithTag("configEditorRenameLayout-renamed").assertExists()
        composeTestRule.onNodeWithTag("configEditorRenameLayout-first").assertDoesNotExist()
    }

    @Test
    fun rawTomlEditor_navigatingAwayWithoutApplyingDiscardsEdits() {
        val editor = launch(twoLayoutToml)

        composeTestRule.onNodeWithTag("configEditorCurrentlyEditingDropdown").performClick()
        composeTestRule.onNodeWithTag("configEditorRawTomlOption").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rawTomlInput").performTextReplacement("not valid {{{")
        composeTestRule.onNodeWithTag("rawTomlBack").performClick()
        composeTestRule.waitForIdle()

        val layouts = editor.draft.layoutsByName
        assertEquals(setOf("first", "second"), layouts.keys)
    }
}
