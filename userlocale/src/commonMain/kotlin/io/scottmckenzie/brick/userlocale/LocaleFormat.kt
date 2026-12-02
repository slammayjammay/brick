package io.scottmckenzie.brick.userlocale

// Reads and writes locale files. A file is a list of entries, each a header
// line "@@ key" followed by its text up to the next header. Lines before the
// first header are ignored. A key ending in ".md" is a page, the key
// "language" holds the language tag, and any other key is a string. A string
// whose lines all start with a plural category, e.g. "@one 1 row", is a plural.
// Text after "#" on a header line is an example of the key's text filled in,
// e.g. "@@ rows # 3 rows", and is not part of the key.
object LocaleFormat {
    private const val HEADER = "@@"
    private const val EXAMPLE = '#'
    private const val LANGUAGE_KEY = "language"
    private const val PAGE_SUFFIX = ".md"

    private val pluralForm = Regex(
        "@(${PluralCategory.entries.joinToString("|") { it.name.lowercase() }})(?: (.*))?",
    )

    fun read(text: String): LocaleRead {
        val lines = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val problems = mutableListOf<LocaleProblemType>()
        val keys = mutableSetOf<String>()
        var language: String? = null
        val strings = linkedMapOf<String, LocaleStringType>()
        val pages = linkedMapOf<String, String>()
        val examples = linkedMapOf<String, String>()

        val headers = lines.indices.filter { lines[it].startsWith(HEADER) }
        for ((n, header) in headers.withIndex()) {
            val line = header + 1
            val name = lines[header].removePrefix(HEADER)
            val key = name.substringBefore(EXAMPLE).trim()
            val example = name.substringAfter(EXAMPLE, "").trim()
            val body = withoutBlankEnds(lines, header + 1 until (headers.getOrNull(n + 1) ?: lines.size))
            val text = body.joinToString("\n") { lines[it] }
            val first = key.isNotEmpty() && key !in keys
            when {
                key.isEmpty() -> problems += LocaleProblemType.EmptyKey(line)
                !keys.add(key) -> problems += LocaleProblemType.DuplicateKey(line, key)
                key == LANGUAGE_KEY -> language = text.trim().ifEmpty { null }
                key.endsWith(PAGE_SUFFIX) -> pages[key] = text
                else -> readString(key, line, lines, body, problems)?.let { strings[key] = it }
            }
            if (first && example.isNotEmpty()) examples[key] = example
        }
        return LocaleRead(LocaleFile(language, strings, pages, examples), problems)
    }

    fun write(file: LocaleFile): String = buildString {
        file.language?.let { entry(LANGUAGE_KEY, it) }
        for ((key, string) in file.strings) {
            val text = when (string) {
                is LocaleStringType.Text -> string.text
                is LocaleStringType.Plural -> string.forms.entries.joinToString("\n") { (category, form) ->
                    "@${category.name.lowercase()}" + if (form.isEmpty()) "" else " $form"
                }
            }
            entry(key, text, file.examples[key])
        }
        for ((key, text) in file.pages) entry(key, text, file.examples[key])
    }

    private fun StringBuilder.entry(key: String, text: String, example: String? = null) {
        if (isNotEmpty()) append('\n')
        append("$HEADER $key")
        example?.let { append(" $EXAMPLE $it") }
        append('\n')
        if (text.isNotEmpty()) append(text.trimEnd('\n')).append('\n')
    }

    private fun withoutBlankEnds(lines: List<String>, range: IntRange): IntRange {
        val first = range.firstOrNull { lines[it].isNotBlank() } ?: return IntRange.EMPTY
        val last = range.last { lines[it].isNotBlank() }
        return first..last
    }

    // Null, with a problem added, when the string is a broken plural.
    private fun readString(
        key: String,
        line: Int,
        lines: List<String>,
        body: IntRange,
        problems: MutableList<LocaleProblemType>,
    ): LocaleStringType? {
        val formLines = body.filter { lines[it].isNotBlank() }
        val matches = formLines.map { pluralForm.matchEntire(lines[it]) }
        if (formLines.isEmpty() || matches.any { it == null }) {
            return LocaleStringType.Text(body.joinToString("\n") { lines[it] })
        }
        val forms = linkedMapOf<PluralCategory, String>()
        for ((index, match) in formLines.zip(matches)) {
            val category = PluralCategory.valueOf(match!!.groupValues[1].uppercase())
            if (category in forms) {
                problems += LocaleProblemType.DuplicatePluralForm(index + 1, key, category)
                return null
            }
            forms[category] = match.groupValues[2]
        }
        if (PluralCategory.OTHER !in forms) {
            problems += LocaleProblemType.PluralWithoutOther(line, key)
            return null
        }
        return LocaleStringType.Plural(forms)
    }
}
