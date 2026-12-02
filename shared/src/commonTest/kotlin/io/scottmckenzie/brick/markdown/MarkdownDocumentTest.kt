package io.scottmckenzie.brick.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownDocumentTest {

    private val accepts = MarkdownWidgetReader {}

    @Test
    fun widgetTagsAreListedInOrderIncludingThoseInListItems() {
        assertEquals(
            listOf(
                MarkdownWidgetTagType("A"),
                MarkdownWidgetTagType("B", mapOf("x" to "1")),
                MarkdownWidgetTagType("C"),
            ),
            MarkdownDocument.parse(
                "<A/>\n\ntext\n\n- item\n\n  <B x=\"1\"/>\n\n<C/>",
                mapOf("A" to accepts, "B" to accepts, "C" to accepts),
            ).widgets,
        )
    }

    @Test
    fun documentWithoutWidgetsListsNone() {
        assertEquals(emptyList(), MarkdownDocument.parse("# Title\n\ntext").widgets)
    }

    @Test
    fun unreadablePartsAreProblems() {
        val document = MarkdownDocument.parse(
            "~~struck~~\n\n<Unknown/>\n\n<Bad/>\n\nfine",
            mapOf("Bad" to MarkdownWidgetReader { throw IllegalArgumentException("no") }),
        )
        assertEquals(
            listOf(
                MarkdownProblemType.Unsupported("~~struck~~", "unsupported markdown: Markdown:STRIKETHROUGH"),
                MarkdownProblemType.UnknownWidget("<Unknown/>", "Unknown"),
                MarkdownProblemType.BadWidget("<Bad/>", "no"),
            ),
            document.problems,
        )
        assertEquals(emptyList(), document.widgets)
    }
}
