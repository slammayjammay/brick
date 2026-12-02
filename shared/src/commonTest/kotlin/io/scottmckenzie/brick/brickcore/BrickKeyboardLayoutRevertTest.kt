package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.NamedKeyType
import io.scottmckenzie.brick.textfield.FakeTextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

// Was an instrumented test, for the same reason as
// BrickKeyboardUndoLastInsertTest. Every assertion here is on the shown
// layout; the editor only has to accept the commands that drive the revert
// countdown.
class BrickKeyboardLayoutRevertTest {

    private val config = parseAndResolveOrThrow("""
        [layouts.main.cells.r0c0]
        center = "m"

        [layouts.temp.cells.r0c0]
        center = "t"
    """)

    private val keyboard = BrickKeyboard(
        config,
        CoroutineScope(Dispatchers.Unconfined),
        textEditor = FakeTextEditor(),
        systemActions = SystemActionsFake(),
    ).apply {
        // Loading picks no layout. With no rules, the rule check opens the
        // first layout (main), so the one-shots below have it to return to.
        startInput(config)
    }

    @Test fun switchLayout_revertsAfterConfiguredInsertCount() {
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun switchLayout_revertsAfterCommittingKeyOrInsert() {
        // A space key is written "$KeyOrInsert: " in the shipped
        // config, and an unmodified single character commits text, so it
        // counts against the revert countdown just like an Insert does.
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.KeyOrInsert(KeyType.Character(' ')))
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun switchLayout_nonCommittingKeyOrInsert_keepsPendingRevert() {
        // "Enter" has no literal text form, so it goes through sendKey and
        // is not an insertion -- the one-shot layer must survive it.
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.KeyOrInsert(KeyType.Named(NamedKeyType.Enter)))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun switchLayout_fieldSwitchBeforeRevert_cancelsPendingRevert() {
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        // The user moves to a different field before typing anything in
        // "temp" -- the pending auto-revert belonged to the old field and
        // must not fire against whatever layout is active after refocus.
        keyboard.startInput(config)
        assertEquals("temp", keyboard.state.value.activeLayout.name)
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun onStop_cancelsPendingRevert() {
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.onStop()
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun switchLayout_withoutRevertAfter_cancelsPendingRevert() {
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = null))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    @Test fun switchLayout_toAMissingLayout_keepsPendingRevert() {
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("missing", revertAfter = null))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }

    @Test fun switchLayout_withNoPreviousLayout_staysAfterTheCount() {
        val keyboard = BrickKeyboard(
            config,
            CoroutineScope(Dispatchers.Unconfined),
            textEditor = FakeTextEditor(),
            systemActions = SystemActionsFake(),
        )
        // The first switch after loading, so there is no previous layout.
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("temp", keyboard.state.value.activeLayout.name)
    }

    // Switching again to the one-shot layer already showing keeps main as
    // the layout to return to, so the layer does not return to itself.
    @Test fun switchLayout_toTheLayoutAlreadyShowing_stillRevertsToThePreviousLayout() {
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("temp", revertAfter = 1))
        keyboard.handleCommandOrSequence(ImeCommandType.Insert("x"))
        assertEquals("main", keyboard.state.value.activeLayout.name)
    }
}
