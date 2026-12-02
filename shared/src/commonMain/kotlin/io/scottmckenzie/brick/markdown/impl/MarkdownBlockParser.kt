package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownBlockType
import io.scottmckenzie.brick.markdown.MarkdownInlineType
import io.scottmckenzie.brick.markdown.MarkdownProblemType
import io.scottmckenzie.brick.markdown.MarkdownWidgetReader
import org.intellij.markdown.IElementType
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode

internal class MarkdownBlockParser(
    private val source: MarkdownSource,
    private val inline: MarkdownInlineParser,
    private val widgets: Map<String, MarkdownWidgetReader>,
    private val problems: MutableList<MarkdownProblemType>,
) {
    fun parse(nodes: List<ASTNode>): List<MarkdownBlockType> =
        nodes.mapNotNull { node ->
            try {
                parseBlock(node)
            } catch (e: IllegalStateException) {
                asWritten(MarkdownProblemType.Unsupported(source.textOf(node).trim(), e.message.orEmpty()))
            }
        }

    private fun parseBlock(node: ASTNode): MarkdownBlockType? {
        val level = headingLevels[node.type]
        return when {
            level != null -> MarkdownBlockType.Heading(level, parseHeadingText(node))
            node.type == MarkdownElementTypes.PARAGRAPH ->
                MarkdownBlockType.Paragraph(inline.parse(node.children))
            node.type == MarkdownElementTypes.UNORDERED_LIST ||
                node.type == MarkdownElementTypes.ORDERED_LIST ->
                MarkdownBlockType.ListBlock(parseListItems(node))
            node.type == MarkdownElementTypes.CODE_FENCE -> MarkdownBlockType.CodeBlock(parseCodeFence(node))
            node.type == MarkdownElementTypes.HTML_BLOCK -> parseHtmlBlock(node)
            node.type == MarkdownTokenTypes.EOL ||
                node.type == MarkdownTokenTypes.WHITE_SPACE -> null
            else -> source.unsupported(node)
        }
    }

    // Comments are skipped; any other HTML must be a widget tag.
    private fun parseHtmlBlock(block: ASTNode): MarkdownBlockType? {
        val html = source.textOf(block).trim()
        if (html.startsWith("<!--")) return null
        val tag = MarkdownWidgetTagParser.parse(html)
        val reader = widgets[tag.name] ?: return asWritten(MarkdownProblemType.UnknownWidget(html, tag.name))
        try {
            reader.read(tag)
        } catch (e: IllegalArgumentException) {
            return asWritten(MarkdownProblemType.BadWidget(html, e.message.orEmpty()))
        }
        return MarkdownBlockType.Widget(tag)
    }

    private fun asWritten(problem: MarkdownProblemType): MarkdownBlockType.Paragraph {
        problems += problem
        return MarkdownBlockType.Paragraph(listOf(MarkdownInlineType.Text(problem.text)))
    }

    // Lines are rebuilt from the content and line-break tokens rather than cut out
    // of the source, so the list indentation in front of each line is left out.
    private fun parseCodeFence(fence: ASTNode): String {
        val firstLine = fence.children.indexOfFirst { it.type == MarkdownTokenTypes.CODE_FENCE_CONTENT }
        if (firstLine == -1) return ""
        val lastLine = fence.children.indexOfLast { it.type == MarkdownTokenTypes.CODE_FENCE_CONTENT }
        return fence.children.subList(firstLine, lastLine + 1)
            .filter { it.type == MarkdownTokenTypes.CODE_FENCE_CONTENT || it.type == MarkdownTokenTypes.EOL }
            .joinToString("") { source.textOf(it) }
    }

    private fun parseHeadingText(heading: ASTNode): List<MarkdownInlineType> {
        val content = heading.children.firstOrNull {
            it.type == MarkdownTokenTypes.ATX_CONTENT || it.type == MarkdownTokenTypes.SETEXT_CONTENT
        } ?: return emptyList()
        val inner = content.children
            .dropWhile { it.type == MarkdownTokenTypes.WHITE_SPACE }
            .dropLastWhile { it.type == MarkdownTokenTypes.WHITE_SPACE }
        return inline.parse(inner)
    }

    private fun parseListItems(list: ASTNode): List<MarkdownBlockType.ListItem> =
        list.children
            .filter { it.type == MarkdownElementTypes.LIST_ITEM }
            .map { item ->
                val marker = item.children.first {
                    it.type == MarkdownTokenTypes.LIST_BULLET || it.type == MarkdownTokenTypes.LIST_NUMBER
                }
                MarkdownBlockType.ListItem(
                    marker = source.textOf(marker).trim(),
                    blocks = parse(item.children - marker),
                )
            }

    private companion object {
        val headingLevels: Map<IElementType, Int> = mapOf(
            MarkdownElementTypes.ATX_1 to 1,
            MarkdownElementTypes.ATX_2 to 2,
            MarkdownElementTypes.ATX_3 to 3,
            MarkdownElementTypes.ATX_4 to 4,
            MarkdownElementTypes.ATX_5 to 5,
            MarkdownElementTypes.ATX_6 to 6,
            MarkdownElementTypes.SETEXT_1 to 1,
            MarkdownElementTypes.SETEXT_2 to 2,
        )
    }
}
