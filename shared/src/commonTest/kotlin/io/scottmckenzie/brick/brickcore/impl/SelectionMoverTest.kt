package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.FakeTextEditor
import io.scottmckenzie.brick.textfield.TEST_TEXT_TRAITS
import io.scottmckenzie.brick.textfield.TextAndCursorsType
import io.scottmckenzie.brick.textfield.TextEditor
import kotlin.test.Test
import kotlin.test.assertEquals

// Runtime behaviour of the selection moves against a fake editor, with no
// BrickKeyboard. The movement math itself is covered by
// TextNavigationTest.
class SelectionMoverTest {

    private val editor = FakeTextEditor("hello world")
    private val notices = mutableListOf<DisplayText>()
    private val mover = SelectionMover(FieldReader { notices += it })

    private fun select(anchor: Int, active: Int) = editor.setSelection(anchor, active)

    @Test fun `moveActive moves the active end and keeps the anchor`() {
        select(2, 5)
        mover.moveActive(editor, 2, 0)
        assertEquals(2 to 7, editor.selection)
    }

    @Test fun `moveAnchor moves the anchor and keeps the active end`() {
        select(2, 5)
        mover.moveAnchor(editor, -2, 0)
        assertEquals(0 to 5, editor.selection)
    }

    @Test fun `moveActive with no selection creates one`() {
        select(3, 3)
        mover.moveActive(editor, 2, 0)
        assertEquals(3 to 5, editor.selection)
    }

    @Test fun `moveAnchor with no selection creates one`() {
        select(3, 3)
        mover.moveAnchor(editor, -1, 0)
        assertEquals(2 to 3, editor.selection)
    }

    @Test fun `moveAnchor past the active end flips the selection`() {
        select(2, 3)
        mover.moveAnchor(editor, 3, 0)
        assertEquals(5 to 3, editor.selection)
    }

    @Test fun `moveActive past the anchor flips the selection`() {
        select(3, 4)
        mover.moveActive(editor, -3, 0)
        assertEquals(3 to 1, editor.selection)
    }

    @Test fun `y moves by newline separated lines`() {
        val multiline = FakeTextEditor("abc\ndef\nghi")
        multiline.setSelection(1, 1)
        mover.moveActive(multiline, 0, 2)
        assertEquals(1 to 9, multiline.selection)
    }

    @Test fun `moves stop at the ends of the text`() {
        select(4, 8)
        mover.moveActive(editor, 50, 0)
        mover.moveAnchor(editor, -50, 0)
        assertEquals(0 to 11, editor.selection)
    }

    @Test fun `a zero move does nothing and reads nothing`() {
        select(2, 5)
        mover.moveActive(editor, 0, 0)
        assertEquals(2 to 5, editor.selection)
        assertEquals(0, editor.reads)
    }

    @Test fun `a password field does nothing and is never read`() {
        val password = FakeTextEditor("secret", traits = TEST_TEXT_TRAITS.copy(visibility = FieldVisibilityType.Hidden))
        password.setSelection(1, 3)
        mover.moveActive(password, 1, 0)
        mover.moveAnchor(password, 1, 0)
        assertEquals(1 to 3, password.selection)
        assertEquals(0, password.reads)
    }

    @Test fun `a failed read notifies and leaves the selection`() {
        select(2, 5)
        editor.readThrows = true
        mover.moveActive(editor, 1, 0)
        editor.readThrows = false
        assertEquals(1, notices.size)
        assertEquals(2 to 5, editor.selection)
    }

    @Test fun `offsets are translated when the text starts part way into the field`() {
        val set = mutableListOf<Pair<Int, Int>>()
        val windowed = object : TextEditor by editor {
            // "world" is the field's text from offset 6 on.
            override fun getTextAndCursors() =
                TextAndCursorsType("world", startOffset = 6, anchor = 2, active = 3)

            override fun setSelection(anchor: Int, active: Int) {
                set += anchor to active
            }
        }
        mover.moveAnchor(windowed, 1, 0)
        mover.moveActive(windowed, -1, 0)
        assertEquals(listOf(9 to 9, 8 to 8), set)
    }

    @Test fun `nothing is set when where the text starts in the field is unknown`() {
        val set = mutableListOf<Pair<Int, Int>>()
        val unknown = object : TextEditor by editor {
            override fun getTextAndCursors() =
                TextAndCursorsType("world", startOffset = null, anchor = 2, active = 3)

            override fun setSelection(anchor: Int, active: Int) {
                set += anchor to active
            }
        }
        mover.moveAnchor(unknown, 1, 0)
        mover.moveActive(unknown, -1, 0)
        assertEquals(emptyList(), set)
    }
}
