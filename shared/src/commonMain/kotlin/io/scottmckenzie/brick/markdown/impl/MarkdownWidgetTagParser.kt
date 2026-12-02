package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType

internal object MarkdownWidgetTagParser {
    private val tag =
        Regex("""<([A-Za-z][A-Za-z0-9]*)((?:\s+[A-Za-z][A-Za-z0-9]*(?:="[^"]*")?)*)\s*/>""")

    private val attribute = Regex("""([A-Za-z][A-Za-z0-9]*)(?:="([^"]*)")?""")

    // [html] must be exactly one widget tag, or this throws.
    fun parse(html: String): MarkdownWidgetTagType {
        val match = tag.matchEntire(html) ?: error("unsupported markdown widget tag: $html")
        val values = mutableMapOf<String, String>()
        val flags = mutableSetOf<String>()
        for (found in attribute.findAll(match.groupValues[2])) {
            val name = found.groupValues[1]
            check(name !in values && name !in flags) { "repeated attribute $name in markdown widget tag: $html" }
            val value = found.groups[2]
            if (value == null) flags += name else values[name] = value.value
        }
        return MarkdownWidgetTagType(match.groupValues[1], values, flags)
    }
}
