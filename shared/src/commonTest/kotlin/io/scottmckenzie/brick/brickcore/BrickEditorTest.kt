package io.scottmckenzie.brick.brickcore

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.textfield.InMemoryTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class BrickEditorTest {

    // An editor over [text], with the cursor at its end, started on the
    // layout [config] picks for its field.
    private fun testBrickEditor(config: ConfigType, text: String = ""): BrickEditor =
        BrickEditor(
            config,
            CoroutineScope(Dispatchers.Unconfined),
            InMemoryTextEditor(TextFieldState(text, TextRange(text.length)), FieldTraitsType.Plain),
        ).also { it.startInput(config) }

    // An editor over "Brick", with the cursor at its end.
    private val editingField = TextFieldState("Brick", TextRange(5))
    private fun editingEditor() = BrickEditor(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        InMemoryTextEditor(editingField, FieldTraitsType.Plain),
    ).also { it.startInput(ONE_KEY_CONFIG) }

    private fun revertEditor() = testBrickEditor(
        parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "${'$'}SwitchLayout:temp:2"

            [layouts.temp.cells.r0c0]
            center = "t"

            [layouts.temp.cells.r0c1]
            center = "${'$'}KeyOrInsert:Enter"
        """),
    )

    private fun BrickEditor.tap(col: Int) {
        onInput(0, col, GestureEventType.Started)
        onInput(0, col, GestureEventType.Released(emptyList()))
    }

    private val BrickEditor.layoutName get() = state.value.activeLayout?.name

    @Test fun insertEditsTheInMemoryText() {
        val editor = editingEditor()
        editor.handleCommandOrSequence(ImeCommandType.Insert("!"))
        assertEquals("Brick!", editingField.text.toString())
    }

    @Test fun undoLastInsertRemovesTheInsert() {
        val editor = editingEditor()
        editor.handleCommandOrSequence(ImeCommandType.Insert("abc"))
        editor.handleCommandOrSequence(ImeCommandType.UndoLastInsert)
        assertEquals("Brick", editingField.text.toString())
    }

    @Test fun findCharMovesTheCursor() {
        val editor = editingEditor()
        editor.handleCommandOrSequence(FindCharCommandType.FindCharPrev('r', FindCharFlags()))
        assertEquals(2, editingField.selection.end)
    }

    @Test fun switchLayout_revertsAfterConfiguredInsertCount() {
        val editor = revertEditor()
        editor.tap(0)
        assertEquals("temp", editor.layoutName)
        editor.tap(0)
        assertEquals("temp", editor.layoutName)
        editor.tap(0)
        assertEquals("main", editor.layoutName)
    }

    @Test fun switchLayout_nonCommittingKeyOrInsert_doesNotCount() {
        val editor = revertEditor()
        editor.tap(0)
        editor.tap(1)
        editor.tap(1)
        assertEquals("temp", editor.layoutName)
        editor.tap(0)
        editor.tap(0)
        assertEquals("main", editor.layoutName)
    }

    // --- order of the layers ---

    // main, a one-shot layer, and another layer.
    private fun layersEditor(rules: String = "") = testBrickEditor(layersConfig(rules), text = "ab")

    private fun layersConfig(rules: String = "") = parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "m"

            [layouts.temp.cells.r0c0]
            center = "t"

            [layouts.other.cells.r0c0]
            center = "s"
        """ + rules)

    // Each way of switching layout ends the countdown.

    @Test fun switchByCommand_endsTheCountdown() {
        val editor = layersEditor()
        editor.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        editor.handleCommandOrSequence(ImeCommandType.SwitchLayout("other", null))
        editor.handleCommandOrSequence(ImeCommandType.Insert("c"))
        assertEquals("other", editor.layoutName)
    }

    @Test fun switchByFieldFocus_endsTheCountdown() {
        val config = layersConfig(
            """
                [config.on_host_field_detect]
                text = { kind = "text", commands = "${'$'}SwitchLayout:other" }
            """,
        )
        val editor = testBrickEditor(config, text = "ab")
        editor.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        editor.startInput(config)
        assertEquals("other", editor.layoutName)
        editor.handleCommandOrSequence(ImeCommandType.Insert("c"))
        assertEquals("other", editor.layoutName)
    }

    // A findChar armed in the last field must not take the new field's rule.
    @Test fun fieldFocus_clearsTheFindCharArmBeforeTheRule() {
        val config = layersConfig(
            """
                [config.on_host_field_detect]
                text = { kind = "text", commands = "${'$'}SwitchLayout:temp" }
            """,
        )
        val editor = testBrickEditor(config, text = "ab")
        editor.handleCommandOrSequence(ImeCommandType.SwitchLayout("main", null))
        editor.handleCommandOrSequence(FindCharCommandType.FindCharEnterNext(FindCharFlags()))
        editor.startInput(config)
        assertEquals("temp", editor.layoutName)
    }

    // The first-layout fallback is not a command, so a findChar the rule armed
    // cannot take it.
    @Test fun fieldFocus_firstLayoutFallbackIsNotTakenByARuleArmedFindChar() {
        val editor = layersEditor(
            """
                [config.on_host_field_detect]
                text = { kind = "text", commands = "${'$'}FindCharEnterNext" }
            """,
        )
        assertEquals("main", editor.layoutName)
    }
}
