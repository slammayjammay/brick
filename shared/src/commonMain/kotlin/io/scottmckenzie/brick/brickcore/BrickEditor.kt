package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.buffer.Buffer
import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.EditTargetType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.brickcore.impl.FieldReader
import io.scottmckenzie.brick.brickcore.impl.FindChar
import io.scottmckenzie.brick.brickcore.impl.LastInsertUndo
import io.scottmckenzie.brick.brickcore.impl.SelectionMover
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.NamedKeyType
import io.scottmckenzie.brick.key.textChar
import io.scottmckenzie.brick.textfield.InMemoryClipboard
import io.scottmckenzie.brick.textfield.TextClipboard
import io.scottmckenzie.brick.textfield.TextEditor
import kotlinx.coroutines.CoroutineScope


// Adds the text field: typing, undo last insert, findChar, selection moves and
// the buffer.
open class BrickEditor(
    config: ConfigType,
    scope: CoroutineScope,
    private val textEditor: TextEditor,
    clipboard: TextClipboard = InMemoryClipboard(),
    onCommandRan: (BrickCommandType) -> Unit = {},
) : BrickCommand(config, scope, onCommandRan) {
    // For drawing the buffer. Edits go through commands, except that the
    // buffer view's touches go through [moveBufferSelection].
    val buffer = Buffer(clipboard)

    // What text-editing commands act on. The buffer is focused exactly when
    // it is the target.
    private val target: TextEditor get() = if (buffer.focused) buffer.editor else textEditor

    private val undoLastInsert = LastInsertUndo()
    private val fieldReader = FieldReader { notify(it) }
    private val findChar = FindChar(fieldReader)
    private val selectionMove = SelectionMover(fieldReader)


    // Called by the platform when a field gains focus. Loads [config] when it
    // is not the config already loaded, then picks the layout for the field.
    fun startInput(config: ConfigType) {
        if (config !== this.config) load(config)
        onStartInput(textEditor.fieldTraits())
    }

    override fun onStartInput(fieldTraits: FieldTraitsType) {
        undoLastInsert.reset()
        // Before super: clear the findChar arm before any on_host_field_detect
        // command runs, so the arm cannot take one.
        findChar.disarm()
        super.onStartInput(fieldTraits)
    }

    override fun onStop() {
        super.onStop()
        findChar.reset()
    }

    fun close() {
        buffer.reset()
        switchTarget(toBuffer = false)
    }

    private fun setTarget(type: EditTargetType) {
        switchTarget(toBuffer = type == EditTargetType.Buffer)
    }

    private fun toggleTarget() {
        switchTarget(toBuffer = !buffer.focused)
    }

    private fun switchTarget(toBuffer: Boolean) {
        if (toBuffer == buffer.focused) return
        buffer.focus(toBuffer)
        undoLastInsert.reset()
        findChar.disarm()
    }

    // Called by the buffer view when a touch asks for a new selection. It is
    // not a Command, so it leaves armed modifiers and the findChar arm alone.
    // Like a cursor move Command it makes a pending undo-last-insert stale,
    // but only when the buffer is the target: the record belongs to the target.
    fun moveBufferSelection(anchor: Int, active: Int) {
        if (buffer.focused) undoLastInsert.reset()
        buffer.moveSelection(anchor, active)
    }

    // Copies the host field's text and selection into the buffer. Password
    // fields are checked before the read, so password text is never pulled
    // into memory.
    private fun pullBuffer() {
        if (textEditor.fieldTraits().hidesText) return
        val field = fieldReader.read(textEditor) ?: return
        buffer.replaceContent(field.text, field.anchor, field.active)
    }

    // Inserts the buffer's text at the host field's cursor, replacing any
    // selection, then gives the host the buffer's selection within the
    // inserted text. Finding where the text landed needs a read, so password
    // fields keep the cursor after the text.
    private fun commitBuffer() {
        val text = buffer.text.text.toString()
        val selection = buffer.text.selection
        textEditor.commitText(text)
        if (selection.collapsed && selection.start == text.length) return
        if (textEditor.fieldTraits().hidesText) return
        val field = fieldReader.read(textEditor) ?: return
        val start = field.startOffset ?: return
        val insertStart = start + field.active - text.length
        textEditor.setSelection(insertStart + selection.start, insertStart + selection.end)
    }

    override fun handleCommand(command: BrickCommandType) {
        buffer.dropSwitchIfCollapsed()
        // Before super: a findChar waiting for its character takes the command
        // before anything else sees it.
        if (findChar.isArmed && findCharTakes(command)) {
            val char = findCharTarget(command)
            findChar.consumeArm(target, char)
            if (char != null) advanceCountdown()
            return
        }
        super.handleCommand(command)
    }


    private fun findCharTakes(command: BrickCommandType): Boolean = when (command) {
        is ImeCommandType.Insert,
        is ImeCommandType.Key,
        is ImeCommandType.KeyOrInsert,
        ImeCommandType.Enter,
        ImeCommandType.Tab,
        ImeCommandType.Backspace,
        ImeCommandType.Copy,
        ImeCommandType.Paste,
        ImeCommandType.Undo,
        ImeCommandType.Redo,
        ImeCommandType.UndoLastInsert,
        is FindCharCommandType,
        -> true


        ImeCommandType.Dismiss,
        is ImeCommandType.CursorMove,
        is ImeCommandType.SelectionMoveAnchor,
        is ImeCommandType.SelectionMoveActive,
        ImeCommandType.SelectAllText,
        is ImeCommandType.SwitchLayout,
        is ImeCommandType.ModifierOn,
        is ImeCommandType.ModifierOff,
        ImeCommandType.ShowImeSwitcher,
        ImeCommandType.OpenApp,
        ImeCommandType.ResizerEnter,
        is ImeCommandType.Notify,
        is ImeCommandType.SetTarget,
        ImeCommandType.BufferPull,
        ImeCommandType.BufferCommit,
        ImeCommandType.BufferReset,
        ImeCommandType.BufferSelectionSwitchPost,
        -> false
    }

    override fun runCommand(command: BrickCommandType) {
        // Before super: super uses up the armed modifiers this reads.
        when (command) {
            is FindCharCommandType -> runFindChar(command)
            is ImeCommandType -> handleImeCommand(command)
        }
        super.runCommand(command)
    }

    private fun runFindChar(command: FindCharCommandType) {
        when (command) {
            is FindCharCommandType.FindCharEnterNext -> findChar.arm(target, forward = true, command.flags)
            is FindCharCommandType.FindCharEnterPrev -> findChar.arm(target, forward = false, command.flags)
            FindCharCommandType.FindCharExit -> findChar.disarm()
            is FindCharCommandType.FindCharNext -> findChar.find(target, forward = true, command.target, command.flags)
            is FindCharCommandType.FindCharPrev -> findChar.find(target, forward = false, command.target, command.flags)
            FindCharCommandType.FindCharReplay -> findChar.replay(target)
        }
    }

    // The one character [command] names for an armed find, or null when it
    // does not name exactly one. Modifiers on the command are ignored.
    private fun findCharTarget(command: BrickCommandType): Char? = when (command) {
        is ImeCommandType.Insert -> command.text.singleOrNull()
        is ImeCommandType.Key -> command.key.textChar
        is ImeCommandType.KeyOrInsert -> command.key.textChar
        ImeCommandType.Tab -> '\t'
        ImeCommandType.Enter -> '\n'
        else -> null
    }

    override fun onInput(row: Int, col: Int, input: GestureEventType): KeyInputResultType {
        val result = super.onInput(row, col, input)
        if (result == KeyInputResultType.Cancel) {
            undoLastInsert.reset()
            // An aborted gesture must not leave a latent arm that eats the
            // user's next key press.
            findChar.disarm()
        }
        return result
    }

    private fun handleImeCommand(command: ImeCommandType) {
        val armedModifiers = state.value.armedModifiers
        // Insert and UndoLastInsert manage the undo record themselves below,
        // and a target switch drops it only when the target changes. A layout
        // switch leaves the record alone. Any other command means the pending
        // insert is stale.
        val keepsUndoRecord = command is ImeCommandType.Insert ||
            command == ImeCommandType.UndoLastInsert ||
            command is ImeCommandType.SetTarget ||
            command is ImeCommandType.SwitchLayout
        if (!keepsUndoRecord) undoLastInsert.reset()

        when (command) {
            is ImeCommandType.Insert ->
                undoLastInsert.onInsert(target.commitText(command.text))
            ImeCommandType.Backspace ->
                if (armedModifiers.isNotEmpty()) target.sendKey(KeyType.Named(NamedKeyType.Backspace), armedModifiers)
                else target.backspace()
            ImeCommandType.Enter ->
                if (armedModifiers.isNotEmpty()) target.sendKey(KeyType.Named(NamedKeyType.Enter), armedModifiers)
                else target.enter()
            ImeCommandType.Tab ->
                if (armedModifiers.isNotEmpty()) target.sendKey(KeyType.Named(NamedKeyType.Tab), armedModifiers)
                else target.tab()
            is ImeCommandType.Key ->
                target.sendKey(command.key, KeyCommands.pressedModifiers(command.modifiers, armedModifiers))
            is ImeCommandType.CursorMove -> target.moveCursor(command.x, command.y)
            is ImeCommandType.SelectionMoveAnchor ->
                selectionMove.moveAnchor(target, command.x, command.y)
            is ImeCommandType.SelectionMoveActive ->
                selectionMove.moveActive(target, command.x, command.y)
            ImeCommandType.SelectAllText -> target.selectAll()
            ImeCommandType.Copy -> target.copy()
            ImeCommandType.Paste -> target.paste()
            ImeCommandType.Undo -> target.undo()
            ImeCommandType.Redo -> target.redo()
            ImeCommandType.UndoLastInsert -> {
                val count = undoLastInsert.consume()
                if (count > 0) target.deleteLastInsert(count)
            }
            is ImeCommandType.SetTarget -> {
                val to = command.target
                if (to != null) setTarget(to) else toggleTarget()
            }
            ImeCommandType.BufferPull -> pullBuffer()
            ImeCommandType.BufferCommit -> commitBuffer()
            ImeCommandType.BufferReset -> buffer.reset()
            ImeCommandType.BufferSelectionSwitchPost -> buffer.switchMovingEnd()
            // Nothing more to do here: either super's default is all the
            // command needs, or a subclass handles it.
            else -> {}
        }
    }
}
