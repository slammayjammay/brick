package io.scottmckenzie.brick.brickcore.impl

import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.textfield.FakeTextEditor
import io.scottmckenzie.brick.textfield.TEST_TEXT_TRAITS
import io.scottmckenzie.brick.textfield.TextAndCursorsType
import io.scottmckenzie.brick.textfield.TextEditor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Runtime behaviour of findChar against a fake editor, with no
// BrickKeyboard.
class FindCharTest {

    private val editor = FakeTextEditor("hello world")
    private val notices = mutableListOf<DisplayText>()
    private val findChar = newFindChar()

    private fun newFindChar() = FindChar(FieldReader { notices += it })

    private fun cursor(at: Int) = editor.setSelection(at, at)
    private fun anchor() = editor.getTextAndCursors().anchor
    private fun active() = editor.getTextAndCursors().active

    private val none = FindCharFlags()

    // --- fully specified ---

    @Test fun `FindCharNext lands after the match`() {
        cursor(0)
        findChar.find(editor, forward = true, 'o', none)
        assertEquals(5, anchor()) // "hello| world"
    }

    @Test fun `FindCharPrev lands after the match and skips the char behind the cursor`() {
        // "hello wo|rld" (cursor 8): the 'o' at index 7 is immediately behind
        // the cursor and is skipped; the hit is the 'o' in "hello" (index 4).
        cursor(8)
        findChar.find(editor, forward = false, 'o', none)
        assertEquals(5, anchor())
    }

    @Test fun `not found does not move`() {
        cursor(0)
        findChar.find(editor, forward = true, 'z', none)
        assertEquals(0, anchor())
    }

    @Test fun `landing after the match keeps the found char backspace-deletable`() {
        cursor(0)
        findChar.find(editor, forward = true, 'w', none) // lands after 'w'
        editor.backspace()
        assertEquals("hello orld", editor.text)
    }

    @Test fun `collapsed cursor collapses to the landing point`() {
        cursor(0)
        findChar.find(editor, forward = true, 'o', none)
        assertEquals(5 to 5, anchor() to active())
    }

    @Test fun `existing selection keeps the anchor and moves the active end`() {
        editor.setSelection(2, 4) // "he[ll]o world"
        findChar.find(editor, forward = true, 'w', none)
        assertEquals(2 to 7, anchor() to active())
    }

    @Test fun `backward past the anchor reverses the selection`() {
        editor.setSelection(6, 9) // "hello [wor]ld"
        findChar.find(editor, forward = false, 'h', none)
        assertEquals(6 to 1, anchor() to active())
    }

    @Test fun `search starts from the active end of a backward selection`() {
        editor.setSelection(9, 6) // anchor 9, active 6: "hello [wor]ld"
        findChar.find(editor, forward = true, 'l', none)
        assertEquals(9 to 10, anchor() to active())
    }

    @Test fun `backward inside a selection shrinks it`() {
        // 1234[sometext]7890: the 'm' at index 6 lands at 7 -> 1234[som]etext7890.
        val e = FakeTextEditor("1234sometext7890")
        val c = newFindChar()
        e.setSelection(4, 12)
        c.find(e, forward = false, 'm', none)
        assertEquals(4 to 7, e.getTextAndCursors().anchor to e.getTextAndCursors().active)
    }

    @Test fun `backward before the anchor reverses the selection`() {
        // The '2' at index 1 lands at 2, before anchor 4: the anchor stays and
        // the active end crosses it.
        val e = FakeTextEditor("1234sometext7890")
        val c = newFindChar()
        e.setSelection(4, 12)
        c.find(e, forward = false, '2', none)
        assertEquals(4 to 2, e.getTextAndCursors().anchor to e.getTextAndCursors().active)
    }

    // --- sameLine / anyCase flags ---

    @Test fun `sameLine does not cross a newline`() {
        val e = FakeTextEditor("ab\ncd")
        val c = newFindChar()
        e.setSelection(0, 0)
        c.find(e, forward = true, 'c', FindCharFlags(sameLine = true))
        assertEquals(0, e.getTextAndCursors().anchor)
        c.find(e, forward = true, 'c', FindCharFlags(sameLine = false))
        assertEquals(4, e.getTextAndCursors().anchor)
    }

    @Test fun `anyCase matches across case`() {
        val e = FakeTextEditor("abcJ")
        val c = newFindChar()
        e.setSelection(0, 0)
        c.find(e, forward = true, 'j', FindCharFlags(anyCase = true))
        assertEquals(4, e.getTextAndCursors().anchor)
    }

    // --- password field ---

    @Test fun `password field - no arm, no move, no replay`() {
        val e = FakeTextEditor("hello world", traits = TEST_TEXT_TRAITS.copy(visibility = FieldVisibilityType.Hidden))
        val c = newFindChar()
        e.setSelection(0, 0)

        c.arm(e, forward = true, none)
        assertFalse(c.isArmed)

        c.find(e, forward = true, 'o', none)
        assertEquals(0, e.getTextAndCursors().anchor)

        c.replay(e) // nothing was recorded
        assertEquals(0, e.getTextAndCursors().anchor)
    }

    // --- read failure ---

    @Test fun `read failure notifies and does not move`() {
        cursor(3)
        editor.readThrows = true
        findChar.find(editor, forward = true, 'o', none)
        editor.readThrows = false
        assertEquals(1, notices.size)
        assertEquals(3, anchor())
    }

    @Test fun `read failure still records the replay so a later replay retries`() {
        editor.readThrows = true
        cursor(11)
        findChar.find(editor, forward = false, 'h', none) // fails
        editor.readThrows = false
        findChar.replay(editor) // now succeeds
        assertEquals(1, anchor())
    }

    // --- armed intercept ---

    @Test fun `armed then a character finds it and clears the arm`() {
        cursor(0)
        findChar.arm(editor, forward = true, none)
        findChar.consumeArm(editor, 'o')
        assertEquals(5, anchor())
        assertFalse(findChar.isArmed)
    }

    @Test fun `armed backward then a character finds it backward and clears the arm`() {
        cursor(11)
        findChar.arm(editor, forward = false, none)
        findChar.consumeArm(editor, 'o')
        assertEquals(8, anchor()) // "hello wo|rld"
        assertFalse(findChar.isArmed)
    }

    @Test fun `an armed backward find uses the flags it was armed with`() {
        cursor(11)
        findChar.arm(editor, forward = false, FindCharFlags(anyCase = true))
        findChar.consumeArm(editor, 'W')
        assertEquals(7, anchor()) // "hello w|orld"
    }

    @Test fun `armed then no character is swallowed - no move, arm cleared`() {
        cursor(0)
        findChar.arm(editor, forward = true, none)
        findChar.consumeArm(editor, null)
        assertEquals(0, anchor())
        assertFalse(findChar.isArmed)
    }

    @Test fun `consumeArm with nothing armed is a no-op`() {
        cursor(0)
        findChar.consumeArm(editor, 'o')
        assertEquals(0, anchor())
    }

    // --- replay ---

    @Test fun `FindCharReplay with no prior attempt is a no-op`() {
        cursor(3)
        findChar.replay(editor)
        assertEquals(3, anchor())
    }

    @Test fun `replay re-runs the last attempt and keeps progressing backward`() {
        val e = FakeTextEditor("banana")
        val c = newFindChar()
        e.setSelection(6, 6)
        c.find(e, forward = false, 'a', none)
        assertEquals(4, e.getTextAndCursors().anchor)
        c.replay(e)
        assertEquals(2, e.getTextAndCursors().anchor)
    }

    @Test fun `replay of a backward find keeps its flags`() {
        // Each hit is a lowercase 'a' for the target 'A', so a replay that
        // lost anyCase would skip to the 'A' at index 0 instead.
        val e = FakeTextEditor("AaaA")
        val c = newFindChar()
        e.setSelection(4, 4)
        c.find(e, forward = false, 'A', FindCharFlags(anyCase = true))
        assertEquals(3, e.getTextAndCursors().anchor)
        c.replay(e)
        assertEquals(2, e.getTextAndCursors().anchor)
    }

    @Test fun `replay repeats a find that was armed backward`() {
        val e = FakeTextEditor("banana")
        val c = newFindChar()
        e.setSelection(6, 6)
        c.arm(e, forward = false, none)
        c.consumeArm(e, 'a')
        assertEquals(4, e.getTextAndCursors().anchor)
        c.replay(e)
        assertEquals(2, e.getTextAndCursors().anchor)
    }

    // --- lifetime ---

    @Test fun `disarm clears the arm but keeps the replay record`() {
        cursor(0)
        findChar.find(editor, forward = true, 'o', none) // records replay
        findChar.arm(editor, forward = true, none) // arms
        findChar.disarm()
        assertFalse(findChar.isArmed)

        cursor(0)
        findChar.replay(editor) // replay survived
        assertEquals(5, anchor())
    }

    @Test fun `reset clears the arm and the replay record`() {
        cursor(0)
        findChar.find(editor, forward = true, 'o', none)
        findChar.arm(editor, forward = true, none)
        findChar.reset()
        assertFalse(findChar.isArmed)

        cursor(11)
        findChar.replay(editor) // nothing to replay
        assertEquals(11, anchor())
    }

    @Test fun `disarm after arm disarms`() {
        findChar.arm(editor, forward = true, none)
        assertTrue(findChar.isArmed)
        findChar.disarm()
        assertFalse(findChar.isArmed)
    }

    // --- where the read text starts in the field ---

    private fun windowedFind(startOffset: Int?): List<Pair<Int, Int>> {
        val set = mutableListOf<Pair<Int, Int>>()
        val windowed = object : TextEditor by editor {
            // "world" is the field's text from offset 6 on.
            override fun getTextAndCursors() =
                TextAndCursorsType("world", startOffset = startOffset, anchor = 0, active = 0)

            override fun setSelection(anchor: Int, active: Int) {
                set += anchor to active
            }
        }
        newFindChar().find(windowed, forward = true, 'r', none)
        return set
    }

    @Test fun `offsets are translated when the text starts part way into the field`() {
        assertEquals(listOf(9 to 9), windowedFind(startOffset = 6))
    }

    @Test fun `nothing is set when where the text starts in the field is unknown`() {
        assertEquals(emptyList(), windowedFind(startOffset = null))
    }
}
