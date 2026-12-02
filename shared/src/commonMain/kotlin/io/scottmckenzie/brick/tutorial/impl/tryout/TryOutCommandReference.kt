package io.scottmckenzie.brick.tutorial.impl.tryout

import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.localization.Content
import io.scottmckenzie.brick.localization.DisplayText

internal object TryOutCommandReference {
    fun of(command: BrickCommandType): DisplayText = when (command) {
        is ImeCommandType.Insert -> Content.commands.insert.tryoutReference
        is ImeCommandType.Backspace -> Content.commands.backspace.tryoutReference
        is ImeCommandType.Enter -> Content.commands.enter.tryoutReference
        is ImeCommandType.Tab -> Content.commands.tab.tryoutReference
        is ImeCommandType.Key -> Content.commands.key.tryoutReference
        is ImeCommandType.KeyOrInsert -> Content.commands.keyOrInsert.tryoutReference
        is ImeCommandType.ModifierOn -> Content.commands.modifierOn.tryoutReference
        is ImeCommandType.ModifierOff -> Content.commands.modifierOff.tryoutReference
        is ImeCommandType.ShowImeSwitcher -> Content.commands.showImeSwitcher.tryoutReference
        is ImeCommandType.Dismiss -> Content.commands.dismiss.tryoutReference
        is ImeCommandType.OpenApp -> Content.commands.openApp.tryoutReference
        is ImeCommandType.ResizerEnter -> Content.commands.resizerEnter.tryoutReference
        is ImeCommandType.SelectAllText -> Content.commands.selectAllText.tryoutReference
        is ImeCommandType.Copy -> Content.commands.copy.tryoutReference
        is ImeCommandType.Paste -> Content.commands.paste.tryoutReference
        is ImeCommandType.Undo -> Content.commands.undo.tryoutReference
        is ImeCommandType.Redo -> Content.commands.redo.tryoutReference
        is ImeCommandType.UndoLastInsert -> Content.commands.undoLastInsert.tryoutReference
        is ImeCommandType.SwitchLayout -> Content.commands.switchLayout.tryoutReference
        is ImeCommandType.CursorMove -> Content.commands.cursorMove.tryoutReference
        is ImeCommandType.SelectionMoveAnchor -> Content.commands.selectionMoveAnchor.tryoutReference
        is ImeCommandType.SelectionMoveActive -> Content.commands.selectionMoveActive.tryoutReference
        is ImeCommandType.Notify -> Content.commands.notify.tryoutReference
        is ImeCommandType.SetTarget -> Content.commands.setTarget.tryoutReference
        is ImeCommandType.BufferPull -> Content.commands.bufferPull.tryoutReference
        is ImeCommandType.BufferCommit -> Content.commands.bufferCommit.tryoutReference
        is ImeCommandType.BufferReset -> Content.commands.bufferReset.tryoutReference
        is ImeCommandType.BufferSelectionSwitchPost -> Content.commands.bufferSelectionSwitchPost.tryoutReference
        is FindCharCommandType.FindCharNext -> Content.commands.findCharNext.tryoutReference
        is FindCharCommandType.FindCharPrev -> Content.commands.findCharPrev.tryoutReference
        is FindCharCommandType.FindCharEnterNext -> Content.commands.findCharEnterNext.tryoutReference
        is FindCharCommandType.FindCharEnterPrev -> Content.commands.findCharEnterPrev.tryoutReference
        is FindCharCommandType.FindCharExit -> Content.commands.findCharExit.tryoutReference
        is FindCharCommandType.FindCharReplay -> Content.commands.findCharReplay.tryoutReference
    }
}
