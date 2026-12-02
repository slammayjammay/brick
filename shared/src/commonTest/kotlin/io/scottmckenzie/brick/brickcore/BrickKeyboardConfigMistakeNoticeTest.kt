package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// main is listed first, so a field focus with no rule opens it. sel is only
// reached by a switch.
private val CONFIG = """
    [layouts.main.cells.r0c0]
    center = "m"

    [layouts.sel.cells.r0c0]
    center = "s"
"""

// Config mistakes that do not fail the config load but do nothing when they
// run. Each shows a notice so the user can find the typo.
class BrickKeyboardConfigMistakeNoticeTest {

    private fun keyboard(config: String = CONFIG): BrickKeyboard {
        val keyboard = BrickKeyboard(
            ONE_KEY_CONFIG,
            CoroutineScope(Dispatchers.Unconfined),
            textEditor = FakeTextEditor("hello"),
            systemActions = SystemActionsFake(),
        )
        keyboard.startInput(parseAndResolveOrThrow(config))
        return keyboard
    }

    @Test fun `a switch to a missing layout notifies and stays put`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("missing", null))
        assertEquals(DisplayText.Resource("keyboard_notice_no_layout", listOf("missing")), keyboard.state.value.notification?.message)
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a rule that switches to a missing layout notifies on field focus`() {
        val keyboard = keyboard(
            """
            [config.on_host_field_detect]
            text = { kind = "text", commands = "${'$'}SwitchLayout:missing" }
            """ + CONFIG,
        )
        assertEquals(DisplayText.Resource("keyboard_notice_no_layout", listOf("missing")), keyboard.state.value.notification?.message)
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun `a switch to an existing layout does not notify`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("sel", null))
        assertNull(keyboard.state.value.notification?.message)
    }
}
