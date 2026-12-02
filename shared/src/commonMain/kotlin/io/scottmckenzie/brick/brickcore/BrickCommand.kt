package io.scottmckenzie.brick.brickcore

import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.BrickCommandOrSequenceType
import io.scottmckenzie.brick.command.BrickCommandSequenceType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.brickcore.impl.Notifier
import io.scottmckenzie.brick.gesture.GestureEventType
import io.scottmckenzie.brick.fieldtraits.FieldTraitsMatcher
import io.scottmckenzie.brick.fieldtraits.FieldTraitsType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlinx.coroutines.CoroutineScope


// [onCommandRan] gets each Command once every layer has run it.
open class BrickCommand(
    config: ConfigType,
    scope: CoroutineScope,
    private val onCommandRan: (BrickCommandType) -> Unit = {},
) : BrickCore(config) {
    private val notifier = Notifier(scope) { super.setNotification(it) }

    // Steps left before a one-shot layout switch (revertAfter) returns.
    // Null when no countdown is running.
    private var countdown: Int? = null

    // A direct call replaces whatever the queue is showing or still holds, so
    // the latest call wins and no queued notice wipes it later.
    override fun setNotification(notification: NotifierType?) {
        notifier.clear()
        super.setNotification(notification)
    }

    // A null [timeout] uses the active layout's notifier timeout.
    fun notify(message: DisplayText, timeout: Long? = null) {
        notifier.notify(message, timeout ?: state.value.activeLayout.config.notifier.timeout)
    }

    fun dismissNotification(id: Long) {
        notifier.dismiss(id)
    }

    protected fun clearNotifications() {
        notifier.clear()
    }

    // A layout switch ends any countdown; a one-shot SwitchLayout command
    // starts a new one after this.
    override fun switchLayout(name: String): Boolean {
        if (!super.switchLayout(name)) return false
        countdown = null
        return true
    }

    // Runs a command, or a sequence one command at a time.
    fun handleCommandOrSequence(commandOrSequence: BrickCommandOrSequenceType) {
        when (commandOrSequence) {
            is BrickCommandType -> handleCommand(commandOrSequence)
            is BrickCommandSequenceType -> commandOrSequence.commands.forEach { handleCommand(it) }
        }
    }

    // Decides whether [command] runs at all.
    protected open fun handleCommand(command: BrickCommandType) {
        // Decided once, before any layer runs it, so every layer agrees on
        // whether it types text.
        val resolved = if (command is ImeCommandType.KeyOrInsert) {
            KeyCommands.resolve(command, state.value.armedModifiers)
        } else {
            command
        }
        runCommand(resolved)
        onCommandRan(resolved)
    }

    // TODO: route each command to its owner from one place, so command needs
    // no handler groups (ImeCommandType, FindCharCommandType).
    protected open fun runCommand(command: BrickCommandType) {
        when (command) {
            is ImeCommandType.SwitchLayout -> if (switchLayout(command.layoutName)) {
                countdown = command.revertAfter
            } else {
                notify(DisplayText.Resource(Strings.keyboard_notice_no_layout, listOf(command.layoutName)))
            }
            is ImeCommandType.ModifierOn -> armModifier(command.modifier)
            is ImeCommandType.ModifierOff -> disarmModifier(command.modifier)
            is ImeCommandType.Notify -> {
                clearArmedModifiers()
                notify(DisplayText.Plain(command.message))
            }
            is ImeCommandType.SetTarget,
            ImeCommandType.BufferPull,
            ImeCommandType.BufferCommit,
            ImeCommandType.BufferReset,
            ImeCommandType.BufferSelectionSwitchPost,
            -> {}
            is FindCharCommandType -> {}
            is ImeCommandType.Insert -> {
                advanceCountdown()
                clearArmedModifiers()
            }
            is ImeCommandType.KeyOrInsert -> error("KeyOrInsert reached runCommand unresolved")
            ImeCommandType.Backspace,
            ImeCommandType.Enter,
            ImeCommandType.Tab,
            is ImeCommandType.Key,
            ImeCommandType.ShowImeSwitcher,
            ImeCommandType.Dismiss,
            ImeCommandType.OpenApp,
            ImeCommandType.ResizerEnter,
            ImeCommandType.SelectAllText,
            ImeCommandType.Copy,
            ImeCommandType.Paste,
            ImeCommandType.Undo,
            ImeCommandType.Redo,
            ImeCommandType.UndoLastInsert,
            is ImeCommandType.CursorMove,
            is ImeCommandType.SelectionMoveAnchor,
            is ImeCommandType.SelectionMoveActive,
            -> clearArmedModifiers()
        }
    }


    protected fun advanceCountdown() {
        val remaining = countdown ?: return
        if (remaining > 1) {
            countdown = remaining - 1
            return
        }
        countdown = null
        switchToPreviousLayout()
    }

    // Does nothing when there is no previous layout, as after a config load.
    private fun switchToPreviousLayout() {
        previousLayout?.let { switchLayout(it.name) }
    }

    // The UI's only way in: one press message for the key at ([row], [col]).
    // The core answers it and this runs the chosen action. Returns the core's
    // answer.
    override fun onInput(row: Int, col: Int, input: GestureEventType): KeyInputResultType {
        val result = super.onInput(row, col, input)
        when (result) {
            is KeyInputResultType.Action -> handleCommandOrSequence(result.command)
            KeyInputResultType.Cancel -> clearArmedModifiers()
            KeyInputResultType.None -> {}
        }
        return result
    }

    internal open fun onStartInput(fieldTraits: FieldTraitsType) {
        // A pending auto-revert belonged to the field that's losing focus;
        // it shouldn't fire against whatever field is focused next.
        countdown = null
        // An armed modifier must not leak into a different field or app.
        clearArmedModifiers()
        FieldTraitsMatcher(config.hostFieldRules) { it.filter }.match(fieldTraits)
            ?.let { handleCommandOrSequence(it.command) }

        if (currentLayout == null) {
            config.layouts.firstOrNull()?.let { switchLayout(it.name) }
        }
    }

    open fun onStop() {
        clearNotifications()
        countdown = null
    }
}
