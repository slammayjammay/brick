package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.fieldtraits.FieldCapitalizationType
import io.scottmckenzie.brick.fieldtraits.FieldEnterType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldLinesType
import io.scottmckenzie.brick.fieldtraits.FieldPlatformExtraType
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HostFieldRuleTomlTest {

    // parse() requires at least one layout; these tests only care about the
    // [config.on_host_field_detect] block, so a one-cell stub layout is
    // appended.
    private fun parseRules(rules: String): List<HostFieldRuleType> =
        parseOrThrow(
            "[config.on_host_field_detect]\n" + rules.trimIndent() +
                "\n[layouts.stub.cells.r0c0]\ncenter = \"a\"\n",
        ).hostFieldRules

    private fun assertRejected(rules: String) {
        assertFailsWith<IllegalArgumentException> { parseRules(rules) }
    }

    @Test fun `reads every trait`() {
        val rule = parseRules("""
            r = { kind = "integer", enter = "send", capitalization = "words", lines = "multi", visibility = "hidden", platform_extras = ["android_datetime", "android_date"], commands = "${'$'}SwitchLayout:numbers" }
        """).single()
        assertEquals("r", rule.name)
        assertEquals(
            FieldTraitsFilterType(
                kind = FieldKindType.Integer,
                enter = FieldEnterType.Send,
                capitalization = FieldCapitalizationType.Words,
                lines = FieldLinesType.Multi,
                visibility = FieldVisibilityType.Hidden,
                platformExtras = setOf(
                    FieldPlatformExtraType.AndroidDatetime,
                    FieldPlatformExtraType.AndroidDate,
                ),
            ),
            rule.filter,
        )
        assertEquals(ImeCommandType.SwitchLayout("numbers", null), rule.command)
    }

    @Test fun `a left-out trait is null`() {
        assertEquals(
            FieldTraitsFilterType(),
            parseRules("""r = { commands = "${'$'}SwitchLayout:az" }""").single().filter,
        )
    }

    @Test fun `unknown can be written as a value`() {
        assertEquals(
            FieldLinesType.Unknown,
            parseRules("""r = { lines = "unknown", commands = "${'$'}SwitchLayout:az" }""").single().filter.lines,
        )
    }

    @Test fun `a rule can be its own section`() {
        val rule = parseOrThrow("""
            [config.on_host_field_detect.r]
            kind = "email"
            commands = "${'$'}SwitchLayout:az"
            [layouts.stub.cells.r0c0]
            center = "a"
        """.trimIndent()).hostFieldRules.single()
        assertEquals(FieldTraitsFilterType(kind = FieldKindType.Email), rule.filter)
    }

    @Test fun `several commands become a sequence`() {
        assertEquals(
            BrickCommandSequenceType(
                listOf(ImeCommandType.Backspace, ImeCommandType.SwitchLayout("az", null)),
            ),
            parseRules("""r = { commands = ["${'$'}Backspace", "${'$'}SwitchLayout:az"] }""").single().command,
        )
    }

    @Test fun `rules keep file order`() {
        val names = parseRules("""
            b = { commands = "${'$'}SwitchLayout:az" }
            a = { kind = "text", lines = "single", commands = "${'$'}SwitchLayout:az" }
            c = { kind = "text", commands = "${'$'}SwitchLayout:az" }
        """).map { it.name }
        assertEquals(listOf("b", "a", "c"), names)
    }

    @Test fun `no table gives no rules`() {
        assertEquals(emptyList(), parseOrThrow("[layouts.stub.cells.r0c0]\ncenter = \"a\"\n").hostFieldRules)
    }

    @Test fun `an unknown key is rejected`() =
        assertRejected("""r = { knd = "text", commands = "${'$'}SwitchLayout:az" }""")

    @Test fun `an unknown value is rejected`() =
        assertRejected("""r = { kind = "emial", commands = "${'$'}SwitchLayout:az" }""")

    @Test fun `a non-string trait is rejected`() =
        assertRejected("""r = { kind = 1, commands = "${'$'}SwitchLayout:az" }""")

    @Test fun `an unknown platform extra is rejected`() =
        assertRejected("""r = { platform_extras = ["android_nope"], commands = "${'$'}SwitchLayout:az" }""")

    @Test fun `a platform extra listed twice is rejected`() =
        assertRejected(
            """r = { platform_extras = ["android_date", "android_date"], commands = "${'$'}SwitchLayout:az" }""",
        )

    @Test fun `platform extras must be an array`() =
        assertRejected("""r = { platform_extras = "android_date", commands = "${'$'}SwitchLayout:az" }""")

    @Test fun `a rule with no commands is rejected`() =
        assertRejected("""r = { kind = "text" }""")

    @Test fun `a rule with an empty commands list is an empty sequence`() {
        assertEquals(
            BrickCommandSequenceType(emptyList()),
            parseRules("""r = { kind = "text", commands = [] }""").single().command,
        )
    }

    @Test fun `a rule with no commands survives writing and reading`() {
        val config = parseOrThrow(
            "[config.on_host_field_detect]\nr = { kind = \"text\", commands = [] }\n" +
                "[layouts.stub.cells.r0c0]\ncenter = \"a\"\n",
        )
        assertEquals(config, parseOrThrow(ConfigToml.emit(config)))
    }

    @Test fun `a rule that is not a table is rejected`() =
        assertRejected("""r = "${'$'}SwitchLayout:az"""")
}
