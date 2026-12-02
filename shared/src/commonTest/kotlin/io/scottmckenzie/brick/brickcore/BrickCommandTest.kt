package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.TEST_TEXT_TRAITS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

// main is first, so field focus picks it when no rule does.
private val CONFIG = """
    [layouts.main.config.notifier]
    timeout = 500

    [layouts.main.cells.r0c0]
    center = "m"

    [layouts.small.cells.r0c0]
    center = "s"
"""

// What commands do to the keyboard itself: layouts, armed modifiers and
// notices. Needs no text field.
@OptIn(ExperimentalCoroutinesApi::class)
class BrickCommandTest {

    private fun keyboard(
        config: String = CONFIG,
        scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
    ) = BrickCommand(parseAndResolveOrThrow(config), scope).apply {
        onStartInput(TEST_TEXT_TRAITS)
    }

    private val BrickCommand.armed get() = state.value.armedModifiers
    private val BrickCommand.layoutName get() = state.value.activeLayout?.name
    private val BrickCommand.notice get() = state.value.notification?.message

    // --- onCommandRan ---

    private fun reporting(ran: MutableList<BrickCommandType>) =
        BrickCommand(parseAndResolveOrThrow(CONFIG), CoroutineScope(Dispatchers.Unconfined)) { ran += it }
            .apply { onStartInput(TEST_TEXT_TRAITS) }

    @Test fun `each command of a sequence is reported once it has run`() {
        val ran = mutableListOf<BrickCommandType>()
        val keyboard = reporting(ran)
        ran.clear()
        keyboard.handleCommandOrSequence(
            BrickCommandSequenceType(listOf(ImeCommandType.SwitchLayout("small", null), ImeCommandType.Copy)),
        )
        assertEquals(listOf<BrickCommandType>(ImeCommandType.SwitchLayout("small", null), ImeCommandType.Copy), ran)
    }

    @Test fun `a command is reported after it has run`() {
        lateinit var keyboard: BrickCommand
        var layoutWhenReported: String? = null
        keyboard = BrickCommand(parseAndResolveOrThrow(CONFIG), CoroutineScope(Dispatchers.Unconfined)) {
            layoutWhenReported = keyboard.layoutName
        }
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("small", null))
        assertEquals("small", layoutWhenReported)
    }

    @Test fun `a KeyOrInsert is reported as what it ran as`() {
        val ran = mutableListOf<BrickCommandType>()
        val keyboard = reporting(ran)
        ran.clear()
        keyboard.handleCommandOrSequence(ImeCommandType.KeyOrInsert(KeyType.Character('a')))
        assertEquals(listOf<BrickCommandType>(ImeCommandType.Insert("a")), ran)
    }

    // --- SwitchLayout ---

    @Test fun `a switch to a missing layout changes nothing and shows a notice`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("missing", null))
        assertEquals("main", keyboard.layoutName)
        assertEquals(DisplayText.Resource("keyboard_notice_no_layout", listOf("missing")), keyboard.notice)
    }

    // --- field focus ---

    @Test fun `field focus picks the first layout when nothing else picked one`() {
        assertEquals("main", keyboard().layoutName)
    }

    @Test fun `field focus runs the rule before falling back to the first layout`() {
        val keyboard = keyboard(
            CONFIG + """
                [config.on_host_field_detect]
                text = { kind = "text", commands = "${'$'}SwitchLayout:small" }
            """,
        )
        assertEquals("small", keyboard.layoutName)
    }

    // The armed modifiers are cleared before the rule runs, so a modifier the
    // rule arms is kept.
    @Test fun `field focus clears the armed modifiers before running the rule`() {
        val keyboard = keyboard(
            CONFIG + """
                [config.on_host_field_detect]
                text = { kind = "text", commands = "${'$'}ModifierOn:ControlLeft" }
            """,
        )
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.onStartInput(TEST_TEXT_TRAITS)
        assertEquals(setOf(ModifierKeyType.ControlLeft), keyboard.armed)
    }

    // --- armed modifiers ---

    @Test fun `modifiers arm and disarm`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.armed)
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOff(ModifierKeyType.ShiftLeft))
        assertEquals(emptySet(), keyboard.armed)
    }

    @Test fun `armed modifiers survive a layout switch`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("small", null))
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.armed)
    }

    @Test fun `other commands use up the armed modifiers`() {
        val keyboard = keyboard()
        for (command in listOf(ImeCommandType.Insert("x"), ImeCommandType.Notify("hi"), ImeCommandType.Copy)) {
            keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
            keyboard.handleCommandOrSequence(command)
            assertEquals(emptySet(), keyboard.armed, command.toString())
        }
    }

    @Test fun `armed modifiers survive a find-char command`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ShiftLeft))
        keyboard.handleCommandOrSequence(FindCharCommandType.FindCharExit)
        assertEquals(setOf(ModifierKeyType.ShiftLeft), keyboard.armed)
    }

    // --- notices ---

    @Test fun `Notify shows the notification until the keyboard stops`() {
        val keyboard = keyboard()
        keyboard.handleCommandOrSequence(ImeCommandType.Notify("hi"))
        assertEquals(DisplayText.Plain("hi"), keyboard.notice)
        keyboard.onStop()
        assertNull(keyboard.notice)
    }

    @Test fun `a notification times out after the active layout's timeout`() =
        runTest(UnconfinedTestDispatcher()) {
            val keyboard = keyboard(scope = this)
            keyboard.notify(DisplayText.Plain("hi"))
            advanceTimeBy(499)
            assertEquals(DisplayText.Plain("hi"), keyboard.notice)
            advanceTimeBy(2)
            assertNull(keyboard.notice)
        }

    @Test fun `dismissing the shown notification brings up the next one`() =
        runTest(UnconfinedTestDispatcher()) {
            val keyboard = keyboard(scope = this)
            keyboard.notify(DisplayText.Plain("first"))
            keyboard.notify(DisplayText.Plain("second"))
            keyboard.dismissNotification(keyboard.state.value.notification!!.id)
            assertEquals(DisplayText.Plain("second"), keyboard.notice)
        }

    @Test fun `setting a notification directly empties the queue`() =
        runTest(UnconfinedTestDispatcher()) {
            val keyboard = keyboard(scope = this)
            keyboard.notify(DisplayText.Plain("first"))
            keyboard.notify(DisplayText.Plain("second"))
            keyboard.setNotification(NotifierType(0, DisplayText.Plain("direct")))
            assertEquals(DisplayText.Plain("direct"), keyboard.notice)
            advanceTimeBy(2_000)
            // Neither queued notice replaced or cleared it.
            assertEquals(DisplayText.Plain("direct"), keyboard.notice)
        }
}
