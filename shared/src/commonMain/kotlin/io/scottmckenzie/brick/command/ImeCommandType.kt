package io.scottmckenzie.brick.command

import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType

sealed interface ImeCommandType : BrickCommandType {
    data class Insert(val text: String) : ImeCommandType
    data object Backspace : ImeCommandType
    data object Enter : ImeCommandType
    data object Tab : ImeCommandType
    data class Key(
        val key: KeyType,
        val modifiers: KeyModifiersType = KeyModifiersType.Armed,
    ) : ImeCommandType
    data class KeyOrInsert(
        val key: KeyType,
        val modifiers: KeyModifiersType = KeyModifiersType.Armed,
    ) : ImeCommandType
    data class ModifierOn(val modifier: ModifierKeyType) : ImeCommandType
    data class ModifierOff(val modifier: ModifierKeyType) : ImeCommandType
    data object ShowImeSwitcher : ImeCommandType
    data object Dismiss : ImeCommandType
    data object OpenApp : ImeCommandType
    data object ResizerEnter : ImeCommandType
    data object SelectAllText : ImeCommandType
    data object Copy : ImeCommandType
    data object Paste : ImeCommandType
    data object Undo : ImeCommandType
    data object Redo : ImeCommandType
    data object UndoLastInsert : ImeCommandType
    data class SwitchLayout(val layoutName: String, val revertAfter: Int?) : ImeCommandType {
        init {
            require(revertAfter == null || revertAfter >= 1) { "revertAfter must be at least 1: $revertAfter" }
        }
    }
    data class CursorMove(val x: Int, val y: Int = DEFAULT_MOVE_Y) : ImeCommandType
    data class SelectionMoveAnchor(val x: Int, val y: Int = DEFAULT_MOVE_Y) : ImeCommandType
    data class SelectionMoveActive(val x: Int, val y: Int = DEFAULT_MOVE_Y) : ImeCommandType
    data class Notify(val message: String) : ImeCommandType
    // A null [target] swaps between the host and the buffer.
    data class SetTarget(val target: EditTargetType?) : ImeCommandType
    data object BufferPull : ImeCommandType
    data object BufferCommit : ImeCommandType
    data object BufferReset : ImeCommandType
    data object BufferSelectionSwitchPost : ImeCommandType
}
