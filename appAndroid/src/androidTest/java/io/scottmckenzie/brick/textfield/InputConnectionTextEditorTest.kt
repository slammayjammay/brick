package io.scottmckenzie.brick.textfield

import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.SurroundingText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Some editors (privacy-restricted fields, incomplete InputConnection
// implementations) refuse to hand back surrounding text at all. These same
// editors (e.g. Termux, a terminal) also tend not to honor content-editing
// calls like deleteSurroundingText, only raw key events -- so this records
// sent key events instead of exposing an editable to assert against.
private class NoQueryInputConnection(view: View) : BaseInputConnection(view, true) {
    val sentKeyEvents = mutableListOf<KeyEvent>()
    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence? = null
    override fun getSurroundingText(
        beforeLength: Int, afterLength: Int, flags: Int,
    ): SurroundingText? = null
    override fun sendKeyEvent(event: KeyEvent): Boolean {
        sentKeyEvents += event
        return true
    }
}

// Forces backspace() onto its two-request path, which pre-Android-12 devices
// always take, so that path is covered on any test device.
private class NoSurroundingTextInputConnection(view: View) : BaseInputConnection(view, true) {
    override fun getSurroundingText(
        beforeLength: Int, afterLength: Int, flags: Int,
    ): SurroundingText? = null
}

@RunWith(AndroidJUnit4::class)
class InputConnectionTextEditorTest {

    private val testContext get() =
        InstrumentationRegistry.getInstrumentation().targetContext

    // fullEditor = true gives this its own internal Editable buffer, so it
    // behaves like a real text field without needing a window-attached View.
    private lateinit var ic: BaseInputConnection

    @Before fun setUp() {
        ic = BaseInputConnection(View(testContext), true)
    }

    @Test fun backspace_deletesSingleAsciiChar() {
        ic.commitText("hi", 1)
        InputConnectionTextEditor({ ic }, { null }).backspace()
        assertEquals("h", ic.editable.toString())
    }

    @Test fun backspace_deletesFullEmoji_inOnePress() {
        // U+1F600 GRINNING FACE, stored as a UTF-16 surrogate pair.
        // backspace() finds the grapheme cluster boundary itself via
        // BreakIterator, then calls the universally-supported
        // deleteSurroundingText -- it never touches
        // deleteSurroundingTextInCodePoints, so this works even in apps
        // (e.g. Termux) that don't implement that method.
        ic.commitText("a😀", 1)
        InputConnectionTextEditor({ ic }, { null }).backspace()
        assertEquals("a", ic.editable.toString())
    }

    @Test fun backspace_deletesZwjSequence_inOnePress() {
        // "man technologist": U+1F468 MAN + U+200D ZWJ + U+1F4BB PERSONAL
        // COMPUTER -- one visible glyph made of 3 code points / 5 UTF-16
        // units. deleteSurroundingTextInCodePoints would only ever remove
        // one code point at a time here; BreakIterator treats the whole
        // ZWJ-joined sequence as a single grapheme cluster.
        val manTechnologist = "👨‍💻"
        ic.commitText("a$manTechnologist", 1)
        InputConnectionTextEditor({ ic }, { null }).backspace()
        assertEquals("a", ic.editable.toString())
    }

    @Test fun backspace_withNoSurrogatePair_deletesOnlyOneChar() {
        ic.commitText("ab", 1)
        InputConnectionTextEditor({ ic }, { null }).backspace()
        assertEquals("a", ic.editable.toString())
    }

    @Test fun backspace_withActiveSelection_deletesSelectionNotPrecedingChar() {
        ic.commitText("hello", 1)
        ic.setSelection(1, 3)
        InputConnectionTextEditor({ ic }, { null }).backspace()
        assertEquals("hlo", ic.editable.toString())
    }

    @Test fun backspace_withoutSurroundingText_deletesFullEmoji() {
        val legacyIc = NoSurroundingTextInputConnection(View(testContext))
        legacyIc.commitText("a😀", 1)
        InputConnectionTextEditor({ legacyIc }, { null }).backspace()
        assertEquals("a", legacyIc.editable.toString())
    }

    @Test fun backspace_withoutSurroundingText_deletesSelection() {
        val legacyIc = NoSurroundingTextInputConnection(View(testContext))
        legacyIc.commitText("hello", 1)
        legacyIc.setSelection(1, 3)
        InputConnectionTextEditor({ legacyIc }, { null }).backspace()
        assertEquals("hlo", legacyIc.editable.toString())
    }

    @Test fun backspace_whenTextCannotBeQueried_sendsBackspaceKeyEvent() {
        // Termux-style editors: no queryable text, and deleteSurroundingText
        // isn't meaningfully honored either, so backspace() must fall back
        // to a raw KEYCODE_DEL press -- what a physical backspace key sends.
        val noQueryIc = NoQueryInputConnection(View(testContext))
        noQueryIc.commitText("hi", 1)
        InputConnectionTextEditor({ noQueryIc }, { null }).backspace()
        assertEquals(
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP),
            noQueryIc.sentKeyEvents.map { it.action },
        )
        assertEquals(
            listOf(KeyEvent.KEYCODE_DEL, KeyEvent.KEYCODE_DEL),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
    }

    @Test fun tab_inSingleLineField_sendsTabKeyEvent() {
        // Single-line fields have no use for a literal tab; a raw
        // KEYCODE_TAB is sent instead and left to the app's own key
        // handling, which is what moves focus to the next field.
        val noQueryIc = NoQueryInputConnection(View(testContext))
        val editorInfo = EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT }
        InputConnectionTextEditor({ noQueryIc }, { editorInfo }).tab()
        assertEquals(
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP),
            noQueryIc.sentKeyEvents.map { it.action },
        )
        assertEquals(
            listOf(KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_TAB),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
    }

    @Test fun tab_inMultiLineField_insertsLiteralTabChar() {
        val editorInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        InputConnectionTextEditor({ ic }, { editorInfo }).tab()
        assertEquals("\t", ic.editable.toString())
    }

    @Test fun sendKey_plainKeyWithNoModifiers_sendsKeyEventWithZeroMetaState() {
        val noQueryIc = NoQueryInputConnection(View(testContext))
        InputConnectionTextEditor({ noQueryIc }, { null }).sendKey(KeyType.Character('c'), emptySet())
        assertEquals(
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP),
            noQueryIc.sentKeyEvents.map { it.action },
        )
        assertEquals(
            listOf(KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_C),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        assertEquals(listOf(0, 0), noQueryIc.sentKeyEvents.map { it.metaState })
    }

    @Test fun sendKey_withControlLeft_setsGenericAndLeftMetaStateBits() {
        val noQueryIc = NoQueryInputConnection(View(testContext))
        InputConnectionTextEditor({ noQueryIc }, { null }).sendKey(KeyType.Character('c'), setOf(ModifierKeyType.ControlLeft))
        assertEquals(
            listOf(KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_C),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        // A real held-left-Ctrl event has both the generic and the
        // left-specific bit set -- apps commonly check only the generic
        // bit, so both must be present.
        noQueryIc.sentKeyEvents.forEach { event ->
            assertEquals(KeyEvent.META_CTRL_ON, event.metaState and KeyEvent.META_CTRL_ON)
            assertEquals(KeyEvent.META_CTRL_LEFT_ON, event.metaState and KeyEvent.META_CTRL_LEFT_ON)
        }
    }

    @Test fun sendKey_withControlRight_setsGenericAndRightMetaStateBitsNotLeft() {
        val noQueryIc = NoQueryInputConnection(View(testContext))
        InputConnectionTextEditor({ noQueryIc }, { null }).sendKey(KeyType.Character('c'), setOf(ModifierKeyType.ControlRight))
        noQueryIc.sentKeyEvents.forEach { event ->
            assertEquals(KeyEvent.META_CTRL_ON, event.metaState and KeyEvent.META_CTRL_ON)
            assertEquals(KeyEvent.META_CTRL_RIGHT_ON, event.metaState and KeyEvent.META_CTRL_RIGHT_ON)
            assertEquals(0, event.metaState and KeyEvent.META_CTRL_LEFT_ON)
        }
    }

    @Test fun sendKey_withNamedKey_sendsCorrespondingKeyEvent() {
        // Covers the old dedicated arrow-key test's intent -- named keys
        // (not just single-char ones) resolve to the right keycode too.
        val noQueryIc = NoQueryInputConnection(View(testContext))
        InputConnectionTextEditor({ noQueryIc }, { null }).sendKey(KeyType.Named(NamedKeyType.ArrowUp), emptySet())
        assertEquals(
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP),
            noQueryIc.sentKeyEvents.map { it.action },
        )
        assertEquals(
            listOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_UP),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
    }

    @Test fun sendKey_withModifierKeyAsBaseKey_sendsThatKeyWithOtherModifiersBits() {
        // Key:ShiftLeft types the actual Shift key -- distinct from arming
        // armedModifiers -- and can itself carry other modifiers.
        val noQueryIc = NoQueryInputConnection(View(testContext))
        InputConnectionTextEditor({ noQueryIc }, { null }).sendKey(KeyType.Modifier(ModifierKeyType.ShiftLeft), setOf(ModifierKeyType.ControlLeft))
        assertEquals(
            listOf(KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_LEFT),
            noQueryIc.sentKeyEvents.map { it.keyCode },
        )
        noQueryIc.sentKeyEvents.forEach { event ->
            assertEquals(KeyEvent.META_CTRL_ON, event.metaState and KeyEvent.META_CTRL_ON)
            assertEquals(KeyEvent.META_CTRL_LEFT_ON, event.metaState and KeyEvent.META_CTRL_LEFT_ON)
        }
    }

    @Test fun sendKey_withMultipleModifiers_setsAllTheirMetaStateBits() {
        val noQueryIc = NoQueryInputConnection(View(testContext))
        InputConnectionTextEditor({ noQueryIc }, { null }).sendKey(
            KeyType.Character('c'),
            setOf(ModifierKeyType.ControlLeft, ModifierKeyType.AltLeft, ModifierKeyType.ShiftLeft),
        )
        noQueryIc.sentKeyEvents.forEach { event ->
            assertEquals(KeyEvent.META_CTRL_ON, event.metaState and KeyEvent.META_CTRL_ON)
            assertEquals(KeyEvent.META_CTRL_LEFT_ON, event.metaState and KeyEvent.META_CTRL_LEFT_ON)
            assertEquals(KeyEvent.META_ALT_ON, event.metaState and KeyEvent.META_ALT_ON)
            assertEquals(KeyEvent.META_ALT_LEFT_ON, event.metaState and KeyEvent.META_ALT_LEFT_ON)
            assertEquals(KeyEvent.META_SHIFT_ON, event.metaState and KeyEvent.META_SHIFT_ON)
            assertEquals(KeyEvent.META_SHIFT_LEFT_ON, event.metaState and KeyEvent.META_SHIFT_LEFT_ON)
        }
    }

    @Test fun commitText_returnsUtf16Length() {
        assertEquals(3, InputConnectionTextEditor({ ic }, { null }).commitText("abc"))
    }

    @Test fun commitText_returnsUtf16LengthForSurrogatePair() {
        // U+1F600 GRINNING FACE is 2 UTF-16 units -- deleteLastInsert
        // needs this exact count, not the 1-grapheme visual length.
        assertEquals(2, InputConnectionTextEditor({ ic }, { null }).commitText("😀"))
    }

    @Test fun deleteLastInsert_removesExactlyTheGivenCount() {
        ic.commitText("hello", 1)
        InputConnectionTextEditor({ ic }, { null }).deleteLastInsert(3)
        assertEquals("he", ic.editable.toString())
    }

    @Test fun deleteLastInsert_withZeroCount_doesNothing() {
        ic.commitText("hello", 1)
        InputConnectionTextEditor({ ic }, { null }).deleteLastInsert(0)
        assertEquals("hello", ic.editable.toString())
    }

    @Test fun insertThenDeleteLastInsert_removesExactlyWhatWasInserted() {
        ic.commitText("existing ", 1)
        val editor = InputConnectionTextEditor({ ic }, { null })
        val count = editor.commitText("a😀b")
        editor.deleteLastInsert(count)
        assertEquals("existing ", ic.editable.toString())
    }
}
