package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownBlockType
import io.scottmckenzie.brick.markdown.MarkdownInlineType
import io.scottmckenzie.brick.markdown.MarkdownInlineType.Accent
import io.scottmckenzie.brick.markdown.MarkdownInlineType.Bold
import io.scottmckenzie.brick.markdown.MarkdownInlineType.Code
import io.scottmckenzie.brick.markdown.MarkdownInlineType.Italic
import io.scottmckenzie.brick.markdown.MarkdownInlineType.Link
import io.scottmckenzie.brick.markdown.MarkdownInlineType.Text
import io.scottmckenzie.brick.markdown.MarkdownWidgetReader
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownParserTest {

    private fun parse(markdown: String) = MarkdownParser.parse(
        markdown,
        mapOf(
            "Test" to MarkdownWidgetReader {},
            "Bad" to MarkdownWidgetReader { throw IllegalArgumentException("bad") },
        ),
    )

    private fun paragraph(vararg pieces: MarkdownInlineType) = MarkdownBlockType.Paragraph(pieces.toList())

    private fun paragraph(text: String) = paragraph(Text(text))

    @Test
    fun paragraphKeepsPunctuation() {
        assertEquals(
            listOf(paragraph("""Where's "k" (a-z): here!""")),
            parse("""Where's "k" (a-z): here!"""),
        )
    }

    @Test
    fun dollarSignIsPlainText() {
        assertEquals(listOf(paragraph("Run \$Insert now")), parse("Run \$Insert now"))
    }

    @Test
    fun lineBreakInsideParagraphBecomesSpace() {
        assertEquals(listOf(paragraph("one two")), parse("one\ntwo"))
    }

    @Test
    fun blankLineSplitsParagraphs() {
        assertEquals(listOf(paragraph("one"), paragraph("two")), parse("one\n\ntwo"))
    }

    @Test
    fun italicAndBoldDropTheirDelimiters() {
        assertEquals(
            listOf(paragraph(Text("a "), Italic(listOf(Text("b"))), Text(" "), Bold(listOf(Text("c"))))),
            parse("a *b* __c__"),
        )
    }

    @Test
    fun codeSpanDropsBackticks() {
        assertEquals(listOf(paragraph(Text("a "), Code("hi"), Text(" b"))), parse("a `hi` b"))
    }

    @Test
    fun codeSpanKeepsMarkdownSyntaxAsLiteralText() {
        assertEquals(listOf(paragraph(Code("a *b* `c"))), parse("``a *b* `c``"))
    }

    @Test
    fun codeSpanInsideBoldAndHeading() {
        assertEquals(listOf(paragraph(Bold(listOf(Code("x"))))), parse("**`x`**"))
        assertEquals(
            listOf(MarkdownBlockType.Heading(1, listOf(Text("Use "), Code("x")))),
            parse("# Use `x`"),
        )
    }

    @Test
    fun linkKeepsTargetOverLabelText() {
        assertEquals(
            listOf(paragraph(Text("See the "), Link("az-walkthrough", listOf(Text("next step"))), Text("."))),
            parse("See the [next step](az-walkthrough)."),
        )
    }

    @Test
    fun linkLabelCanBeStyled() {
        assertEquals(
            listOf(paragraph(Link("x", listOf(Text("a "), Italic(listOf(Text("b"))))))),
            parse("[a *b*](x)"),
        )
    }

    @Test
    fun httpsLinkKeepsFullUrlAsTarget() {
        val url = "https://example.com/a/b?c=d#e"
        assertEquals(
            listOf(paragraph(Text("Go to "), Link(url, listOf(Text("the docs"))), Text("."))),
            parse("Go to [the docs]($url)."),
        )
    }

    @Test
    fun httpsUrlCanBeItsOwnLabel() {
        val url = "https://example.com/a"
        assertEquals(listOf(paragraph(Link(url, listOf(Text(url))))), parse("[$url]($url)"))
    }

    @Test
    fun bareHttpsUrlLinksToItself() {
        val url = "https://example.com/a"
        assertEquals(
            listOf(paragraph(Text("See "), Link(url, listOf(Text(url))), Text(" for more."))),
            parse("See $url for more."),
        )
    }

    @Test
    fun accentDropsItsDelimiters() {
        assertEquals(
            listOf(paragraph(Text("a "), Accent(listOf(Text("b c"))), Text(" d"))),
            parse("a @%b c%@ d"),
        )
    }

    @Test
    fun accentCanContainBoldAndCode() {
        assertEquals(
            listOf(paragraph(Accent(listOf(Text("some "), Bold(listOf(Text("text"))), Text(" "), Code("x"))))),
            parse("@%some **text** `x`%@"),
        )
    }

    @Test
    fun accentWorksInHeadingAndLinkLabel() {
        assertEquals(
            listOf(MarkdownBlockType.Heading(1, listOf(Text("Use "), Accent(listOf(Text("x")))))),
            parse("# Use @%x%@"),
        )
        assertEquals(
            listOf(paragraph(Link("x", listOf(Accent(listOf(Text("a"))))))),
            parse("[@%a%@](x)"),
        )
    }

    @Test
    fun accentDelimitersInsideCodeSpanAreLiteral() {
        assertEquals(listOf(paragraph(Code("@%a%@"))), parse("`@%a%@`"))
    }

    @Test
    fun unbalancedAccentIsShownAsWritten() {
        for (markdown in listOf("a @%b", "a b%@", "@%a @%b%@%@", "**@%a**%@")) {
            assertEquals(listOf(paragraph(markdown)), parse(markdown))
        }
    }

    @Test
    fun headingLevelsAndTrimmedText() {
        assertEquals(
            listOf(
                MarkdownBlockType.Heading(1, listOf(Text("One"))),
                MarkdownBlockType.Heading(3, listOf(Text("Three"))),
                MarkdownBlockType.Heading(2, listOf(Text("Setext"))),
            ),
            parse("# One\n### Three  \n\nSetext\n---"),
        )
    }

    @Test
    fun headingWithoutTextIsEmpty() {
        assertEquals(listOf(MarkdownBlockType.Heading(3, emptyList())), parse("###"))
    }

    @Test
    fun linkWithoutTargetHasEmptyTarget() {
        assertEquals(listOf(paragraph(Link("", listOf(Text("a"))))), parse("[a]()"))
        assertEquals(listOf(paragraph(Link("", emptyList()))), parse("[]()"))
    }

    @Test
    fun bulletList() {
        assertEquals(
            listOf(
                MarkdownBlockType.ListBlock(
                    listOf(
                        MarkdownBlockType.ListItem("-", listOf(paragraph("line 1"))),
                        MarkdownBlockType.ListItem("-", listOf(paragraph("line 2"))),
                    ),
                ),
            ),
            parse("- line 1\n- line 2"),
        )
    }

    @Test
    fun orderedListKeepsNumbers() {
        val list = parse("1. a\n2. b").single() as MarkdownBlockType.ListBlock
        assertEquals(listOf("1.", "2."), list.items.map { it.marker })
    }

    @Test
    fun nestedList() {
        assertEquals(
            listOf(
                MarkdownBlockType.ListBlock(
                    listOf(
                        MarkdownBlockType.ListItem(
                            "-",
                            listOf(
                                paragraph("outer"),
                                MarkdownBlockType.ListBlock(
                                    listOf(MarkdownBlockType.ListItem("-", listOf(paragraph("inner")))),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            parse("- outer\n  - inner"),
        )
    }

    @Test
    fun widgetTagOnItsOwnLine() {
        assertEquals(
            listOf(paragraph("before"), MarkdownBlockType.Widget(MarkdownWidgetTagType("Test")), paragraph("after")),
            parse("before\n\n<Test/>\n\nafter"),
        )
    }

    @Test
    fun widgetTagKeepsValuesAndFlags() {
        assertEquals(
            listOf(MarkdownBlockType.Widget(MarkdownWidgetTagType("Test", mapOf("a" to "1", "b" to ""), setOf("still")))),
            parse("""<Test a="1" b="" still/>"""),
        )
    }

    @Test
    fun widgetTagWithRepeatedAttributeIsShownAsWritten() {
        assertEquals(listOf(paragraph("""<Test a="1" a="2"/>""")), parse("""<Test a="1" a="2"/>"""))
        assertEquals(listOf(paragraph("""<Test a a="2"/>""")), parse("""<Test a a="2"/>"""))
    }

    @Test
    fun widgetTagWithUnquotedValueIsShownAsWritten() {
        assertEquals(listOf(paragraph("<Test a=1/>")), parse("<Test a=1/>"))
    }

    @Test
    fun unknownOrRejectedWidgetTagIsShownAsWritten() {
        assertEquals(listOf(paragraph("<Unknown/>")), parse("<Unknown/>"))
        assertEquals(listOf(paragraph("<Bad/>")), parse("<Bad/>"))
    }

    @Test
    fun commentIsSkipped() {
        assertEquals(
            listOf(paragraph("before"), paragraph("after")),
            parse("before\n\n<!--\n- a note\n-->\n\nafter"),
        )
    }

    @Test
    fun widgetTagInsideParagraphIsShownAsWritten() {
        assertEquals(listOf(paragraph("before\n<Test/>")), parse("before\n<Test/>"))
    }

    @Test
    fun codeFenceKeepsLinesAndMarkdownSyntaxAsLiteralText() {
        assertEquals(
            listOf(MarkdownBlockType.CodeBlock("a *b*\n\n  # c")),
            parse("```\na *b*\n\n  # c\n```"),
        )
    }

    @Test
    fun codeFenceDropsLanguage() {
        assertEquals(listOf(MarkdownBlockType.CodeBlock("x = 1")), parse("```kotlin\nx = 1\n```"))
    }

    @Test
    fun emptyCodeFenceIsEmptyCode() {
        assertEquals(listOf(MarkdownBlockType.CodeBlock("")), parse("```\n```"))
    }

    @Test
    fun codeFenceBetweenParagraphsKeepsOrder() {
        assertEquals(
            listOf(paragraph("before"), MarkdownBlockType.CodeBlock("code"), paragraph("after")),
            parse("before\n\n```\ncode\n```\n\nafter"),
        )
    }

    @Test
    fun codeFenceInsideListItemDropsListIndent() {
        val list = parse("- item\n\n  ```\n  one\n  two\n  ```").single() as MarkdownBlockType.ListBlock
        assertEquals(
            listOf(paragraph("item"), MarkdownBlockType.CodeBlock("one\ntwo")),
            list.items.single().blocks,
        )
    }

    @Test
    fun codeFenceInsideListItemKeepsIndentBeyondTheList() {
        val list = parse("- item\n\n  ```\n      deep\n  two\n  ```").single() as MarkdownBlockType.ListBlock
        assertEquals(MarkdownBlockType.CodeBlock("    deep\ntwo"), list.items.single().blocks.last())
    }

    @Test
    fun unsupportedSyntaxIsShownAsWritten() {
        assertEquals(listOf(paragraph("~~struck~~")), parse("~~struck~~"))
        assertEquals(listOf(paragraph("code block")), parse("    code block"))
    }

    @Test
    fun onlyTheSmallestBlockHoldingAProblemIsShownAsWritten() {
        assertEquals(
            listOf(
                paragraph("before"),
                MarkdownBlockType.ListBlock(
                    listOf(
                        MarkdownBlockType.ListItem("-", listOf(paragraph(Italic(listOf(Text("a")))))),
                        MarkdownBlockType.ListItem("-", listOf(paragraph("~~b~~"))),
                    ),
                ),
            ),
            parse("before\n\n- *a*\n- ~~b~~"),
        )
    }
}
