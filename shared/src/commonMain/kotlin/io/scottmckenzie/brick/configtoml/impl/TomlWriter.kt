package io.scottmckenzie.brick.configtoml.impl

// Builds pieces of TOML text.
internal object TomlWriter {
    private val BARE_KEY_RE = Regex("""^[A-Za-z0-9_-]+$""")

    fun key(name: String): String = if (BARE_KEY_RE.matches(name)) name else string(name)

    fun string(value: String): String {
        val sb = StringBuilder("\"")
        for (ch in value) {
            when {
                ch == '\\' -> sb.append("\\\\")
                ch == '"' -> sb.append("\\\"")
                ch == '\t' -> sb.append("\\t")
                ch == '\n' -> sb.append("\\n")
                ch == '\r' -> sb.append("\\r")
                ch.code < 0x20 -> sb.append("\\u")
                    .append(ch.code.toString(16).uppercase().padStart(4, '0'))
                else -> sb.append(ch)
            }
        }
        return sb.append("\"").toString()
    }

    fun array(items: List<String>): String = items.joinToString(", ", "[ ", " ]")

    fun inlineTable(entries: List<String>): String =
        if (entries.isEmpty()) "{}" else "{ " + entries.joinToString(", ") + " }"

    // A table with no entries is still written, so a round trip keeps it.
    fun table(path: String, entries: List<String>): String = (listOf("[$path]") + entries).joinToString("\n")
}
