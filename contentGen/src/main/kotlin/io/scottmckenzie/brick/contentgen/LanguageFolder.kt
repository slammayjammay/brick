package io.scottmckenzie.brick.contentgen

import io.scottmckenzie.brick.userlocale.LocaleFile
import io.scottmckenzie.brick.userlocale.LocaleFormat
import java.io.File

// A language's folder of content: strings.locale.md for its strings and every
// other markdown file as a page. A page file named with a platform, e.g.
// short.ios.md, replaces short.md on that platform.
internal object LanguageFolder {
    private const val STRINGS_FILE = "strings.locale.md"

    // The language in [dir] for [platform] joined into one locale file, the
    // same shape as a user's translation.
    fun join(dir: File, platform: String): String {
        val stringsFile = dir.resolve(STRINGS_FILE)
        val strings = if (stringsFile.exists()) read(stringsFile.readText(), stringsFile.path) else null
        require(strings == null || strings.pages.isEmpty()) { "$stringsFile must hold only strings" }
        val files = dir.walkTopDown()
            .filter { it.isFile && it.extension == "md" && !it.name.endsWith(".locale.md") }
            .associate { it.relativeTo(dir).invariantSeparatorsPath to it.readText() }
        val pages = files.filterKeys { !isOverride(it) }.toSortedMap()
        val suffix = ".$platform.md"
        for ((path, text) in files) {
            val base = path.removeSuffix(suffix) + ".md"
            if (path.endsWith(suffix) && base in pages) pages[base] = text
        }
        return LocaleFormat.write(LocaleFile(dir.name, strings?.strings.orEmpty(), pages, strings?.examples.orEmpty()))
    }

    // Whether the file at [path] overrides a page on a platform.
    fun isOverride(path: String): Boolean = '.' in path.substringAfterLast('/').removeSuffix(".md")

    // Fails, naming [source], when [text] has problems.
    fun read(text: String, source: String): LocaleFile {
        val read = LocaleFormat.read(text)
        require(read.problems.isEmpty()) { "$source has problems: ${read.problems}" }
        return read.file
    }
}
