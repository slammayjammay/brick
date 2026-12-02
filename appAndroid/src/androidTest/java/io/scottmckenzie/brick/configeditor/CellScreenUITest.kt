package io.scottmckenzie.brick.configeditor

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.gesture.DirectionType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// The cell screen holds label and action edits as a draft: Apply must commit
// the whole draft (label + every gesture binding, including ones edited on the
// action screen) in one edit, and Back must discard it.
@RunWith(AndroidJUnit4::class)
class CellScreenUITest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val original = PartialKeyCellType(
        gestures = mapOf(
            emptyList<DirectionType>() to PartialKeybindingType("orig", ImeCommandType.Insert("orig")),
        ),
        label = "orig",
    )

    // Opens the editor on a layout whose r0c0 holds [original], plus
    // [otherCells], and taps r0c0 to open its screen.
    private fun openCell(otherCells: String = ""): ConfigEditor {
        val toml = """
            [layouts.first.cells.r0c0]
            label = "orig"
            center = { label = "orig", command = "orig" }
        """.trimIndent() + "\n" + otherCells.trimIndent()
        val editor = (ConfigEditor.open(toml) as ConfigEditorOpenResultType.Opened).editor
        composeTestRule.setContent {
            ConfigEditorUI(editor = editor, onCopyToml = {}, onMessage = {})
        }
        composeTestRule.onNodeWithTag("brick-key-0-0").performClick()
        composeTestRule.waitForIdle()
        return editor
    }

    private fun cellOf(editor: ConfigEditor): PartialKeyCellType =
        editor.draft.layoutsByName.getValue("first").cells[0][0]

    @Test
    fun apply_commitsBothLabelAndActionEditsTogether() {
        val editor = openCell()

        composeTestRule.onNodeWithTag("cellEditorLabel").performTextReplacement("hi")

        composeTestRule.onNodeWithTag("cellEditorEditGesture-center").performClick()
        composeTestRule.onNodeWithTag("cellActionEditorLabel").performTextReplacement("h")
        composeTestRule.onNodeWithTag("cellActionEditorCommand-0").performTextReplacement("h")
        composeTestRule.onNodeWithTag("cellActionEditorApply").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("cellEditorApply").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val expected = PartialKeyCellType(
            gestures = mapOf(emptyList<DirectionType>() to PartialKeybindingType("h", ImeCommandType.Insert("h"))),
            label = "hi",
        )
        assertEquals(expected, cellOf(editor))
    }

    // Clearing the label box means "no label" (null), not "explicit blank"
    // (""). The box can't otherwise get back to null once touched.
    @Test
    fun clearingLabel_commitsNullNotBlank() {
        val editor = openCell()

        composeTestRule.onNodeWithTag("cellEditorLabel").performTextClearance()
        composeTestRule.onNodeWithTag("cellEditorApply").performClick()
        composeTestRule.waitForIdle()

        assertEquals(original.copy(label = null), cellOf(editor))
    }

    @Test
    fun back_discardsEditsWithoutApplying() {
        val editor = openCell()

        composeTestRule.onNodeWithTag("cellEditorLabel").performTextReplacement("changed")
        composeTestRule.onNodeWithTag("cellEditorBack").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("cellEditorLabel").assertDoesNotExist()
        assertEquals(original, cellOf(editor))
    }

    private val copySource = """
        [layouts.first.cells.r0c1]
        name = "src"
        label = "s"
        center = { label = "c", command = "c" }
        down = { label = "d", command = "d" }
    """

    private fun pickCopySource() {
        composeTestRule.onNodeWithTag("cellEditorCopyFromCell").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyLayoutDropdown").performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyLayoutDropdown-option-first").performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyCellDropdown").performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyCellDropdown-option-(r0c1) src").performClick()
        composeTestRule.waitForIdle()
    }

    // Kept fields overwrite or add to the cell; removed ones leave the cell's
    // own value.
    @Test
    fun copy_appliesKeptFieldsOverTheCell() {
        val editor = openCell(copySource)

        pickCopySource()
        composeTestRule.onNodeWithTag("cellEditorCopyRemove-label").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyRemove-gesture-down").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyConfirm").performClick()
        composeTestRule.onNodeWithTag("cellEditorApply").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val expected = PartialKeyCellType(
            gestures = mapOf(emptyList<DirectionType>() to PartialKeybindingType("c", ImeCommandType.Insert("c"))),
            label = "orig",
            name = "src",
        )
        assertEquals(expected, cellOf(editor))
    }

    @Test
    fun copy_isDisabledUntilACellIsPickedAndAfterEveryFieldIsRemoved() {
        openCell(copySource)

        composeTestRule.onNodeWithTag("cellEditorCopyFromCell").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("cellEditorCopyConfirm").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("cellEditorCopyCancel").performClick()
        pickCopySource()
        composeTestRule.onNodeWithTag("cellEditorCopyConfirm").assertIsEnabled()

        for (tag in listOf("name", "label", "gesture-center", "gesture-down")) {
            composeTestRule.onNodeWithTag("cellEditorCopyRemove-$tag").performScrollTo().performClick()
        }
        composeTestRule.onNodeWithTag("cellEditorCopyConfirm").assertIsNotEnabled()
    }
}
