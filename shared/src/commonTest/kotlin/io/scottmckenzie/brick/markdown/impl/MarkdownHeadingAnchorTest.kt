package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownInlineType
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownHeadingAnchorTest {

    private fun anchor(text: String) = MarkdownHeadingAnchor.of(listOf(MarkdownInlineType.Text(text)))

    @Test
    fun spacesBecomeHyphensAndCaseIsLowered() {
        assertEquals("memorization-tips", anchor("Memorization tips"))
    }

    @Test
    fun punctuationIsDropped() {
        assertEquals("n-and-burst-consonants", anchor(""""n" and burst consonants"""))
        assertEquals("misfits", anchor("Misfits:"))
    }

    @Test
    fun existingHyphensAndDigitsAreKept() {
        assertEquals("the-4-a-z-cells", anchor("The 4 a-z cells"))
    }

    @Test
    fun styledPiecesCountAsTheirText() {
        val text = listOf(
            MarkdownInlineType.Text("Use "),
            MarkdownInlineType.Code("x"),
            MarkdownInlineType.Bold(listOf(MarkdownInlineType.Text(" And"))),
            MarkdownInlineType.Accent(listOf(MarkdownInlineType.Text(" y"))),
        )
        assertEquals("use-x-and-y", MarkdownHeadingAnchor.of(text))
    }
}
