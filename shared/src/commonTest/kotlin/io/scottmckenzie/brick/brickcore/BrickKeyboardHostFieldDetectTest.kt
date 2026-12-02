package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import io.scottmckenzie.brick.textfield.TEST_TEXT_TRAITS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// How a field focus runs the on_host_field_detect rules against the traits
// the text editor reports, and picks the layout after a config load (loading
// itself picks none).
class BrickKeyboardHostFieldDetectTest {

    private val textEditor = FakeTextEditor()
    private val keyboard = BrickKeyboard(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = textEditor,
        systemActions = SystemActionsFake(),
    )
    private val listener = FakeVibrationListener(keyboard)
    private var config = ONE_KEY_CONFIG

    private val integerField = TEST_TEXT_TRAITS.copy(kind = FieldKindType.Integer)

    // Three layouts; `main` is first. Each one vibrates on action_choose, so
    // a missing buzz is not just "no layout with a vibration was open".
    private fun load(rules: String) {
        config = parseAndResolveOrThrow("""
            [config.on_host_field_detect]
            $rules
            [global.layouts_config.vibrate]
            action_choose = "KeyboardTap"
            [layouts.main.cells.r0c0]
            center = "m"
            [layouts.other.cells.r0c0]
            center = "o"
            [layouts.temp.cells.r0c0]
            center = "t"
        """)
        keyboard.load(config)
    }

    private fun focus(traits: FieldTraitsType) {
        textEditor.traits = traits
        keyboard.startInput(config)
    }

    // --- rules ---

    @Test fun `the rule matching the focused field runs`() {
        load("""
            text = { kind = "text", commands = "${'$'}SwitchLayout:temp" }
            integer = { kind = "integer", commands = "${'$'}SwitchLayout:other" }
        """)
        focus(integerField)
        assertEquals("other", keyboard.state.value.activeLayout.name)
        focus(TEST_TEXT_TRAITS)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun `the rule with more set traits wins`() {
        load("""
            any = { commands = "${'$'}SwitchLayout:other" }
            text = { kind = "text", commands = "${'$'}SwitchLayout:temp" }
        """)
        focus(TEST_TEXT_TRAITS)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a rule with no traits runs when nothing else matches`() {
        load("""
            text = { kind = "text", commands = "${'$'}SwitchLayout:temp" }
            any = { commands = "${'$'}SwitchLayout:other" }
        """)
        focus(integerField)
        assertEquals("other", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a rule match does not buzz`() {
        load("""any = { commands = "${'$'}SwitchLayout:other" }""")
        focus(integerField)
        assertEquals("other", keyboard.state.value.activeLayout.name)
        assertEquals(emptyList(), listener.played)
    }

    // --- picking the layout after a load ---

    @Test fun `after a load the rule picks the layout, not the first one`() {
        load("""text = { kind = "text", commands = "${'$'}SwitchLayout:other" }""")
        focus(TEST_TEXT_TRAITS)
        assertEquals("other", keyboard.state.value.activeLayout.name)
    }

    @Test fun `after a load with no match the first layout opens`() {
        load("""integer = { kind = "integer", commands = "${'$'}SwitchLayout:other" }""")
        focus(TEST_TEXT_TRAITS)
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun `with no match the layout stays`() {
        load("""text = { kind = "text", commands = "${'$'}SwitchLayout:temp" }""")
        focus(TEST_TEXT_TRAITS)
        focus(integerField)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a switch to a missing layout after a load falls back to the first layout`() {
        load("""text = { kind = "text", commands = "${'$'}SwitchLayout:missing" }""")
        focus(TEST_TEXT_TRAITS)
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a one-shot switch right after a load stays on that layout`() {
        load("""text = { kind = "text", commands = "${'$'}SwitchLayout:temp:1" }""")
        focus(TEST_TEXT_TRAITS)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }
}
