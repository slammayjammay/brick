package io.scottmckenzie.brick.markdown

// The pieces a paragraph or heading is made of, with no looks attached.
internal sealed interface MarkdownInlineType {
    data class Text(val text: String) : MarkdownInlineType

    data class Italic(val children: List<MarkdownInlineType>) : MarkdownInlineType

    data class Bold(val children: List<MarkdownInlineType>) : MarkdownInlineType

    // Shown as written; nothing inside it is markdown.
    data class Code(val code: String) : MarkdownInlineType

    // [target] is the link destination as written.
    data class Link(val target: String, val children: List<MarkdownInlineType>) : MarkdownInlineType

    // The text between @% and %@.
    data class Accent(val children: List<MarkdownInlineType>) : MarkdownInlineType
}
