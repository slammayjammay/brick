package io.scottmckenzie.brick.directive

import io.scottmckenzie.brick.userlocale.LocaleFile
import kotlin.test.Test
import kotlin.test.assertEquals

class DirectiveExpanderTest {

    private fun pages(vararg pages: Pair<String, String>) = LocaleFile(null, emptyMap(), mapOf(*pages))

    private fun expansion(vararg pages: Pair<String, String>) = DirectiveExpander.expand(pages(*pages), pages())

    private fun expand(vararg pages: Pair<String, String>) = expansion(*pages).pages

    @Test
    fun `text without directives only loses trailing newlines`() {
        assertEquals("a\n\nb", expand("page.md" to "a\n\nb\n\n")["page.md"])
    }

    @Test
    fun `RenderContent inserts the file text`() {
        val result = expand(
            "page.md" to "before\n\n<%RenderContent path=\"part.md\"%>\n\nafter\n",
            "part.md" to "inserted\n",
        )
        assertEquals("before\n\ninserted\n\nafter", result["page.md"])
    }

    @Test
    fun `RenderContent attributes other than path replace keywords`() {
        val result = expand(
            "page.md" to "<%RenderContent path=\"part.md\" LEVEL=\"##\" NAME=\"x\"%>",
            "part.md" to "%LEVEL% %NAME% and %LEVEL%",
        )
        assertEquals("## x and ##", result["page.md"])
    }

    @Test
    fun `keywords are left alone in the file itself`() {
        assertEquals("%LEVEL% title", expand("part.md" to "%LEVEL% title")["part.md"])
    }

    @Test
    fun `RenderContent expands directives inside the included file`() {
        val result = expand(
            "page.md" to "<%RenderContent path=\"a.md\"%>",
            "a.md" to "a then <%RenderContent path=\"b.md\"%>",
            "b.md" to "b",
        )
        assertEquals("a then b", result["page.md"])
    }

    @Test
    fun `keywords also reach text from nested includes`() {
        val result = expand(
            "page.md" to "<%RenderContent path=\"a.md\" LEVEL=\"##\"%>",
            "a.md" to "<%RenderContent path=\"b.md\"%>",
            "b.md" to "%LEVEL% b",
        )
        assertEquals("## b", result["page.md"])
    }

    @Test
    fun `dollar signs and backslashes in text survive`() {
        val result = expand(
            "page.md" to "<%RenderContent path=\"part.md\" VALUE=\"\$1\"%>",
            "part.md" to "\$Insert \\n %VALUE%",
        )
        assertEquals("\$Insert \\n \$1", result["page.md"])
    }

    @Test
    fun `unknown directive is left as written`() {
        assertEquals("<%Nope a=\"b\"%>", expand("page.md" to "<%Nope a=\"b\"%>")["page.md"])
    }

    @Test
    fun `RenderEach joins matching files in path order with a blank line`() {
        val result = expand(
            "page.md" to "<%RenderEach path=\"parts/*/item.md\"%>",
            "parts/b/item.md" to "B\n",
            "parts/a/item.md" to "A\n",
            "parts/c/other.md" to "C",
        )
        assertEquals("A\n\nB", result["page.md"])
    }

    @Test
    fun `RenderEach star does not cross folders`() {
        val result = expand(
            "page.md" to "<%RenderEach path=\"parts/*.md\"%>",
            "parts/a.md" to "A",
            "parts/deep/b.md" to "B",
        )
        assertEquals("A", result["page.md"])
    }

    @Test
    fun `RenderEach passes attributes to every match`() {
        val result = expand(
            "page.md" to "<%RenderEach path=\"parts/*.md\" LEVEL=\"###\"%>",
            "parts/a.md" to "%LEVEL% a",
            "parts/b.md" to "%LEVEL% b",
        )
        assertEquals("### a\n\n### b", result["page.md"])
    }

    @Test
    fun `RenderEach expands directives inside each match`() {
        val result = expand(
            "page.md" to "<%RenderEach path=\"parts/*/item.md\"%>",
            "parts/a/item.md" to "<%RenderContent path=\"parts/a/short.md\"%>",
            "parts/a/short.md" to "short a",
        )
        assertEquals("short a", result["page.md"])
    }

    @Test
    fun `a page the file lacks comes from the fallback`() {
        val result = DirectiveExpander.expand(
            pages("page.md" to "<%RenderContent path=\"part.md\"%>"),
            pages("part.md" to "from fallback", "page.md" to "unused"),
        )
        assertEquals(mapOf("page.md" to "from fallback"), result.pages)
    }

    @Test
    fun `the file's page wins over the fallback's`() {
        val result = DirectiveExpander.expand(
            pages("page.md" to "<%RenderContent path=\"part.md\"%>", "part.md" to "own"),
            pages("part.md" to "fallback"),
        )
        assertEquals("own", result.pages["page.md"])
    }

    @Test
    fun `RenderEach matches pages from the file and the fallback`() {
        val result = DirectiveExpander.expand(
            pages("page.md" to "<%RenderEach path=\"parts/*.md\"%>", "parts/b.md" to "B"),
            pages("parts/a.md" to "A"),
        )
        assertEquals("A\n\nB", result.pages["page.md"])
    }

    @Test
    fun `no problems when everything expands`() {
        assertEquals(emptyList(), expansion("page.md" to "<%RenderContent path=\"a.md\"%>", "a.md" to "a").problems)
    }

    @Test
    fun `an unknown directive is a problem`() {
        assertEquals(
            listOf(DirectiveProblemType.UnknownDirective("page.md", "<%Nope%>")),
            expansion("page.md" to "<%Nope%>").problems,
        )
    }

    @Test
    fun `a directive without a path is a problem and is left as written`() {
        val result = expansion("page.md" to "x <%RenderContent LEVEL=\"#\"%>")
        assertEquals("x <%RenderContent LEVEL=\"#\"%>", result.pages["page.md"])
        assertEquals(listOf(DirectiveProblemType.MissingPath("page.md", "<%RenderContent LEVEL=\"#\"%>")), result.problems)
    }

    @Test
    fun `a path no page has is a problem and is left as written`() {
        val result = expansion("page.md" to "<%RenderContent path=\"gone.md\"%>")
        assertEquals("<%RenderContent path=\"gone.md\"%>", result.pages["page.md"])
        assertEquals(
            listOf(DirectiveProblemType.UnknownPage("page.md", "<%RenderContent path=\"gone.md\"%>", "gone.md")),
            result.problems,
        )
    }

    @Test
    fun `a page including itself is a loop problem`() {
        val result = expansion(
            "a.md" to "a <%RenderContent path=\"b.md\"%>",
            "b.md" to "b <%RenderContent path=\"a.md\"%>",
        )
        assertEquals("a b <%RenderContent path=\"a.md\"%>", result.pages["a.md"])
        assertEquals(
            setOf(
                DirectiveProblemType.Loop("b.md", "<%RenderContent path=\"a.md\"%>", "a.md"),
                DirectiveProblemType.Loop("a.md", "<%RenderContent path=\"b.md\"%>", "b.md"),
            ),
            result.problems.toSet(),
        )
    }

    @Test
    fun `a problem in a page included many times is reported once`() {
        val result = expansion(
            "page.md" to "<%RenderContent path=\"a.md\"%> <%RenderContent path=\"a.md\"%>",
            "a.md" to "<%Nope%>",
        )
        assertEquals(listOf(DirectiveProblemType.UnknownDirective("a.md", "<%Nope%>")), result.problems)
    }
}
