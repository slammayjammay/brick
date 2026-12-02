package io.scottmckenzie.brick.textfield

import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.fieldtraits.TextInputTraitsReader
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.convert
import platform.Foundation.NSMakeRange
import platform.Foundation.NSString
import platform.Foundation.NSStringEnumerationByComposedCharacterSequences
import platform.Foundation.enumerateSubstringsInRange
import platform.UIKit.UITextDocumentProxyProtocol

// [proxy] is read on every call, since the field behind it changes.
class TextDocumentProxyTextEditor(
    private val proxy: () -> UITextDocumentProxyProtocol?,
    private val clipboard: TextClipboard,
) : TextEditor {
    // One deleteBackward removes one grapheme cluster, so that is the unit
    // returned here, rather than UTF-16 units.
    @OptIn(ExperimentalForeignApi::class)
    @Suppress("CAST_NEVER_SUCCEEDS")
    override fun commitText(text: String): Int {
        val target = proxy() ?: return 0
        target.insertText(text)
        var clusters = 0
        (text as NSString).enumerateSubstringsInRange(
            NSMakeRange(0.convert(), text.length.convert()),
            NSStringEnumerationByComposedCharacterSequences,
        ) { _, _, _, _ -> clusters++ }
        return clusters
    }

    override fun deleteLastInsert(count: Int) {
        repeat(count) { proxy()?.deleteBackward() }
    }

    override fun backspace() {
        proxy()?.deleteBackward()
    }

    override fun enter() {
        proxy()?.insertText("\n")
    }

    override fun tab() {
        proxy()?.insertText("\t")
    }

    override fun delete() {}
    override fun backspaceWord() {}
    override fun deleteWord() {}
    override fun sendKey(key: KeyType, modifiers: Set<ModifierKeyType>) {}

    // Only moves along the line; there is no vertical move or selecting.
    override fun moveCursor(x: Int, y: Int, select: Boolean) {
        if (x != 0) proxy()?.adjustTextPositionByCharacterOffset(x.toLong())
    }

    override fun home(select: Boolean) {}
    override fun end(select: Boolean) {}
    override fun navigateWordPrev(select: Boolean) {}
    override fun navigateWordNext(select: Boolean) {}
    override fun navigateDocStart(select: Boolean) {}
    override fun navigateDocEnd(select: Boolean) {}
    override fun navigatePageUp(select: Boolean) {}
    override fun navigatePageDown(select: Boolean) {}
    override fun navigateBlankLinePrev(select: Boolean) {}
    override fun navigateBlankLineNext(select: Boolean) {}
    override fun selectAll() {}

    override fun copy() {
        val selected = proxy()?.selectedText ?: return
        if (selected.isNotEmpty()) clipboard.copy(selected)
    }

    override fun cut() {
        val target = proxy() ?: return
        val selected = target.selectedText ?: return
        if (selected.isEmpty()) return
        clipboard.copy(selected)
        target.deleteBackward()
    }

    override fun paste() = clipboard.paste { proxy()?.insertText(it) }

    override fun undo() {}
    override fun redo() {}


    override fun getTextAndCursors(): TextAndCursorsType {
        val target = proxy() ?: return TextAndCursorsType("", null, 0, 0)
        val before = target.documentContextBeforeInput ?: ""
        val selected = target.selectedText ?: ""
        val after = target.documentContextAfterInput ?: ""
        return TextAndCursorsType(
            text = before + selected + after,
            startOffset = 0,
            anchor = before.length,
            active = before.length + selected.length,
        )
    }

    override fun fieldTraits(): FieldTraitsType {
        val current = proxy() ?: return TextInputTraitsReader.noField()
        return TextInputTraitsReader.read(current)
    }



    override fun setSelection(anchor: Int, active: Int) {
        if (anchor != active) return
        val target = proxy() ?: return
        val distance = active - getTextAndCursors().active
        if (distance != 0) target.adjustTextPositionByCharacterOffset(distance.toLong())
    }
}
