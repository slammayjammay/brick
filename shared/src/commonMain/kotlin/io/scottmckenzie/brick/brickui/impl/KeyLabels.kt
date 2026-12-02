package io.scottmckenzie.brick.brickui.impl

import io.scottmckenzie.brick.config.KeybindingType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.key.ModifierFamilyType
import io.scottmckenzie.brick.key.ModifierKeyType


private const val MODIFIER_LIST = "modifier_list"

// Fills the "$name" tokens in key labels with values that change while
// typing. A token with no value is left as written.
internal class KeyLabels(armedModifiers: Set<ModifierKeyType>) {
    private val values = mapOf(MODIFIER_LIST to modifierList(armedModifiers))

    fun fill(label: String): String {
        var result = label
        for ((name, value) in values) {
            result = result.replace("\$$name", value)
        }
        return result
    }

    // The swipe popup's options for a press that has swiped [path] so far.
    fun brickOptions(path: GestureType, gestures: Map<GestureType, KeybindingType>): BrickOptionsType =
        BrickOptionsType(
            center = gestures[path]?.filled(),
            up = gestures[path + DirectionType.Up]?.filled(),
            right = gestures[path + DirectionType.Right]?.filled(),
            down = gestures[path + DirectionType.Down]?.filled(),
            left = gestures[path + DirectionType.Left]?.filled(),
        )

    private fun KeybindingType.filled(): KeybindingType = copy(label = fill(label))

    private companion object {
        // One letter per armed modifier family, in the order [armed] iterates,
        // which is the order they were armed.
        fun modifierList(armed: Set<ModifierKeyType>): String {
            val letters = armed.map { letter(it.family) }.distinct()
            return if (letters.isEmpty()) "○" else letters.joinToString("")
        }

        fun letter(family: ModifierFamilyType): Char = when (family) {
            ModifierFamilyType.Shift -> 'S'
            ModifierFamilyType.Control -> 'C'
            ModifierFamilyType.Alt -> 'A'
            ModifierFamilyType.Meta -> 'M'
        }
    }
}
