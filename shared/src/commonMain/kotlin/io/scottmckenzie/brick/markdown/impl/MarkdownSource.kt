package io.scottmckenzie.brick.markdown.impl

import org.intellij.markdown.ast.ASTNode

// The markdown text a syntax tree was built from.
internal class MarkdownSource(private val text: String) {
    fun textOf(node: ASTNode): String = text.substring(node.startOffset, node.endOffset)

    fun slice(start: Int, end: Int): String = text.substring(start, end)

    fun unsupported(node: ASTNode): Nothing =
        error("unsupported markdown: ${node.type}")
}
