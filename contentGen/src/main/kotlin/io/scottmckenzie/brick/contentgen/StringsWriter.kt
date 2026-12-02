package io.scottmckenzie.brick.contentgen

import io.scottmckenzie.brick.userlocale.LocaleStringType

// Writes a Compose resources strings file holding each string under its key.
internal object StringsWriter {
    fun write(strings: Map<String, LocaleStringType>): String = buildString {
        append("<resources>\n")
        for ((key, string) in strings.toSortedMap()) {
            when (string) {
                is LocaleStringType.Text -> append("    <string name=\"$key\">${escape(string.text)}</string>\n")
                is LocaleStringType.Plural -> {
                    append("    <plurals name=\"$key\">\n")
                    for ((category, form) in string.forms) {
                        append("        <item quantity=\"${category.name.lowercase()}\">${escape(form)}</item>\n")
                    }
                    append("    </plurals>\n")
                }
            }
        }
        append("</resources>\n")
    }


    private fun escape(text: String): String = buildString {
        for (c in text) {
            when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '\\' -> append("\\\\")
                else -> append(c)
            }
        }
    }
}
