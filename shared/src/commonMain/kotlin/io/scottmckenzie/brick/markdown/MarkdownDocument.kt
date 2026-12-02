package io.scottmckenzie.brick.markdown

import io.scottmckenzie.brick.markdown.impl.MarkdownParser

// A markdown text read once into blocks.
internal class MarkdownDocument private constructor(
    val blocks: List<MarkdownBlockType>,
    val problems: List<MarkdownProblemType>,
) {

    // Every widget tag, in order, including those inside list items.
    val widgets: List<MarkdownWidgetTagType> = widgetsIn(blocks)

    private fun widgetsIn(blocks: List<MarkdownBlockType>): List<MarkdownWidgetTagType> = blocks.flatMap { block ->
        when (block) {
            is MarkdownBlockType.Widget -> listOf(block.widget)
            is MarkdownBlockType.ListBlock -> block.items.flatMap { widgetsIn(it.blocks) }
            else -> emptyList()
        }
    }

    companion object {


        // Supported: headings, paragraphs, nested bullet and numbered lists,
        // fenced code, HTML comments (skipped), widget tags on their own line,
        // *italic*, **bold**, `code`, [text](target) links, bare URLs, and
        // accent text between @% and %@, which must open and close within the
        // same paragraph, heading, or emphasis/link text. [widgets] holds the
        // reader for each widget tag name. Anything else, and any widget tag
        // with no reader or that its reader rejects, makes the smallest block
        // holding it a plain paragraph of its source and adds a problem.
        fun parse(markdown: String, widgets: Map<String, MarkdownWidgetReader> = emptyMap()): MarkdownDocument {
            val problems = mutableListOf<MarkdownProblemType>()
            val blocks = MarkdownParser.parse(markdown, widgets, problems)
            return MarkdownDocument(blocks, problems)
        }
    }
}
