package io.scottmckenzie.brick.command.impl

import io.scottmckenzie.brick.command.CommandArgumentType
import io.scottmckenzie.brick.command.CommandTextException
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.key.NamedKeyType
import io.scottmckenzie.brick.key.isCharacterKey
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// The values of Key, KeyOrInsert, ModifierOn and ModifierOff.
internal object KeyValues {
    // Every name for a modifier. A family's name alone means its left key.
    private val MODIFIER_NAMES: Map<String, ModifierKeyType> = mapOf(
        "Control" to ModifierKeyType.ControlLeft,
        "ControlLeft" to ModifierKeyType.ControlLeft,
        "ControlRight" to ModifierKeyType.ControlRight,
        "Alt" to ModifierKeyType.AltLeft,
        "AltLeft" to ModifierKeyType.AltLeft,
        "AltRight" to ModifierKeyType.AltRight,
        "Meta" to ModifierKeyType.MetaLeft,
        "MetaLeft" to ModifierKeyType.MetaLeft,
        "MetaRight" to ModifierKeyType.MetaRight,
        "Shift" to ModifierKeyType.ShiftLeft,
        "ShiftLeft" to ModifierKeyType.ShiftLeft,
        "ShiftRight" to ModifierKeyType.ShiftRight,
    )

    fun readKey(token: String): KeyType {
        token.singleOrNull()?.let { if (isCharacterKey(it)) return KeyType.Character(it) }
        NamedKeyType.entries.firstOrNull { it.name == token }?.let { return KeyType.Named(it) }
        MODIFIER_NAMES[token]?.let { return KeyType.Modifier(it) }
        throw CommandTextException(DisplayText.Resource(Strings.command_unknown_key, listOf(token)))
    }

    private fun writeKey(key: KeyType): String = when (key) {
        is KeyType.Character -> key.char.toString()
        is KeyType.Named -> key.key.name
        is KeyType.Modifier -> key.modifier.name
    }

    fun readModifier(token: String): ModifierKeyType =
        MODIFIER_NAMES[token]
            ?: throw CommandTextException(DisplayText.Resource(Strings.command_unknown_modifier, listOf(token)))

    // Key and KeyOrInsert share one values format: a key name, then an
    // optional modifier list. No list means the armed modifiers and an empty
    // list means none, so a trailing colon is significant both ways.
    fun readKeyValues(values: String): Pair<KeyType, KeyModifiersType> {
        val parts = values.split(":", limit = 2)
        val key = readKey(parts[0])
        val modifiers = when {
            parts.size < 2 -> KeyModifiersType.Armed
            parts[1].isEmpty() -> KeyModifiersType.Exactly(emptySet())
            else -> KeyModifiersType.Exactly(parts[1].split(",").map { readModifier(it) }.toSet())
        }
        return key to modifiers
    }

    fun writeKeyValues(key: KeyType, modifiers: KeyModifiersType): String = when (modifiers) {
        KeyModifiersType.Armed -> writeKey(key)
        is KeyModifiersType.Exactly ->
            writeKey(key) + ":" + modifiers.modifiers.sortedBy { it.ordinal }.joinToString(",") { it.name }
    }

    // The arguments of Key and KeyOrInsert. Armed modifiers are not known
    // until the command runs, so they read as "any active".
    fun arguments(key: KeyType, modifiers: KeyModifiersType): List<CommandArgumentType> = listOf(
        CommandArgumentType("key", writeKey(key)),
        CommandArgumentType(
            "modifiers",
            when (modifiers) {
                KeyModifiersType.Armed -> "any active"
                is KeyModifiersType.Exactly ->
                    modifiers.modifiers.sortedBy { it.ordinal }.joinToString(", ") { it.name }.ifEmpty { "none" }
            },
        ),
    )
}
