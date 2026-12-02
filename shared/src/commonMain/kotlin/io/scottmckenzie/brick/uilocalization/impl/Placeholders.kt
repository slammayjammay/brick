package io.scottmckenzie.brick.uilocalization.impl

// Fills placeholders like %1$s and %2$d the way Compose resources does. A
// placeholder with no matching argument stays as written.
internal object Placeholders {
    private val placeholder = Regex("""%(\d+)\$[ds]""")

    fun fill(text: String, args: List<Any>): String = placeholder.replace(text) { match ->
        match.groupValues[1].toIntOrNull()?.let { args.getOrNull(it - 1) }?.toString() ?: match.value
    }
}
