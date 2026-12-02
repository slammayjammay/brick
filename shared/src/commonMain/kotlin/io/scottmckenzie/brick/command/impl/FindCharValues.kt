package io.scottmckenzie.brick.command.impl

import io.scottmckenzie.brick.command.CommandArgumentType
import io.scottmckenzie.brick.command.CommandTextException
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// The target character and flags of the findChar commands.
internal object FindCharValues {
    // Any single UTF-16 code unit, plus four $-escapes for characters that
    // cannot appear literally in a command string.
    fun readTarget(token: String): Char = when (token) {
        "\$colon" -> ':'
        "\$tab" -> '\t'
        "\$newline" -> '\n'
        "\$space" -> ' '
        else -> token.singleOrNull()
            ?: throw CommandTextException(DisplayText.Resource(Strings.command_find_char_target, listOf(token)))
    }

    // ':' is the field separator; '\t' / '\n' / a trailing space do not
    // survive a command string cleanly -- so all four are written as their
    // $-escape.
    private fun writeTarget(target: Char): String = when (target) {
        ':' -> "\$colon"
        '\t' -> "\$tab"
        '\n' -> "\$newline"
        ' ' -> "\$space"
        else -> target.toString()
    }

    // The optional trailing flag list. Null or empty means no flags. Order is
    // not significant and a repeat is harmless; an unknown flag -- or any
    // whitespace around or between the tokens -- fails loudly.
    fun readFlags(token: String?): FindCharFlags {
        if (token.isNullOrEmpty()) return FindCharFlags()
        var sameLine = false
        var anyCase = false
        for (part in token.split(",")) {
            when (part) {
                "sameLine" -> sameLine = true
                "anyCase" -> anyCase = true
                else -> throw CommandTextException(DisplayText.Resource(Strings.command_find_char_flag, listOf(part)))
            }
        }
        return FindCharFlags(sameLine, anyCase)
    }

    // Canonical order sameLine then anyCase; zero flags gives null, so no
    // colon is written for them and the round trip is deterministic.
    fun writeFlags(flags: FindCharFlags): String? {
        val parts = buildList {
            if (flags.sameLine) add("sameLine")
            if (flags.anyCase) add("anyCase")
        }
        return if (parts.isEmpty()) null else parts.joinToString(",")
    }

    // The flags of a FindCharNext/Prev are a second field inside that
    // command's own values, so their colon belongs to the values and is
    // written here.
    fun writeTargetAndFlags(target: Char, flags: FindCharFlags): String =
        writeTarget(target) + (writeFlags(flags)?.let { ":$it" } ?: "")

    fun targetArgument(target: Char) = CommandArgumentType("char", writeTarget(target))

    fun flagArguments(flags: FindCharFlags): List<CommandArgumentType> = listOf(
        CommandArgumentType("sameLine", onOff(flags.sameLine)),
        CommandArgumentType("anyCase", onOff(flags.anyCase)),
    )

    private fun onOff(flag: Boolean) = if (flag) "on" else "off"
}
