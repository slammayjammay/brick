package io.scottmckenzie.brick

import io.scottmckenzie.brick.command.CommandNameType
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Tests run from the shared module directory.
private val commandsMarkdownDir = File("content/en/commands")

private fun kebabCase(commandName: String) =
    commandName.replace(Regex("(?<!^)([A-Z])"), "-$1").lowercase()

class CommandTutorialReferenceTest {

    @Test
    fun `every registered command has a markdown folder and no other folders exist`() {
        val registered = CommandNameType.entries.map { kebabCase(it.name) }.toSet()
        val folders = commandsMarkdownDir.listFiles { file -> file.isDirectory }!!.map { it.name }.toSet()
        assertEquals(registered, folders)
    }

    @Test
    fun `every command folder has a tutorial reference`() {
        val missing = commandsMarkdownDir.listFiles { file -> file.isDirectory }!!
            .filter { !File(it, "tutorial-reference.md").isFile }
            .map { it.name }
        assertTrue(missing.isEmpty(), "commands missing tutorial-reference.md: $missing")
    }
}
