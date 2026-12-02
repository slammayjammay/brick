package io.scottmckenzie.brick.contentgen

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class ContentWriterTest {

    @Test
    fun `folders become nested objects and files become string resources`() {
        val source = ContentWriter.write(setOf("tutorial/intro.md"))
        assertContains(source, "    object `tutorial` {\n        val `intro` = DisplayText.Resource(\"content_tutorial_intro\")\n    }\n")
    }

    @Test
    fun `hyphens and underscores in names become camel case`() {
        val source = ContentWriter.write(setOf("find-char/tutorial_reference.md"))
        assertContains(source, "object `findChar`")
        assertContains(source, "val `tutorialReference`")
    }

    @Test
    fun `path with uppercase letters is rejected`() {
        assertFailsWith<IllegalArgumentException> { ContentWriter.write(setOf("Page.md")) }
    }

    @Test
    fun `two files with the same camel case name are rejected`() {
        assertFailsWith<IllegalArgumentException> {
            ContentWriter.write(setOf("a-b.md", "a_b.md"))
        }
    }

    @Test
    fun `two files with the same key are rejected`() {
        assertFailsWith<IllegalArgumentException> {
            ContentWriter.write(setOf("a/b.md", "a_b.md"))
        }
    }

    @Test
    fun `a file and a folder with the same name are rejected`() {
        assertFailsWith<IllegalArgumentException> {
            ContentWriter.write(setOf("a.md", "a/b.md"))
        }
    }
}
