package io.scottmckenzie.brick.markdown

import io.scottmckenzie.brick.markdown.impl.MarkdownHeadingAnchor

internal sealed interface MarkdownBlockType {
    data class Heading(val level: Int, val text: List<MarkdownInlineType>) : MarkdownBlockType {
        val anchor: String = MarkdownHeadingAnchor.of(text)
    }

    data class Paragraph(val text: List<MarkdownInlineType>) : MarkdownBlockType

    // A fenced block of code, kept exactly as written (the language after the
    // opening fence is dropped). Lines are joined with \n.
    data class CodeBlock(val code: String) : MarkdownBlockType

    data class ListBlock(val items: List<ListItem>) : MarkdownBlockType

    data class Widget(val widget: MarkdownWidgetTagType) : MarkdownBlockType

    // marker is the bullet or number as written, e.g. "-" or "1.".
    data class ListItem(val marker: String, val blocks: List<MarkdownBlockType>)
}
