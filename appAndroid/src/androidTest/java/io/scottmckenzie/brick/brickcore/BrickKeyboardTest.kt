package io.scottmckenzie.brick.brickcore

import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.textfield.InputConnectionTextEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Same rationale as InputConnectionTextEditorTest's copy of this
// class: records sent key events instead of exposing an editable, so
// armedModifiers-driven sendKey() dispatches (which never touch
// commitText/deleteSurroundingText) can be asserted on directly.
private class ImeTestInputConnection(view: View) : BaseInputConnection(view, true) {
    val sentKeyEvents = mutableListOf<KeyEvent>()
    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence? = null
    override fun sendKeyEvent(event: KeyEvent): Boolean {
        sentKeyEvents += event
        return true
    }
}

// Builds the Android implementations against a real View, Context and
// InputConnection, so -- unlike CommandTextTest -- this must
// be an instrumented test.
@RunWith(AndroidJUnit4::class)
class BrickKeyboardTest {

    private val testContext get() =
        InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var noQueryIc: ImeTestInputConnection
    private lateinit var keyboard: BrickKeyboard

    @Before fun setUp() {
        noQueryIc = ImeTestInputConnection(View(testContext))
        val editor = InputConnectionTextEditor({ noQueryIc }, { null })
        keyboard = BrickKeyboard(
            ONE_KEY_CONFIG,
            CoroutineScope(Dispatchers.Unconfined),
            textEditor = editor,
            systemActions = object : SystemActions {
                override fun showImeSwitcher() {}
                override fun dismiss() {}
                override fun openApp() {}
            },
        )
    }

    private fun assertHasBits(metaState: Int, vararg bits: Int) {
        for (bit in bits) assertEquals(bit, metaState and bit)
    }

    @Test fun modifierOn_thenEnter_sendsEnterKeyEventWithModifierBits() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        // Not the normal enter() behavior -- that would call commitText("\n")
        // rather than sending a raw key event.
        assertEquals(
            listOf(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_ENTER),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertHasBits(it.metaState, KeyEvent.META_CTRL_ON, KeyEvent.META_CTRL_LEFT_ON)
        }
        assertEquals("", noQueryIc.editable.toString())
    }

    @Test fun modifierOn_thenBackspace_sendsDelKeyEventWithModifierBits() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Backspace)
        // Not the normal grapheme-aware backspace() -- that would call
        // deleteSurroundingText, not send a raw key event.
        assertEquals(
            listOf(KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_DEL),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertHasBits(it.metaState, KeyEvent.META_CTRL_ON, KeyEvent.META_CTRL_LEFT_ON)
        }
    }

    @Test fun modifierOn_thenInterveningCommand_thenEnter_secondEnterIsNotModified() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        // Any other command -- even one that never reads the armed
        // modifiers -- still resets armedModifiers.
        keyboard.handleCommandOrSequence(ImeCommandType.SelectAllText)
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        assertTrue(noQueryIc.sentKeyEvents.none { it.keyCode == KeyEvent.KEYCODE_ENTER })
        assertEquals("\n", noQueryIc.editable.toString())
    }

    @Test fun modifierOn_thenModifierOff_thenEnter_isNotModified() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOff(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        assertTrue(noQueryIc.sentKeyEvents.none { it.keyCode == KeyEvent.KEYCODE_ENTER })
        assertEquals("\n", noQueryIc.editable.toString())
    }

    @Test fun twoModifierOnCommands_composeIntoOneModifiedEnter() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.AltLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        assertEquals(
            listOf(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_ENTER),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertHasBits(
                it.metaState,
                KeyEvent.META_CTRL_ON, KeyEvent.META_CTRL_LEFT_ON,
                KeyEvent.META_ALT_ON, KeyEvent.META_ALT_LEFT_ON,
            )
        }
    }

    @Test fun modifierOn_thenKeyWithNoModifierSegment_picksUpAmbientModifier() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Key(KeyType.Character('v'), KeyModifiersType.Armed))
        assertEquals(
            listOf(KeyEvent.KEYCODE_V, KeyEvent.KEYCODE_V),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertHasBits(it.metaState, KeyEvent.META_CTRL_ON, KeyEvent.META_CTRL_LEFT_ON)
        }
    }

    @Test fun modifierOn_thenKeyWithExplicitEmptyModifiers_dispatchesWithNoModifiers() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Key(KeyType.Character('v'), KeyModifiersType.Exactly(emptySet())))
        assertEquals(
            listOf(KeyEvent.KEYCODE_V, KeyEvent.KEYCODE_V),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertEquals(0, it.metaState and KeyEvent.META_CTRL_ON)
        }
    }

    @Test fun modifierOn_thenKeyWithExplicitModifierList_ignoresAmbientModifier() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.handleCommandOrSequence(ImeCommandType.Key(KeyType.Character('v'), KeyModifiersType.Exactly(setOf(ModifierKeyType.AltLeft))))
        assertEquals(
            listOf(KeyEvent.KEYCODE_V, KeyEvent.KEYCODE_V),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertHasBits(it.metaState, KeyEvent.META_ALT_ON, KeyEvent.META_ALT_LEFT_ON)
            assertEquals(0, it.metaState and KeyEvent.META_CTRL_ON)
        }
    }

    @Test fun modifierOn_thenCancelledPress_thenEnter_isNotModified() {
        // A key with no Up binding, so a press let go on Up ends in Cancel.
        keyboard.startInput(parseAndResolveOrThrow("""
            [layouts.main.cells.r0c0]
            center = "m"
        """))
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        keyboard.onInput(0, 0, GestureEventType.Started)
        keyboard.onInput(0, 0, GestureEventType.Released(listOf(DirectionType.Up)))
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        assertTrue(noQueryIc.sentKeyEvents.none { it.keyCode == KeyEvent.KEYCODE_ENTER })
        assertEquals("\n", noQueryIc.editable.toString())
    }

    @Test fun modifierOn_thenSwitchLayout_thenEnter_isStillModified() {
        keyboard.handleCommandOrSequence(ImeCommandType.ModifierOn(ModifierKeyType.ControlLeft))
        // Unlike other commands, SwitchLayout must not consume the armed
        // modifiers, so they can apply to a key on another layout. (No
        // layout named "shifted" exists here, so this is a no-op switch, but
        // the armed modifiers must survive it regardless.)
        keyboard.handleCommandOrSequence(ImeCommandType.SwitchLayout("shifted", null))
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        assertEquals(
            listOf(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_ENTER),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach {
            assertHasBits(it.metaState, KeyEvent.META_CTRL_ON, KeyEvent.META_CTRL_LEFT_ON)
        }
    }

    @Test fun plainEnter_withNothingArmed_doesTheNormalThing() {
        // Sanity check: with no ModifierOn ever sent, this whole feature is
        // a true no-op by default.
        keyboard.handleCommandOrSequence(ImeCommandType.Enter)
        assertTrue(noQueryIc.sentKeyEvents.isEmpty())
        assertEquals("\n", noQueryIc.editable.toString())
    }
}
