package io.scottmckenzie.brick.contentgen

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageFolderTest {

    private val english = File("../shared/content/en")

    // [text] without the blank lines at its start and end, which a locale file drops.
    private fun withoutBlankEnds(text: String): String =
        text.lines().dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }.joinToString("\n")

    @Test
    fun `the joined english folder reads back as its own strings and pages`() {
        // A platform no file names, so no override applies.
        val file = LanguageFolder.read(LanguageFolder.join(english, "none"), "joined")
        val strings = LanguageFolder.read(english.resolve("strings.locale.md").readText(), "strings").strings
        val pages = english.walkTopDown()
            .filter { it.isFile && it.extension == "md" && !it.name.endsWith(".locale.md") }
            .map { it.relativeTo(english).invariantSeparatorsPath to withoutBlankEnds(it.readText()) }
            .filter { !LanguageFolder.isOverride(it.first) }
            .toMap()

        assertEquals("en", file.language)
        assertEquals(strings, file.strings)
        assertEquals(pages, file.pages)
    }

    @Test
    fun `a platform file replaces its page only on that platform`() {
        val temp = createTempDirectory().toFile()
        try {
            val dir = temp.resolve("en")
            dir.resolve("a").mkdirs()
            dir.resolve("a/short.md").writeText("base")
            dir.resolve("a/short.ios.md").writeText("ios")
            dir.resolve("a/short.web.md").writeText("web")

            fun pages(platform: String) = LanguageFolder.read(LanguageFolder.join(dir, platform), platform).pages

            assertEquals(mapOf("a/short.md" to "ios"), pages("ios"))
            assertEquals(mapOf("a/short.md" to "web"), pages("web"))
            assertEquals(mapOf("a/short.md" to "base"), pages("android"))
        } finally {
            temp.deleteRecursively()
        }
    }
}
