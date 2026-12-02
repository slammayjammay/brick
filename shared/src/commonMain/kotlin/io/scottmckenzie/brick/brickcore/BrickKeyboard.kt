package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.brickcore.impl.KeyboardEventType
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.textfield.InMemoryClipboard
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.textfield.TextEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow


// BrickEditor's editing, plus vibration and the commands that need
// system actions.
open class BrickKeyboard(
    config: ConfigType,
    scope: CoroutineScope,
    textEditor: TextEditor,
    private val systemActions: SystemActions,
    clipboard: TextClipboard = InMemoryClipboard(),
    onCommandRan: (BrickCommandType) -> Unit = {},
) : BrickEditor(config, scope, textEditor, clipboard, onCommandRan) {
    private val _vibrations = MutableSharedFlow<VibrationType>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    // The vibrations to play, in order. Whoever draws the keyboard plays them.
    val vibrations: SharedFlow<VibrationType> = _vibrations.asSharedFlow()

    override fun onInput(row: Int, col: Int, input: GestureEventType): KeyInputResultType {
        val tracked = input is GestureEventType.Started ||
            (input is GestureEventType.PathChanged && isPressing(row, col))
        if (tracked) vibrateEventForLayout(KeyboardEventType.ActionStart)
        val result = super.onInput(row, col, input)
        when (result) {
            is KeyInputResultType.Action -> vibrateEventForLayout(KeyboardEventType.ActionChoose)
            KeyInputResultType.Cancel -> vibrateEventForLayout(KeyboardEventType.ActionCancel)
            KeyInputResultType.None -> {}
        }
        return result
    }

    private fun vibrateEventForLayout(type: KeyboardEventType) {
        val vibrate = state.value.activeLayout.config.vibrate
        val vibration = when (type) {
            KeyboardEventType.ActionStart -> vibrate.actionStart
            KeyboardEventType.ActionCancel -> vibrate.actionCancel
            KeyboardEventType.ActionChoose -> vibrate.actionChoose
        } ?: return
        _vibrations.tryEmit(vibration)
    }

    // The commands that need system actions.
    override fun runCommand(command: BrickCommandType) {
        super.runCommand(command)
        when (command) {
            ImeCommandType.ShowImeSwitcher -> systemActions.showImeSwitcher()
            ImeCommandType.Dismiss -> systemActions.dismiss()
            ImeCommandType.OpenApp -> systemActions.openApp()
            else -> {}
        }
    }
}
