package io.scottmckenzie.brick.markdown.impl

import io.scottmckenzie.brick.markdown.MarkdownBlockType
import io.scottmckenzie.brick.markdown.MarkdownProblemType
import io.scottmckenzie.brick.markdown.MarkdownWidgetReader
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.parser.MarkdownParser as TreeParser

internal object MarkdownParser {
    // Each problem found is added to [problems].
    fun parse(
        markdown: String,
        widgets: Map<String, MarkdownWidgetReader> = emptyMap(),
        problems: MutableList<MarkdownProblemType> = mutableListOf(),
    ): List<MarkdownBlockType> {
        // Typed as CharSequence to pick the non-deprecated overload.
        val text: CharSequence = markdown
        val tree = TreeParser(GFMFlavourDescriptor(), cancellationToken = CancellationToken.NonCancellable)
            .buildMarkdownTreeFromString(text)
        val source = MarkdownSource(markdown)
        return MarkdownBlockParser(source, MarkdownInlineParser(source), widgets, problems).parse(tree.children)
    }
}
