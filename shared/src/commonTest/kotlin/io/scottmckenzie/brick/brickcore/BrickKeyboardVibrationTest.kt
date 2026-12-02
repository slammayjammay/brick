package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// Only gestures buzz. A key press (onInput) buzzes on start and on every path
// change, and then "chosen" after its action runs, or "cancel" when it chose
// nothing; running a command through BrickKeyboard on its own never
// buzzes.
class BrickKeyboardVibrationTest {

    private val keyboard = BrickKeyboard(
        ONE_KEY_CONFIG,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = FakeTextEditor("hello"),
        systemActions = SystemActionsFake(),
    )
    private val listener = FakeVibrationListener(keyboard)
    private var config = ONE_KEY_CONFIG

    private val up = listOf(DirectionType.Up)

    private val start = VibrationType.GestureThresholdActivate
    private val tap = VibrationType.KeyboardTap
    private val cancel = VibrationType.Reject
    private val otherTap = VibrationType.VirtualKey

    private fun vibrations() = listener.played

    // Both layouts vibrate on action_choose, so a missing buzz is not just
    // "no layout with a vibration was open". main's key switches to other on
    // an up swipe, and other's "chosen" buzz has its own name.
    private fun load(rule: String) {
        config = parseAndResolveOrThrow("""
            [config.on_host_field_detect]
            $rule
            [layouts.main.config.vibrate]
            action_start = "GestureThresholdActivate"
            action_choose = "KeyboardTap"
            action_cancel = "Reject"
            [layouts.main.cells.r0c0]
            center = "m"
            up = "${'$'}SwitchLayout:other"
            [layouts.main.cells.r0c1]
            center = { label = "b", command = "${'$'}Backspace", repeat = true }
            [layouts.other.config.vibrate]
            action_choose = "VirtualKey"
            [layouts.other.cells.r0c0]
            center = "o"
        """)
        keyboard.load(config)
    }

    private fun onMain() {
        load("""text = { kind = "text", commands = "${'$'}SwitchLayout:main" }""")
        keyboard.startInput(config)
        assertEquals("main", keyboard.state.value.activeLayout.name)
        listener.played.clear()
    }

    @Test fun `running a command alone does not buzz`() {
        onMain()
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("other", null))
        assertEquals(emptyList(), vibrations())
    }

    @Test fun `a rule match does not buzz`() {
        load("""text = { kind = "text", commands = "${'$'}SwitchLayout:other" }""")
        keyboard.startInput(config)
        assertEquals("other", keyboard.state.value.activeLayout.name)
        assertEquals(emptyList(), vibrations())
    }

    @Test fun `a tap on a bound key buzzes start then chosen`() {
        onMain()
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(emptyList()))
        assertEquals(listOf(start, tap), vibrations())
    }

    @Test fun `every path change buzzes start`() {
        onMain()
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.PathChanged(up))
        keyboard.onInput(0, 0, GestureEventType.PathChanged(up + DirectionType.Hold))
        assertEquals(List(3) { start }, vibrations())
    }

    @Test fun `a press that chooses nothing buzzes cancel`() {
        onMain()
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(listOf(DirectionType.Down)))
        assertEquals(listOf(start, cancel), vibrations())
    }

    @Test fun `every repeat tick buzzes, and letting go after it does not`() {
        onMain()
        keyboard.onInput(0, 1, GestureEventType.Started)
        keyboard.onInput(0, 1, GestureEventType.RepeatTick(emptyList()))
        keyboard.onInput(0, 1, GestureEventType.RepeatTick(emptyList()))
        keyboard.onInput(0, 1, GestureEventType.Released(emptyList()))
        assertEquals(listOf(start, tap, tap), vibrations())
    }

    // "Chosen" plays after the action runs, so a layout switch buzzes with
    // the new layout's setting.
    @Test fun `a layout switch buzzes chosen with the new layout's vibration`() {
        onMain()
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(up))
        assertEquals("other", keyboard.state.value.activeLayout.name)
        assertEquals(otherTap, vibrations().last())
    }
}
