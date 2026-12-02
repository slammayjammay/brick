package io.scottmckenzie.brick.contentgen

import io.scottmckenzie.brick.userlocale.LocaleStringType
import io.scottmckenzie.brick.userlocale.PluralCategory
import kotlin.test.Test
import kotlin.test.assertContains

class StringsWriterTest {

    private fun write(vararg texts: Pair<String, String>) =
        StringsWriter.write(texts.associate { (key, text) -> key to LocaleStringType.Text(text) })

    @Test
    fun `each text becomes a string under its key`() {
        val xml = write("content_a" to "hi")
        assertContains(xml, "<resources>\n    <string name=\"content_a\">hi</string>\n</resources>\n")
    }

    @Test
    fun `xml characters and backslashes are escaped`() {
        val xml = write("content_a" to "<Widget/> & \\n")
        assertContains(xml, ">&lt;Widget/&gt; &amp; \\\\n<")
    }

    @Test
    fun `quotes and newlines are kept as is`() {
        val xml = write("content_a" to "it's \"x\"\n\ny")
        assertContains(xml, ">it's \"x\"\n\ny<")
    }

    @Test
    fun `each plural form becomes an item under its category`() {
        val xml = StringsWriter.write(
            mapOf("rows" to LocaleStringType.Plural(mapOf(PluralCategory.ONE to "row", PluralCategory.OTHER to "<rows>"))),
        )
        assertContains(
            xml,
            "    <plurals name=\"rows\">\n" +
                "        <item quantity=\"one\">row</item>\n" +
                "        <item quantity=\"other\">&lt;rows&gt;</item>\n" +
                "    </plurals>\n",
        )
    }
}
