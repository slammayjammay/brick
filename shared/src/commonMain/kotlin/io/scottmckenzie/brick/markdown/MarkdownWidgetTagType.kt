package io.scottmckenzie.brick.markdown

// A custom widget written as a self-closing tag on its own line, e.g.
// <Name key="value" flag/>. [values] holds the key="value" attributes and
// [flags] the bare ones.
internal data class MarkdownWidgetTagType(
    val name: String,
    val values: Map<String, String> = emptyMap(),
    val flags: Set<String> = emptySet(),
)
