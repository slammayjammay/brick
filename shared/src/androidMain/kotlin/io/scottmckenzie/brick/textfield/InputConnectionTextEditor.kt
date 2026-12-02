package io.scottmckenzie.brick.textfield

import android.icu.text.BreakIterator
import android.os.Build
import android.text.InputType
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import io.scottmckenzie.brick.fieldtraits.EditorInfoReader
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType

/**
 * Sends `code` as a synthetic hardware key press (down + up). Some editors
 * (e.g. Termux, which is a terminal, not a text field) don't meaningfully
 * support content-editing calls like deleteSurroundingText, but do handle
 * raw key events the same way they'd handle a physical keyboard.
 */
private fun InputConnection.sendKeyPress(code: Int, metaState: Int = 0) {
    val t = android.os.SystemClock.uptimeMillis()
    sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0, metaState,
        KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
        KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE))
    sendKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0, metaState,
        KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
        KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE))
}

private val SYMBOL_KEYCODES: Map<Char, Int> = mapOf(
    ' ' to KeyEvent.KEYCODE_SPACE,
    '`' to KeyEvent.KEYCODE_GRAVE,
    '-' to KeyEvent.KEYCODE_MINUS,
    '=' to KeyEvent.KEYCODE_EQUALS,
    '[' to KeyEvent.KEYCODE_LEFT_BRACKET,
    ']' to KeyEvent.KEYCODE_RIGHT_BRACKET,
    '\\' to KeyEvent.KEYCODE_BACKSLASH,
    ';' to KeyEvent.KEYCODE_SEMICOLON,
    '\'' to KeyEvent.KEYCODE_APOSTROPHE,
    ',' to KeyEvent.KEYCODE_COMMA,
    '.' to KeyEvent.KEYCODE_PERIOD,
    '/' to KeyEvent.KEYCODE_SLASH,
)

private fun keycodeFor(key: KeyType): Int? = when (key) {
    is KeyType.Character -> when (val c = key.char) {
        in 'a'..'z' -> KeyEvent.KEYCODE_A + (c - 'a')
        in '0'..'9' -> KeyEvent.KEYCODE_0 + (c - '0')
        else -> SYMBOL_KEYCODES[c]
    }
    is KeyType.Named -> when (key.key) {
        NamedKeyType.Tab -> KeyEvent.KEYCODE_TAB
        NamedKeyType.Enter -> KeyEvent.KEYCODE_ENTER
        NamedKeyType.Backspace -> KeyEvent.KEYCODE_DEL
        NamedKeyType.Delete -> KeyEvent.KEYCODE_FORWARD_DEL
        NamedKeyType.CapsLock -> KeyEvent.KEYCODE_CAPS_LOCK
        NamedKeyType.Escape -> KeyEvent.KEYCODE_ESCAPE
        NamedKeyType.Space -> KeyEvent.KEYCODE_SPACE
        NamedKeyType.ArrowUp -> KeyEvent.KEYCODE_DPAD_UP
        NamedKeyType.ArrowDown -> KeyEvent.KEYCODE_DPAD_DOWN
        NamedKeyType.ArrowLeft -> KeyEvent.KEYCODE_DPAD_LEFT
        NamedKeyType.ArrowRight -> KeyEvent.KEYCODE_DPAD_RIGHT
        NamedKeyType.Home -> KeyEvent.KEYCODE_MOVE_HOME
        NamedKeyType.End -> KeyEvent.KEYCODE_MOVE_END
        NamedKeyType.PageUp -> KeyEvent.KEYCODE_PAGE_UP
        NamedKeyType.PageDown -> KeyEvent.KEYCODE_PAGE_DOWN
    }
    is KeyType.Modifier -> when (key.modifier) {
        ModifierKeyType.ControlLeft -> KeyEvent.KEYCODE_CTRL_LEFT
        ModifierKeyType.ControlRight -> KeyEvent.KEYCODE_CTRL_RIGHT
        ModifierKeyType.AltLeft -> KeyEvent.KEYCODE_ALT_LEFT
        ModifierKeyType.AltRight -> KeyEvent.KEYCODE_ALT_RIGHT
        ModifierKeyType.MetaLeft -> KeyEvent.KEYCODE_META_LEFT
        ModifierKeyType.MetaRight -> KeyEvent.KEYCODE_META_RIGHT
        ModifierKeyType.ShiftLeft -> KeyEvent.KEYCODE_SHIFT_LEFT
        ModifierKeyType.ShiftRight -> KeyEvent.KEYCODE_SHIFT_RIGHT
    }
}

// Each active modifier ORs in both the generic bit and its specific
// left/right bit, matching what a real physical keyboard event looks like
// (a real held-left-Ctrl event has both META_CTRL_ON and META_CTRL_LEFT_ON
// set) -- setting only the specific bit would cause any app that checks the
// generic bit, which is common, to miss the modifier.
private fun metaStateFor(modifier: ModifierKeyType): Int = when (modifier) {
    ModifierKeyType.ControlLeft -> KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
    ModifierKeyType.ControlRight -> KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_RIGHT_ON
    ModifierKeyType.AltLeft -> KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
    ModifierKeyType.AltRight -> KeyEvent.META_ALT_ON or KeyEvent.META_ALT_RIGHT_ON
    ModifierKeyType.MetaLeft -> KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
    ModifierKeyType.MetaRight -> KeyEvent.META_META_ON or KeyEvent.META_META_RIGHT_ON
    ModifierKeyType.ShiftLeft -> KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
    ModifierKeyType.ShiftRight -> KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_RIGHT_ON
}

private val IME_ENTER_IS_ACTION = setOf(
    EditorInfo.IME_ACTION_GO,
    EditorInfo.IME_ACTION_SEND,
    EditorInfo.IME_ACTION_SEARCH,
    EditorInfo.IME_ACTION_DONE,
    EditorInfo.IME_ACTION_NEXT,
    EditorInfo.IME_ACTION_PREVIOUS,
)

// TODO: this edits another app's field, which only a system keyboard does;
// move it into systemkeyboard.

// [inputConnection] and [editorInfo] are read on every call, since Android
// replaces them for each focused field. There is not always a focused field,
// so every call below no-ops when there is none.
class InputConnectionTextEditor(
    private val inputConnection: () -> InputConnection?,
    private val editorInfo: () -> EditorInfo?,
) : TextEditor {
    private companion object {
        /**
         * moveCursor dispatches this many DPAD key events synchronously on
         * the UI thread; an unbounded config value can ANR the keyboard.
         */
        const val MAX_CURSOR_MOVE_STEPS = 1000

        /**
         * How many UTF-16 units backspace() looks back from the cursor to
         * find a grapheme cluster boundary. Comfortably covers the longest
         * currently-defined emoji ZWJ sequences (~10 code points); a
         * longer, unrecognized cluster just gets truncated at this window
         * instead of triggering a second query.
         */
        const val BACKSPACE_LOOKBACK_CHARS = 20
    }

    override fun commitText(text: String): Int {
        val ic = inputConnection() ?: return 0
        ic.commitText(text, 1)
        return text.length
    }

    override fun deleteLastInsert(count: Int) {
        if (count <= 0) return
        inputConnection()?.deleteSurroundingText(count, 0)
    }

    // On Android 12+ one getSurroundingText request answers both "is text
    // selected" and "what is before the cursor"; older versions, and editors
    // that return null for it, need two requests.
    override fun backspace() {
        val ic = inputConnection() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val surrounding = ic.getSurroundingText(BACKSPACE_LOOKBACK_CHARS, 0, 0)
            val start = surrounding?.selectionStart ?: -1
            if (surrounding != null && start in 0..surrounding.text.length) {
                if (start != surrounding.selectionEnd) {
                    ic.commitText("", 1)
                } else {
                    deleteGraphemeBefore(ic, surrounding.text.subSequence(0, start).toString())
                }
                return
            }
        }
        if (ic.getSelectedText(0)?.isNotEmpty() == true) {
            ic.commitText("", 1)
            return
        }
        deleteGraphemeBefore(ic, ic.getTextBeforeCursor(BACKSPACE_LOOKBACK_CHARS, 0)?.toString())
    }

    private fun deleteGraphemeBefore(ic: InputConnection, before: String?) {
        if (before == null || before == "") {
            // Some editors refuse to hand back text (privacy, unsupported
            // InputConnection, etc). We can't find a grapheme boundary
            // without it, and editors like this often don't honor
            // deleteSurroundingText either -- so send a raw backspace key
            // press instead, which is handled the same as a physical key.
            ic.sendKeyPress(KeyEvent.KEYCODE_DEL)
            return
        }
        val breakIterator = BreakIterator.getCharacterInstance()
        breakIterator.setText(before)
        val boundary = breakIterator.preceding(before.length)
        val charCount = if (boundary == BreakIterator.DONE) before.length
            else before.length - boundary
        ic.deleteSurroundingText(charCount, 0)
    }

    // The actions below are left empty: raw keys reach the app through sendKey,
    // and the app decides what they mean.
    override fun delete() {}
    override fun backspaceWord() {}
    override fun deleteWord() {}
    override fun home(select: Boolean) {}
    override fun end(select: Boolean) {}
    override fun navigateWordPrev(select: Boolean) {}
    override fun navigateWordNext(select: Boolean) {}
    override fun navigateDocStart(select: Boolean) {}
    override fun navigateDocEnd(select: Boolean) {}
    override fun cut() {}

    override fun enter() {
        if (editorInfo().enterIsAction()) {
            val action = (editorInfo()?.imeOptions ?: 0) and
                EditorInfo.IME_MASK_ACTION
            inputConnection()?.performEditorAction(action)
        } else {
            inputConnection()?.commitText("\n", 1)
        }
    }

    // Multi-line fields (notes, code editors) expect a literal tab
    // character; single-line fields have no use for one, so a raw
    // KEYCODE_TAB is sent instead and left to the app's own key handling,
    // which is what moves focus to the next field.
    override fun tab() {
        val inputType = editorInfo()?.inputType ?: 0
        if (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0) {
            inputConnection()?.commitText("\t", 1)
        } else {
            inputConnection()?.sendKeyPress(KeyEvent.KEYCODE_TAB)
        }
    }

    // A single raw synthetic key press (down+up), forwarded as-is with the
    // given modifiers -- unlike moveCursor below, this doesn't assume the
    // receiving view treats it as cursor movement; that's up to whatever
    // has focus (could scroll, navigate, trigger a shortcut, etc).
    override fun sendKey(key: KeyType, modifiers: Set<ModifierKeyType>) {
        val code = keycodeFor(key) ?: return
        val metaState = modifiers.fold(0) { acc, m -> acc or metaStateFor(m) }
        inputConnection()?.sendKeyPress(code, metaState)
    }

    override fun moveCursor(x: Int, y: Int, select: Boolean) {
        val ic = inputConnection() ?: return
        val metaState = if (select) metaStateFor(ModifierKeyType.ShiftLeft) else 0
        if (y != 0) {
            val code = if (y < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN
            repeat(kotlin.math.abs(y).coerceAtMost(MAX_CURSOR_MOVE_STEPS)) { ic.sendKeyPress(code, metaState) }
        }
        if (x != 0) {
            val code = if (x < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
            repeat(kotlin.math.abs(x).coerceAtMost(MAX_CURSOR_MOVE_STEPS)) { ic.sendKeyPress(code, metaState) }
        }
    }

    private fun press(code: Int, ctrl: Boolean, select: Boolean) {
        var metaState = 0
        if (ctrl) metaState = metaState or metaStateFor(ModifierKeyType.ControlLeft)
        if (select) metaState = metaState or metaStateFor(ModifierKeyType.ShiftLeft)
        inputConnection()?.sendKeyPress(code, metaState)
    }

    override fun navigatePageUp(select: Boolean) = press(KeyEvent.KEYCODE_PAGE_UP, ctrl = false, select)
    override fun navigatePageDown(select: Boolean) = press(KeyEvent.KEYCODE_PAGE_DOWN, ctrl = false, select)
    override fun navigateBlankLinePrev(select: Boolean) = press(KeyEvent.KEYCODE_DPAD_UP, ctrl = true, select)
    override fun navigateBlankLineNext(select: Boolean) = press(KeyEvent.KEYCODE_DPAD_DOWN, ctrl = true, select)

    override fun selectAll() {
        inputConnection()?.performContextMenuAction(android.R.id.selectAll)
    }

    override fun copy() {
        inputConnection()?.performContextMenuAction(android.R.id.copy)
    }

    override fun paste() {
        inputConnection()?.performContextMenuAction(android.R.id.paste)
    }

    override fun undo() {
        inputConnection()?.performContextMenuAction(android.R.id.undo)
    }

    override fun redo() {
        inputConnection()?.performContextMenuAction(android.R.id.redo)
    }

    override fun getTextAndCursors(): TextAndCursorsType {
        val et = inputConnection()
            ?.getExtractedText(ExtractedTextRequest(), 0)
            ?: return TextAndCursorsType("", null, 0, 0)

        return TextAndCursorsType(
            text = et.text.toString(),
            startOffset = et.startOffset,
            anchor = et.selectionStart,
            active = et.selectionEnd,
        )
    }

    override fun fieldTraits(): FieldTraitsType {
        val info = editorInfo()
        return EditorInfoReader.read(info?.inputType ?: 0, info?.imeOptions ?: 0)
    }

    override fun setSelection(anchor: Int, active: Int) {
        inputConnection()?.setSelection(anchor, active)
    }
}

private fun EditorInfo?.enterIsAction(): Boolean {
    val opts = this?.imeOptions ?: 0
    return opts and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0 &&
        (opts and EditorInfo.IME_MASK_ACTION) in IME_ENTER_IS_ACTION
}
