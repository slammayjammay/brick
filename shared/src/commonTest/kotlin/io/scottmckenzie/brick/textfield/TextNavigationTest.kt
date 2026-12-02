package io.scottmckenzie.brick.textfield

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TextNavigationTest {

    private val thumbsUp = "👍"

    // --- lineStart / lineEnd ---

    @Test fun `lineStart and lineEnd find the line around an offset`() {
        val text = "ab\ncde\nf"
        assertEquals(3, TextNavigation.lineStart(text, 5))
        assertEquals(6, TextNavigation.lineEnd(text, 5))
    }

    @Test fun `lineStart and lineEnd on a line break belong to the line before it`() {
        val text = "ab\ncde"
        assertEquals(0, TextNavigation.lineStart(text, 2))
        assertEquals(2, TextNavigation.lineEnd(text, 2))
    }

    // --- blank lines ---

    @Test fun `nextBlankLine goes to the start of the first blank line below`() {
        val text = "ab\ncd\n\nef"
        assertEquals(6, TextNavigation.nextBlankLine(text, 0))
        assertEquals(6, TextNavigation.nextBlankLine(text, 4))
    }

    @Test fun `previousBlankLine goes to the start of the first blank line above`() {
        val text = "ab\n\ncd\nef"
        assertEquals(3, TextNavigation.previousBlankLine(text, 8))
        assertEquals(3, TextNavigation.previousBlankLine(text, 4))
    }

    @Test fun `blank lines hold only whitespace`() {
        val text = "ab\n \t\r\ncd"
        assertEquals(3, TextNavigation.nextBlankLine(text, 0))
        assertEquals(3, TextNavigation.previousBlankLine(text, 8))
    }

    @Test fun `a line with other characters is not blank`() {
        assertEquals(8, TextNavigation.nextBlankLine("ab\n .\ncd", 0))
        assertEquals(0, TextNavigation.previousBlankLine("ab\n .\ncd", 8))
    }

    @Test fun `a run of blank lines is skipped from inside it`() {
        val text = "a\n\n \n\nb\n\nc"
        assertEquals(8, TextNavigation.nextBlankLine(text, 2))
        assertEquals(8, TextNavigation.nextBlankLine(text, 5))
        assertEquals(0, TextNavigation.previousBlankLine(text, 5))
        assertEquals(5, TextNavigation.previousBlankLine(text, 7))
    }

    @Test fun `with no blank line the move goes to the text edges`() {
        val text = "ab\ncd\nef"
        assertEquals(text.length, TextNavigation.nextBlankLine(text, 0))
        assertEquals(0, TextNavigation.previousBlankLine(text, 8))
    }

    @Test fun `the text edges are where blank runs at the ends lead`() {
        val text = "\n\nab\n\n"
        assertEquals(0, TextNavigation.previousBlankLine(text, 1))
        assertEquals(text.length, TextNavigation.nextBlankLine(text, text.length))
    }

    @Test fun `empty text stays at zero`() {
        assertEquals(0, TextNavigation.nextBlankLine("", 0))
        assertEquals(0, TextNavigation.previousBlankLine("", 0))
    }

    // --- horizontal ---

    @Test fun `x moves forward and back`() {
        assertEquals(3, TextNavigation.move("hello", 1, 2, 0))
        assertEquals(1, TextNavigation.move("hello", 3, -2, 0))
    }

    @Test fun `x stops at the ends of the text`() {
        assertEquals(5, TextNavigation.move("hello", 3, 10, 0))
        assertEquals(0, TextNavigation.move("hello", 3, -10, 0))
    }

    @Test fun `a huge x still stops at the end`() {
        assertEquals(5, TextNavigation.move("hello", 0, Int.MAX_VALUE, 0))
        assertEquals(0, TextNavigation.move("hello", 5, Int.MIN_VALUE + 1, 0))
    }

    @Test fun `x crosses line breaks`() {
        assertEquals(3, TextNavigation.move("ab\ncd", 1, 2, 0))
        assertEquals(1, TextNavigation.move("ab\ncd", 3, -2, 0))
    }

    @Test fun `x steps over a whole emoji`() {
        val text = "a${thumbsUp}b"
        assertEquals(3, TextNavigation.move(text, 1, 1, 0))
        assertEquals(1, TextNavigation.move(text, 3, -1, 0))
    }

    @Test fun `zero move stays put`() {
        assertEquals(2, TextNavigation.move("hello", 2, 0, 0))
    }

    // --- vertical ---

    @Test fun `y down keeps the column`() {
        assertEquals(5, TextNavigation.move("abc\ndef", 1, 0, 1)) // "a|bc" -> "d|ef"
    }

    @Test fun `y up keeps the column`() {
        assertEquals(1, TextNavigation.move("abc\ndef", 5, 0, -1))
    }

    @Test fun `y onto a shorter line lands on its end`() {
        assertEquals(8, TextNavigation.move("hello\nhi", 4, 0, 1)) // "hell|o" -> "hi|"
    }

    @Test fun `y several lines`() {
        assertEquals(10, TextNavigation.move("ab\ncd\nef\ngh", 1, 0, 3)) // "a|b" -> "g|h" is 10
    }

    @Test fun `y up from the first line lands on the start of the text`() {
        assertEquals(0, TextNavigation.move("abc\ndef", 2, 0, -1))
    }

    @Test fun `y down from the last line lands on the end of the text`() {
        assertEquals(7, TextNavigation.move("abc\ndef", 5, 0, 1))
    }

    @Test fun `a huge y still stops at the end`() {
        assertEquals(7, TextNavigation.move("abc\ndef", 0, 0, Int.MAX_VALUE))
    }

    @Test fun `y moves first, then x`() {
        assertEquals(5, TextNavigation.move("abc\ndef", 0, 1, 1)) // line 1 col 0, then one right
    }

    // --- bad offsets ---

    @Test fun `a from outside the text is pulled inside`() {
        assertEquals(5, TextNavigation.move("hello", 99, 0, 0))
        assertEquals(0, TextNavigation.move("hello", -4, 0, 0))
    }

    private fun offset(
        text: String,
        from: Int,
        target: Char,
        forward: Boolean,
        crossNewlines: Boolean = true,
        ignoreCase: Boolean = false,
    ) = TextNavigation.findChar(text, from, target, forward, crossNewlines, ignoreCase)

    // --- findChar: direction ---

    @Test fun `forward finds the first match at or after the origin`() {
        assertEquals(4, offset("hello world", from = 0, target = 'o', forward = true))
        assertEquals(7, offset("hello world", from = 5, target = 'o', forward = true))
    }

    @Test fun `forward matches the char sitting at the origin`() {
        // origin char counts forward -- it lands one past it, which is new.
        assertEquals(0, offset("abc", from = 0, target = 'a', forward = true))
    }

    @Test fun `backward finds the nearest match behind the origin`() {
        // "foo|bar", FindCharPrev o -> hit index 1 (lands "fo|obar").
        assertEquals(1, offset("foobar", from = 3, target = 'o', forward = false))
    }

    @Test fun `backward never considers the char immediately behind the cursor`() {
        // "xo|x": the only 'o' is at index 1, one behind the cursor -> skipped.
        assertNull(offset("xox", from = 2, target = 'o', forward = false))
    }

    @Test fun `not found returns null both directions`() {
        assertNull(offset("hello", from = 0, target = 'z', forward = true))
        assertNull(offset("hello", from = 5, target = 'z', forward = false))
    }

    // --- findChar: sameLine (crossNewlines = false) ---

    @Test fun `sameLine stops at a newline forward`() {
        assertNull(offset("ab\ncd", from = 0, target = 'c', forward = true, crossNewlines = false))
        assertEquals(3, offset("ab\ncd", from = 0, target = 'c', forward = true, crossNewlines = true))
    }

    @Test fun `sameLine stops at a newline backward`() {
        assertNull(offset("ab\ncd", from = 5, target = 'a', forward = false, crossNewlines = false))
        assertEquals(0, offset("ab\ncd", from = 5, target = 'a', forward = false, crossNewlines = true))
    }

    @Test fun `sameLine backward no-ops when the cursor sits right against a newline`() {
        // "ab\n|cd" -- the '\n' is at origin - 1, never a match candidate, but
        // it must still stop the sameLine walk rather than being stepped over.
        assertNull(offset("ab\ncd", from = 3, target = 'a', forward = false, crossNewlines = false))
        // crossing newlines, the same search reaches the previous line.
        assertEquals(0, offset("ab\ncd", from = 3, target = 'a', forward = false, crossNewlines = true))
    }

    @Test fun `sameLine never matches a newline target`() {
        assertNull(offset("ab\ncd", from = 0, target = '\n', forward = true, crossNewlines = false))
        assertEquals(2, offset("ab\ncd", from = 0, target = '\n', forward = true, crossNewlines = true))
    }

    // --- findChar: anyCase ---

    @Test fun `anyCase on matches across case, off does not`() {
        assertEquals(3, offset("abcJ", from = 0, target = 'j', forward = true, ignoreCase = true))
        assertNull(offset("abcJ", from = 0, target = 'j', forward = true, ignoreCase = false))
    }

    // --- findChar: edges and coercion ---

    @Test fun `origin at the document edges`() {
        assertNull(offset("abc", from = 3, target = 'c', forward = true))
        assertNull(offset("abc", from = 0, target = 'a', forward = false))
    }

    @Test fun `empty text never matches`() {
        assertNull(offset("", from = 0, target = 'x', forward = true))
        assertNull(offset("", from = 0, target = 'x', forward = false))
    }

    @Test fun `fromOffset is coerced into range`() {
        assertEquals(0, offset("abc", from = -5, target = 'a', forward = true))
        assertNull(offset("abc", from = 99, target = 'a', forward = true))
    }

    // --- findChar: target kinds ---

    @Test fun `whitespace and separator targets`() {
        assertEquals(1, offset("a b", from = 0, target = ' ', forward = true))
        assertEquals(1, offset("a:b", from = 0, target = ':', forward = true))
        assertEquals(1, offset("a\tb", from = 0, target = '\t', forward = true))
        assertEquals(1, offset("a\nb", from = 0, target = '\n', forward = true))
    }

    @Test fun `non-ASCII single code unit target`() {
        assertEquals(1, offset("aéb", from = 0, target = 'é', forward = true))
    }
}
