package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.localization.flat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ConfigTomlSyntaxTest {

    private fun assertFails(toml: String): String {
        val result = ConfigToml.parse(toml)
        assertIs<ConfigParseResultType.Failed>(result, "parsed: $result")
        val message = result.message.flat()
        assertTrue(message.isNotBlank(), "message was blank")
        return message
    }

    // --- text that is not TOML ---

    @Test fun `a table header with no closing bracket fails`() {
        assertFails("[layouts.az.cells.r0c0\ncenter = \"a\"")
    }

    @Test fun `a string with no closing quote fails`() {
        assertFails("[layouts.az.cells.r0c0]\ncenter = \"a")
    }

    @Test fun `a value with no quotes fails`() {
        assertFails("[layouts.az.cells.r0c0]\ncenter = abc")
    }

    @Test fun `a key with no equals sign fails`() {
        assertFails("[layouts.az.cells.r0c0]\ncenter \"a\"")
    }

    @Test fun `an array with no closing bracket fails`() {
        assertFails("[layouts.az.cells.r0c0]\ncenter = [\"a\", ")
    }

    @Test fun `a key with no value fails naming the path`() {
        val message = assertFails("[layouts.az.cells.r0c0]\ncenter =")
        assertTrue(message.contains("(layouts.az.cells.r0c0.center"), "message was: $message")
    }

    @Test fun `a key with only a comment after the equals sign fails`() {
        assertFails("[layouts.az.cells.r0c0]\ncenter = # nothing")
    }

    @Test fun `a null value fails`() {
        assertFails("[layouts.az.cells.r0c0]\ncenter = null")
    }

    @Test fun `the text null in quotes is still text`() {
        val cell = parseOrThrow("[layouts.az.cells.r0c0]\ncenter = \"null\"").layoutsByName["az"]!!.cells[0][0]
        assertEquals(
            PartialKeybindingType("null", ImeCommandType.Insert("null")),
            cell.gestures[emptyList()],
        )
    }

    @Test fun `plain garbage fails`() {
        assertFails("%%%")
    }

    @Test fun `a syntax error far down the file still fails the whole parse`() {
        assertFails(
            """
            [layouts.az.cells.r0c0]
            center = "a"
            [layouts.az.cells.r0c1]
            center = "b"
            [layouts.az.cells.r0c2
            center = "c"
            """,
        )
    }

    // --- valid TOML the config does not accept ---

    @Test fun `an array of tables fails naming the path`() {
        val message = assertFails("[[layouts.az]]\nx = 1")
        assertTrue(message.contains("(layouts.az"), "message was: $message")
    }

    @Test fun `a date value fails naming the path`() {
        val message = assertFails("[global.layouts_config]\nx = 1979-05-27")
        assertTrue(message.contains("(global.layouts_config.x"), "message was: $message")
    }

    @Test fun `a top level value fails`() {
        assertFails("layouts = 3")
    }

    @Test fun `a layout that is a value instead of a table fails naming the path`() {
        val message = assertFails("[layouts]\naz = 3")
        assertTrue(message.contains("(layouts.az"), "message was: $message")
    }

    @Test fun `an array holding an array of text fails naming the item`() {
        val message = assertFails("[layouts.az.cells.r0c0]\ncenter = [[\"a\"]]")
        assertTrue(message.contains("(layouts.az.cells.r0c0.center[0]"), "message was: $message")
    }

    @Test fun `an array mixing text and a number fails naming the item`() {
        val message = assertFails("[layouts.az.cells.r0c0]\ncenter = [\"a\", 1]")
        assertTrue(message.contains("(layouts.az.cells.r0c0.center[1]"), "message was: $message")
    }

    // --- text that is valid but has little in it ---

    @Test fun `empty text parses to an empty config`() {
        val parsed = parseOrThrow("")
        assertEquals(emptyList(), parsed.layouts)
        assertEquals(emptyList(), parsed.hostFieldRules)
    }

    @Test fun `text with only a comment parses to an empty config`() {
        assertEquals(emptyList(), parseOrThrow("# nothing here").layouts)
    }

    // --- valid TOML spellings ---

    @Test fun `windows line endings parse`() {
        val layout = parseOrThrow("[layouts.az.cells.r0c0]\r\ncenter = \"a\"\r\n").layoutsByName["az"]!!
        assertEquals(1, layout.cells.size)
    }

    @Test fun `a cell written as an inline table parses the same as a section`() {
        val inline = parseOrThrow("[layouts.az.cells]\nr0c0 = { center = \"a\" }")
        val section = parseOrThrow("[layouts.az.cells.r0c0]\ncenter = \"a\"")
        assertEquals(section, inline)
    }

    @Test fun `a key given twice keeps its first value`() {
        val parsed = parseOrThrow(
            """
            [layouts.az.cells.r0c0]
            center = "a"
            center = "b"
            """,
        )
        assertEquals(parseOrThrow("[layouts.az.cells.r0c0]\ncenter = \"a\""), parsed)
    }
}
