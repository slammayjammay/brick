package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.textfield.TextEditor
import io.scottmckenzie.brick.textfield.TextNavigation

// Moves one end of a target's selection by x graphemes and y lines. The other
// end stays put.
internal class SelectionMover(
    private val fieldReader: FieldReader,
) {

    fun moveAnchor(target: TextEditor, x: Int, y: Int) = move(target, moveAnchor = true, x, y)

    fun moveActive(target: TextEditor, x: Int, y: Int) = move(target, moveAnchor = false, x, y)

    private fun move(target: TextEditor, moveAnchor: Boolean, x: Int, y: Int) {
        if (x == 0 && y == 0) return
        // Checked before the field is ever read, so password text is never
        // pulled into memory.
        if (target.fieldTraits().hidesText) return
        val field = fieldReader.read(target) ?: return
        val start = field.startOffset ?: return

        val end = if (moveAnchor) field.anchor else field.active
        val moved = TextNavigation.move(field.text, end, x, y)
        if (moveAnchor) target.setSelection(start + moved, start + field.active)
        else target.setSelection(start + field.anchor, start + moved)
    }
}
