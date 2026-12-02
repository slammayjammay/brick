package io.scottmckenzie.brick.markdown

// A part of a markdown text that couldn't be read. [text] is the block holding
// it, as written, which is shown in its place.
internal sealed interface MarkdownProblemType {
    val text: String

    // Syntax that isn't supported, or a malformed widget tag.
    data class Unsupported(override val text: String, val reason: String) : MarkdownProblemType

    data class UnknownWidget(override val text: String, val name: String) : MarkdownProblemType

    // [reason] is why the widget's reader rejected the tag.
    data class BadWidget(override val text: String, val reason: String) : MarkdownProblemType
}
