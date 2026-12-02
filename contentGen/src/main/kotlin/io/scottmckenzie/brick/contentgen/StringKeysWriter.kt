package io.scottmckenzie.brick.contentgen

// Writes each string's key as a constant, so a key that doesn't exist fails to compile.
internal object StringKeysWriter {
    private val KEY = Regex("[a-z][a-z0-9_]*")

    fun write(keys: Set<String>): String = buildString {
        append("package io.scottmckenzie.brick.localization\n\n")
        append("internal object Strings {\n")
        for (key in keys.sorted()) {
            require(KEY.matches(key)) { "string key must be lowercase letters, digits, and underscores: $key" }
            append("    const val `$key` = \"$key\"\n")
        }
        append("}\n")
    }
}
