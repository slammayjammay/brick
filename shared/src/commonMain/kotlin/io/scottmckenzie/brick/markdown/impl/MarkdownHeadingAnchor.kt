package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownInlineType


internal object MarkdownHeadingAnchor {
    fun of(headingText: List<MarkdownInlineType>): String =
        plainText(headingText)
            .filter { it.isLetterOrDigit() || it == ' ' || it == '-' }
            .lowercase()
            .replace(' ', '-')

    private fun plainText(inlines: List<MarkdownInlineType>): String = inlines.joinToString("") { inline ->
        when (inline) {
            is MarkdownInlineType.Text -> inline.text
            is MarkdownInlineType.Code -> inline.code
            is MarkdownInlineType.Italic -> plainText(inline.children)
            is MarkdownInlineType.Bold -> plainText(inline.children)
            is MarkdownInlineType.Link -> plainText(inline.children)
            is MarkdownInlineType.Accent -> plainText(inline.children)
        }
    }
}
