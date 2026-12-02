package io.scottmckenzie.brick.tutorial.impl.tryout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.brickcore.BrickKeyboard
import io.scottmckenzie.brick.brickcore.KeyInputResultType
import io.scottmckenzie.brick.brickcore.SystemActions
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.textfield.TextEditor
import kotlinx.coroutines.CoroutineScope

// In Info mode, picked Commands are shown instead of run.
internal class TryOutBrickKeyboard(
    config: ConfigType,
    scope: CoroutineScope,
    textEditor: TextEditor,
    systemActions: SystemActions,
    clipboard: TextClipboard,
) : BrickKeyboard(config, scope, textEditor, systemActions, clipboard) {
    var mode by mutableStateOf(TryOutModeType.Typing)

    // The Commands the last Info press picked, or null when there are none to
    // show.
    var askedCommands by mutableStateOf<List<BrickCommandType>?>(null)
        private set

    fun dismissAsked() {
        askedCommands = null
    }

    override fun onInput(row: Int, col: Int, input: GestureEventType): KeyInputResultType {
        val result = super.onInput(row, col, input)
        if (mode == TryOutModeType.Info && result is KeyInputResultType.Action) {
            askedCommands = when (val command = result.command) {
                is BrickCommandType -> listOf(command)
                is BrickCommandSequenceType -> command.commands
            }
        }
        return result
    }

    // TODO: in Info mode a press that picks nothing still clears armed
    // modifiers and disarms findChar, since that happens in onInput, not here.
    override fun handleCommand(command: BrickCommandType) {
        if (mode == TryOutModeType.Info) return
        super.handleCommand(command)
    }
}
