package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.key.ModifierKeyType

// The modifiers a Key or KeyOrInsert command presses its key with.
sealed interface KeyModifiersType {
    // Whichever modifiers the user armed with ModifierOn.
    data object Armed : KeyModifiersType

    data class Exactly(val modifiers: Set<ModifierKeyType>) : KeyModifiersType
}
