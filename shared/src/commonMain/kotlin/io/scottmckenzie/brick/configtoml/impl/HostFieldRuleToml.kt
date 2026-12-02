package io.scottmckenzie.brick.configtoml.impl

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.config.HostFieldRuleType
import io.scottmckenzie.brick.fieldtraits.FieldCapitalizationType
import io.scottmckenzie.brick.fieldtraits.FieldEnterType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsFilterType
import io.scottmckenzie.brick.fieldtraits.FieldKindType
import io.scottmckenzie.brick.fieldtraits.FieldLinesType
import io.scottmckenzie.brick.fieldtraits.FieldPlatformExtraType
import io.scottmckenzie.brick.fieldtraits.FieldVisibilityType
import io.scottmckenzie.brick.localization.Strings


// The on_host_field_detect table: one inline table per rule, in file order.
internal object HostFieldRuleToml {
    private const val COMMANDS = "commands"

    private val FILTER = TomlFields(FieldTraitsFilterType(), listOf(
        TomlField.choice("kind", FieldKindType.entries, { it.configName }, { it.kind }) { t, v ->
            t.copy(kind = v)
        },
        TomlField.choice("enter", FieldEnterType.entries, { it.configName }, { it.enter }) { t, v ->
            t.copy(enter = v)
        },
        TomlField.choice(
            "capitalization", FieldCapitalizationType.entries, { it.configName }, { it.capitalization },
        ) { t, v ->
            t.copy(capitalization = v)
        },
        TomlField.choice("lines", FieldLinesType.entries, { it.configName }, { it.lines }) { t, v ->
            t.copy(lines = v)
        },
        TomlField.choice("visibility", FieldVisibilityType.entries, { it.configName }, { it.visibility }) { t, v ->
            t.copy(visibility = v)
        },
        TomlField(
            "platform_extras",
            { filter -> filter.platformExtras.takeIf { it.isNotEmpty() } },
            { t, v -> t.copy(platformExtras = v) },
            ::readPlatformExtras,
            { extras -> TomlWriter.array(extras.map { TomlWriter.string(it.configName) }) },
        ),
    ))

    fun read(table: TomlValue.Table): List<HostFieldRuleType> = table.keys.map { name ->
        val rule = table[name]!!.asTable()
        HostFieldRuleType(name, FILTER.read(rule, setOf(COMMANDS)), readCommands(rule))
    }

    // Commands are always written as an array.
    fun write(rules: List<HostFieldRuleType>): String? {
        if (rules.isEmpty()) return null
        val lines = rules.map { rule ->
            val commands = when (val command = rule.command) {
                is BrickCommandSequenceType -> command.commands
                is BrickCommandType -> listOf(command)
            }
            val entries = FILTER.entries(rule.filter) + "$COMMANDS = ${CommandToml.writeList(commands)}"
            "${TomlWriter.key(rule.name)} = ${TomlWriter.inlineTable(entries)}"
        }
        return (listOf("[${TomlPaths.RULES_PATH}]") + lines).joinToString("\n")
    }

    private fun readPlatformExtras(value: TomlValue): Set<FieldPlatformExtraType> {
        val extras = mutableSetOf<FieldPlatformExtraType>()
        for (item in value.asItems()) {
            val name = item.asText()
            val extra = FieldPlatformExtraType.entries.firstOrNull { it.configName == name }
                ?: item.fail(Strings.toml_unknown_value, name)
            if (!extras.add(extra)) item.fail(Strings.toml_listed_twice, name)
        }
        return extras
    }

    private fun readCommands(rule: TomlValue.Table): BrickCommandOrSequenceType {
        val value = rule[COMMANDS] ?: rule.fail(Strings.toml_missing_key, COMMANDS)
        if (value is TomlValue.Text) return CommandToml.read(value)
        val commands = CommandToml.readList(value)
        return if (commands.size == 1) commands[0] else BrickCommandSequenceType(commands)
    }
}
