package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownInlineType
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMTokenTypes

internal class MarkdownInlineParser(private val source: MarkdownSource) {

    // @% must be closed by a %@ within [nodes], so an accent never crosses
    // paragraph, heading, or emphasis/link text.
    fun parse(nodes: List<ASTNode>, inLink: Boolean = false): List<MarkdownInlineType> {
        val outside = Pieces()
        var accent: Pieces? = null
        // Plain text is gathered first so a delimiter split across tokens is still found.
        val plain = StringBuilder()

        fun flushPlain() {
            var from = 0
            for (delimiter in accentDelimiter.findAll(plain)) {
                (accent ?: outside).addText(plain.substring(from, delimiter.range.first))
                from = delimiter.range.last + 1
                if (delimiter.value == "@%") {
                    check(accent == null) { "nested @% in markdown: $plain" }
                    accent = Pieces()
                } else {
                    val open = checkNotNull(accent) { "%@ without @% in markdown: $plain" }
                    outside.add(MarkdownInlineType.Accent(open.items))
                    accent = null
                }
            }
            (accent ?: outside).addText(plain.substring(from))
            plain.clear()
        }

        for (node in nodes) {
            if (node.type in plainTextTokens) {
                plain.append(source.textOf(node))
                continue
            }
            flushPlain()
            val pieces = accent ?: outside
            when (node.type) {
                // A single line break inside a paragraph joins the lines.
                MarkdownTokenTypes.EOL -> pieces.addText(" ")
                MarkdownTokenTypes.HARD_LINE_BREAK -> pieces.addText("\n")
                // The * or _ delimiters around italic and bold text.
                MarkdownTokenTypes.EMPH -> Unit
                MarkdownElementTypes.EMPH -> pieces.add(MarkdownInlineType.Italic(parse(node.children, inLink)))
                MarkdownElementTypes.STRONG -> pieces.add(MarkdownInlineType.Bold(parse(node.children, inLink)))
                MarkdownElementTypes.CODE_SPAN -> pieces.add(parseCodeSpan(node))
                MarkdownElementTypes.INLINE_LINK -> pieces.add(parseLink(node))
                // A bare URL links to itself, unless it is already inside a link label.
                GFMTokenTypes.GFM_AUTOLINK -> {
                    val url = source.textOf(node)
                    if (inLink) {
                        pieces.addText(url)
                    } else {
                        pieces.add(MarkdownInlineType.Link(url, listOf(MarkdownInlineType.Text(url))))
                    }
                }
                else -> source.unsupported(node)
            }
        }
        flushPlain()
        check(accent == null) { "@% without %@ in markdown" }
        return outside.items
    }

    // The code is taken straight from the source between the backtick fences, so
    // nothing inside it is treated as markdown.
    private fun parseCodeSpan(span: ASTNode): MarkdownInlineType.Code {
        val code = source.slice(span.children.first().endOffset, span.children.last().startOffset)
        return MarkdownInlineType.Code(code.replace('\n', ' '))
    }

    private fun parseLink(link: ASTNode): MarkdownInlineType.Link {
        val label = link.children.first { it.type == MarkdownElementTypes.LINK_TEXT }
        val target = link.children.firstOrNull { it.type == MarkdownElementTypes.LINK_DESTINATION }
        // Drop the [ and ] around the label text.
        return MarkdownInlineType.Link(
            target = target?.let(source::textOf).orEmpty(),
            children = parse(label.children.drop(1).dropLast(1), inLink = true),
        )
    }

    // Collects pieces in order, joining neighbouring text.
    private class Pieces {
        val items = mutableListOf<MarkdownInlineType>()

        fun add(piece: MarkdownInlineType) {
            items += piece
        }

        fun addText(text: String) {
            if (text.isEmpty()) return
            val last = items.lastOrNull()
            if (last is MarkdownInlineType.Text) {
                items[items.lastIndex] = MarkdownInlineType.Text(last.text + text)
            } else {
                items += MarkdownInlineType.Text(text)
            }
        }
    }

    private companion object {
        val accentDelimiter = Regex("@%|%@")

        // Leaves whose source text is shown as-is.
        val plainTextTokens: Set<IElementType> = setOf(
            MarkdownTokenTypes.TEXT,
            MarkdownTokenTypes.WHITE_SPACE,
            MarkdownTokenTypes.SINGLE_QUOTE,
            MarkdownTokenTypes.DOUBLE_QUOTE,
            MarkdownTokenTypes.LPAREN,
            MarkdownTokenTypes.RPAREN,
            MarkdownTokenTypes.LBRACKET,
            MarkdownTokenTypes.RBRACKET,
            MarkdownTokenTypes.LT,
            MarkdownTokenTypes.GT,
            MarkdownTokenTypes.COLON,
            MarkdownTokenTypes.EXCLAMATION_MARK,
            GFMTokenTypes.DOLLAR,
        )
    }
}
