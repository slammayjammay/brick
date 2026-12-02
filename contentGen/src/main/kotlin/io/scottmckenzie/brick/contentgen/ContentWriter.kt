package io.scottmckenzie.brick.contentgen

import io.scottmckenzie.brick.userlocale.PageKey

internal object ContentWriter {
    private class Node {
        val children = sortedMapOf<String, Node>()
        var path: String? = null
    }

    fun write(paths: Set<String>): String {
        val tree = Node()
        for (path in paths.sorted()) {
            require(Regex("([a-z0-9_-]+/)*[a-z0-9_-]+\\.md").matches(path)) {
                "markdown file path must be lowercase letters, digits, underscores, and hyphens: $path"
            }
            var node = tree
            for (segment in path.removeSuffix(".md").split('/')) {
                val name = toCamelCase(segment)
                node = node.children.getOrPut(name) { Node() }
            }
            require(node.path == null && node.children.isEmpty()) {
                "markdown path maps to the same name as another file or folder: $path"
            }
            node.path = path
        }
        checkNoFileAndFolderShareName(tree, "")
        for ((key, keyPaths) in paths.groupBy(PageKey::of)) {
            require(keyPaths.size == 1) { "markdown paths map to the same string resource $key: ${keyPaths.sorted()}" }
        }
        return buildString {
            append("package io.scottmckenzie.brick.localization\n\n")
            append("internal object Content {\n")
            appendChildren(tree, 1)
            append("}\n")
        }
    }

    private fun checkNoFileAndFolderShareName(node: Node, parentPath: String) {
        for ((name, child) in node.children) {
            val path = "$parentPath/$name"
            require(child.path == null || child.children.isEmpty()) {
                "markdown file and folder map to the same name: $path"
            }
            checkNoFileAndFolderShareName(child, path)
        }
    }

    // Every name is backticked so a folder named after a Kotlin keyword still compiles.
    private fun StringBuilder.appendChildren(node: Node, depth: Int) {
        val indent = "    ".repeat(depth)
        for ((name, child) in node.children) {
            val path = child.path
            if (path != null) {
                append("${indent}val `$name` = DisplayText.Resource(\"${PageKey.of(path)}\")\n")
            } else {
                append("${indent}object `$name` {\n")
                appendChildren(child, depth + 1)
                append("$indent}\n")
            }
        }
    }

    private fun toCamelCase(segment: String): String =
        segment.split('_', '-').mapIndexed { i, part -> if (i == 0) part else part.replaceFirstChar { it.uppercase() } }.joinToString("")
}
