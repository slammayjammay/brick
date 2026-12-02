package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType

// How Key and KeyOrInsert commands run, given the modifiers the user armed.
object KeyCommands {

    fun pressedModifiers(modifiers: KeyModifiersType, armed: Set<ModifierKeyType>): Set<ModifierKeyType> =
        when (modifiers) {
            KeyModifiersType.Armed -> armed
            is KeyModifiersType.Exactly -> modifiers.modifiers
        }

    // The text [command] types, or null when it types none.
    fun insertedText(command: BrickCommandOrSequenceType, armed: Set<ModifierKeyType>): String? =
        when (command) {
            is ImeCommandType.Insert -> command.text
            is ImeCommandType.KeyOrInsert -> typedText(command, armed)
            else -> null
        }

    // The text a KeyOrInsert types instead of pressing its key, or null when
    // it presses its key.
    private fun typedText(command: ImeCommandType.KeyOrInsert, armed: Set<ModifierKeyType>): String? {
        val key = command.key
        if (key !is KeyType.Character || pressedModifiers(command.modifiers, armed).isNotEmpty()) return null
        return key.char.toString()
    }

    // The Insert or Key that [command] runs as, given the modifiers armed now.
    fun resolve(command: ImeCommandType.KeyOrInsert, armed: Set<ModifierKeyType>): ImeCommandType =
        typedText(command, armed)?.let { ImeCommandType.Insert(it) }
            ?: ImeCommandType.Key(command.key, KeyModifiersType.Exactly(pressedModifiers(command.modifiers, armed)))
}
