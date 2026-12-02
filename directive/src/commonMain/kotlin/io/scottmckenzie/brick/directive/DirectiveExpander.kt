package io.scottmckenzie.brick.directive

import io.scottmckenzie.brick.userlocale.LocaleFile


object DirectiveExpander {
    private val directive = Regex("<%([A-Za-z]+)((?:\\s+[A-Za-z_][A-Za-z0-9_]*=\"[^\"]*\")*)\\s*%>")
    private val directiveAttribute = Regex("([A-Za-z_][A-Za-z0-9_]*)=\"([^\"]*)\"")

    // Expands each page of [file]. A directive naming a page [file] lacks uses
    // [fallback]'s page, or is a problem when there's no [fallback].
    fun expand(file: LocaleFile, fallback: LocaleFile? = null): DirectiveExpansion {
        val expansion = Expansion(fallback?.pages.orEmpty() + file.pages)
        val pages = file.pages.keys.associateWith { expansion.render(it, emptyList()) }
        return DirectiveExpansion(pages, expansion.problems.toList())
    }

    private class Expansion(private val pages: Map<String, String>) {
        val problems = linkedSetOf<DirectiveProblemType>()

        // [expanding] holds the pages whose text includes [page], outermost first.
        fun render(page: String, expanding: List<String>): String =
            directive.replace(pages.getValue(page)) { match ->
                val attributes = directiveAttribute.findAll(match.groupValues[2]).associate { it.groupValues[1] to it.groupValues[2] }
                val path = attributes["path"]
                val found = Directive(page, match.value, attributes, expanding + page)
                when {
                    match.groupValues[1] != "RenderContent" && match.groupValues[1] != "RenderEach" ->
                        found.fail(DirectiveProblemType.UnknownDirective(page, match.value))
                    path == null -> found.fail(DirectiveProblemType.MissingPath(page, match.value))
                    match.groupValues[1] == "RenderContent" -> renderContent(found, path)
                    else -> renderEach(found, path)
                }
            }.trimEnd('\n', '\r')

        private fun renderContent(directive: Directive, path: String): String {
            if (path !in pages) return directive.fail(DirectiveProblemType.UnknownPage(directive.page, directive.text, path))
            if (path in directive.expanding) return directive.fail(DirectiveProblemType.Loop(directive.page, directive.text, path))
            var text = render(path, directive.expanding)
            for ((name, value) in directive.attributes) {
                if (name != "path") text = text.replace("%$name%", value)
            }
            return text
        }

        private fun renderEach(directive: Directive, path: String): String {
            val pattern = Regex(path.split('*').joinToString("[^/]*") { Regex.escape(it) })
            return pages.keys.filter { pattern.matches(it) }.sorted().joinToString("\n\n") { renderContent(directive, it) }
        }

        // The directive [text] written in [page]'s text.
        private inner class Directive(
            val page: String,
            val text: String,
            val attributes: Map<String, String>,
            val expanding: List<String>,
        ) {
            fun fail(problem: DirectiveProblemType): String {
                problems += problem
                return text
            }
        }
    }
}
