package io.scottmckenzie.brick.userlocale

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LocaleFormatTest {

    private fun read(text: String) = LocaleFormat.read(text)

    @Test
    fun `entries split into language, strings, and pages`() {
        val read = read("@@ language\nde\n\n@@ button_apply\nAnwenden\n\n@@ tutorial/intro.md\n# Hallo\n")
        assertEquals(
            LocaleFile(
                language = "de",
                strings = mapOf("button_apply" to LocaleStringType.Text("Anwenden")),
                pages = mapOf("tutorial/intro.md" to "# Hallo"),
            ),
            read.file,
        )
        assertEquals(emptyList(), read.problems)
    }

    @Test
    fun `lines before the first header are ignored`() {
        assertEquals(mapOf("a" to LocaleStringType.Text("x")), read("note\n\n@@ a\nx").file.strings)
    }

    @Test
    fun `no language entry leaves language null`() {
        assertNull(read("@@ a\nx").file.language)
    }

    @Test
    fun `blank lines at the ends are trimmed but indentation and inner blank lines are kept`() {
        assertEquals("    code\n\nend", read("@@ a.md\n\n\n    code\n\nend\n\n\n").file.pages["a.md"])
    }

    @Test
    fun `a string can span several lines`() {
        assertEquals(LocaleStringType.Text("1. one\n2. two"), read("@@ a\n1. one\n2. two").file.strings["a"])
    }

    @Test
    fun `windows line endings and a byte order mark are cleaned up`() {
        val read = read("\uFEFF@@ a\r\nx\r\ny\r\n")
        assertEquals(LocaleStringType.Text("x\ny"), read.file.strings["a"])
    }

    @Test
    fun `lines all starting with a plural category make a plural`() {
        val read = read("@@ rows\n@one %1\$s row\n@other %1\$s rows\n")
        assertEquals(
            LocaleStringType.Plural(mapOf(PluralCategory.ONE to "%1\$s row", PluralCategory.OTHER to "%1\$s rows")),
            read.file.strings["rows"],
        )
    }

    @Test
    fun `a plural form can be empty`() {
        val forms = (read("@@ rows\n@zero\n@other x").file.strings["rows"] as LocaleStringType.Plural).forms
        assertEquals("", forms[PluralCategory.ZERO])
    }

    @Test
    fun `a line that is not a plural form makes the whole string plain text`() {
        assertEquals(LocaleStringType.Text("@one x\nplain"), read("@@ a\n@one x\nplain").file.strings["a"])
    }

    @Test
    fun `pages are never plurals`() {
        assertEquals("@other x", read("@@ a.md\n@other x").file.pages["a.md"])
    }

    @Test
    fun `a plural without other is a problem and is left out`() {
        val read = read("@@ x\ny\n\n@@ rows\n@one row")
        assertEquals(listOf(LocaleProblemType.PluralWithoutOther(4, "rows")), read.problems)
        assertEquals(setOf("x"), read.file.strings.keys)
    }

    @Test
    fun `a repeated plural form is a problem and is left out`() {
        val read = read("@@ rows\n@other a\n@other b")
        assertEquals(listOf(LocaleProblemType.DuplicatePluralForm(3, "rows", PluralCategory.OTHER)), read.problems)
        assertEquals(emptyMap(), read.file.strings)
    }

    @Test
    fun `a repeated key is a problem and the first entry wins`() {
        val read = read("@@ a\nfirst\n@@ a\nsecond")
        assertEquals(listOf(LocaleProblemType.DuplicateKey(3, "a")), read.problems)
        assertEquals(LocaleStringType.Text("first"), read.file.strings["a"])
    }

    @Test
    fun `text after # on a header is an example, not part of the key`() {
        val read = read("@@ rows # 3 rows\n%1\$s rows")
        assertEquals(setOf("rows"), read.file.strings.keys)
        assertEquals(mapOf("rows" to "3 rows"), read.file.examples)
    }

    @Test
    fun `a repeated key's example is ignored`() {
        assertEquals(emptyMap(), read("@@ a\nx\n@@ a # y\nz").file.examples)
    }

    @Test
    fun `an empty key is a problem`() {
        assertEquals(listOf(LocaleProblemType.EmptyKey(1)), read("@@\nx").problems)
        assertEquals(listOf(LocaleProblemType.EmptyKey(1)), read("@@ # y\nx").problems)
    }

    @Test
    fun `written files read back the same`() {
        val file = LocaleFile(
            language = "en",
            strings = mapOf(
                "a" to LocaleStringType.Text("one\ntwo"),
                "rows" to LocaleStringType.Plural(mapOf(PluralCategory.ONE to "row", PluralCategory.OTHER to "")),
            ),
            pages = mapOf("p.md" to "# Title\n\n    code"),
            examples = mapOf("a" to "one two", "p.md" to "Title"),
        )
        val read = read(LocaleFormat.write(file))
        assertEquals(file, read.file)
        assertEquals(emptyList(), read.problems)
    }

    @Test
    fun `write puts a blank line between entries`() {
        val file = LocaleFile("en", mapOf("a" to LocaleStringType.Text("x")), mapOf("p.md" to "y\n"))
        assertEquals("@@ language\nen\n\n@@ a\nx\n\n@@ p.md\ny\n", LocaleFormat.write(file))
    }

    @Test
    fun `write puts an example after # on its header`() {
        val file = LocaleFile(null, mapOf("a" to LocaleStringType.Text("%1\$s x")), emptyMap(), mapOf("a" to "3 x"))
        assertEquals("@@ a # 3 x\n%1\$s x\n", LocaleFormat.write(file))
    }
}
