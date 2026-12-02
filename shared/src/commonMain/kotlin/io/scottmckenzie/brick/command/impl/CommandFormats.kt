package io.scottmckenzie.brick.command.impl

import io.scottmckenzie.brick.command.CommandArgumentType
import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.command.CommandTextException
import io.scottmckenzie.brick.command.EditTargetType
import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

// Each command's text format, by command name for reading and by command type
// for writing.
internal object CommandFormats {
    // -- ImeCommandType --

    private val INSERT_FORMAT = CommandFormat.requiredValues<ImeCommandType.Insert>(
        { ImeCommandType.Insert(it) },
        { it.text },
        { listOf(CommandArgumentType("text", quoted(it.text))) },
    )

    private val BACKSPACE_FORMAT = CommandFormat.noValues(ImeCommandType.Backspace)

    private val ENTER_FORMAT = CommandFormat.noValues(ImeCommandType.Enter)

    private val TAB_FORMAT = CommandFormat.noValues(ImeCommandType.Tab)

    private val KEY_FORMAT = CommandFormat.requiredValues<ImeCommandType.Key>(
        { values ->
            val (key, modifiers) = KeyValues.readKeyValues(values)
            ImeCommandType.Key(key, modifiers)
        },
        { KeyValues.writeKeyValues(it.key, it.modifiers) },
        { KeyValues.arguments(it.key, it.modifiers) },
    )

    private val KEY_OR_INSERT_FORMAT = CommandFormat.requiredValues<ImeCommandType.KeyOrInsert>(
        { values ->
            val (key, modifiers) = KeyValues.readKeyValues(values)
            ImeCommandType.KeyOrInsert(key, modifiers)
        },
        { KeyValues.writeKeyValues(it.key, it.modifiers) },
        { KeyValues.arguments(it.key, it.modifiers) },
    )

    private val MODIFIER_ON_FORMAT = CommandFormat.requiredValues<ImeCommandType.ModifierOn>(
        { ImeCommandType.ModifierOn(KeyValues.readModifier(it)) },
        { it.modifier.name },
        { listOf(CommandArgumentType("modifier", it.modifier.name)) },
    )

    private val MODIFIER_OFF_FORMAT = CommandFormat.requiredValues<ImeCommandType.ModifierOff>(
        { ImeCommandType.ModifierOff(KeyValues.readModifier(it)) },
        { it.modifier.name },
        { listOf(CommandArgumentType("modifier", it.modifier.name)) },
    )

    private val SHOW_IME_SWITCHER_FORMAT =
        CommandFormat.noValues(ImeCommandType.ShowImeSwitcher)

    private val DISMISS_FORMAT = CommandFormat.noValues(ImeCommandType.Dismiss)

    private val OPEN_APP_FORMAT = CommandFormat.noValues(ImeCommandType.OpenApp)

    private val RESIZER_ENTER_FORMAT = CommandFormat.noValues(ImeCommandType.ResizerEnter)

    private val SELECT_ALL_TEXT_FORMAT = CommandFormat.noValues(ImeCommandType.SelectAllText)

    private val COPY_FORMAT = CommandFormat.noValues(ImeCommandType.Copy)

    private val PASTE_FORMAT = CommandFormat.noValues(ImeCommandType.Paste)

    private val UNDO_FORMAT = CommandFormat.noValues(ImeCommandType.Undo)

    private val REDO_FORMAT = CommandFormat.noValues(ImeCommandType.Redo)

    private val UNDO_LAST_INSERT_FORMAT =
        CommandFormat.noValues(ImeCommandType.UndoLastInsert)

    private val SWITCH_LAYOUT_FORMAT = CommandFormat.requiredValues<ImeCommandType.SwitchLayout>(
        { values ->
            val parts = values.split(":")
            val revertAfter = parts.getOrNull(1)?.let {
                it.toIntOrNull() ?: throw CommandTextException(switchLayoutNInvalid(values))
            }
            try {
                ImeCommandType.SwitchLayout(parts[0], revertAfter)
            } catch (e: IllegalArgumentException) {
                throw CommandTextException(switchLayoutNInvalid(values), e)
            }
        },
        { command ->
            if (command.layoutName.contains(':')) throw IllegalArgumentException(
                "SwitchLayout layout name must not contain ':': ${command.layoutName}"
            )
            command.layoutName + (command.revertAfter?.let { ":$it" } ?: "")
        },
        {
            listOf(
                CommandArgumentType("layoutName", it.layoutName),
                CommandArgumentType("revertAfter", it.revertAfter?.toString() ?: "none"),
            )
        },
    )

    private val CURSOR_MOVE_FORMAT = CommandFormat.requiredValues<ImeCommandType.CursorMove>(
        { values ->
            val (x, y) = MoveValues.read(CommandNameType.CursorMove, values)
            ImeCommandType.CursorMove(x, y)
        },
        { MoveValues.write(it.x, it.y) },
        { MoveValues.arguments(it.x, it.y) },
    )

    private val SELECTION_MOVE_ANCHOR_FORMAT = CommandFormat.requiredValues<ImeCommandType.SelectionMoveAnchor>(
        { values ->
            val (x, y) = MoveValues.read(CommandNameType.SelectionMoveAnchor, values)
            ImeCommandType.SelectionMoveAnchor(x, y)
        },
        { MoveValues.write(it.x, it.y) },
        { MoveValues.arguments(it.x, it.y) },
    )

    private val SELECTION_MOVE_ACTIVE_FORMAT = CommandFormat.requiredValues<ImeCommandType.SelectionMoveActive>(
        { values ->
            val (x, y) = MoveValues.read(CommandNameType.SelectionMoveActive, values)
            ImeCommandType.SelectionMoveActive(x, y)
        },
        { MoveValues.write(it.x, it.y) },
        { MoveValues.arguments(it.x, it.y) },
    )

    private val NOTIFY_FORMAT = CommandFormat.requiredValues<ImeCommandType.Notify>(
        { ImeCommandType.Notify(it) },
        { it.message },
        { listOf(CommandArgumentType("text", quoted(it.message))) },
    )

    private val SET_TARGET_FORMAT = CommandFormat.optionalValues<ImeCommandType.SetTarget>(
        { values ->
            ImeCommandType.SetTarget(
                values?.let { value ->
                    EditTargetType.entries.firstOrNull { it.configName == value }
                        ?: throw CommandTextException(DisplayText.Resource(Strings.command_set_target_invalid, listOf(value)))
                },
            )
        },
        { it.target?.configName },
        { listOf(CommandArgumentType("target", it.target?.configName ?: "toggle")) },
    )

    private val BUFFER_PULL_FORMAT = CommandFormat.noValues(ImeCommandType.BufferPull)

    private val BUFFER_COMMIT_FORMAT = CommandFormat.noValues(ImeCommandType.BufferCommit)

    private val BUFFER_RESET_FORMAT = CommandFormat.noValues(ImeCommandType.BufferReset)

    private val BUFFER_SELECTION_SWITCH_POST_FORMAT = CommandFormat.noValues(ImeCommandType.BufferSelectionSwitchPost)

    // -- FindCharCommandType --

    private val FIND_CHAR_NEXT_FORMAT = CommandFormat.requiredValues<FindCharCommandType.FindCharNext>(
        { values ->
            val parts = values.split(":", limit = 2)
            FindCharCommandType.FindCharNext(
                FindCharValues.readTarget(parts[0]), FindCharValues.readFlags(parts.getOrNull(1)),
            )
        },
        { FindCharValues.writeTargetAndFlags(it.target, it.flags) },
        { listOf(FindCharValues.targetArgument(it.target)) + FindCharValues.flagArguments(it.flags) },
    )

    private val FIND_CHAR_PREV_FORMAT = CommandFormat.requiredValues<FindCharCommandType.FindCharPrev>(
        { values ->
            val parts = values.split(":", limit = 2)
            FindCharCommandType.FindCharPrev(
                FindCharValues.readTarget(parts[0]), FindCharValues.readFlags(parts.getOrNull(1)),
            )
        },
        { FindCharValues.writeTargetAndFlags(it.target, it.flags) },
        { listOf(FindCharValues.targetArgument(it.target)) + FindCharValues.flagArguments(it.flags) },
    )

    private val FIND_CHAR_ENTER_NEXT_FORMAT =
        CommandFormat.optionalValues<FindCharCommandType.FindCharEnterNext>(
            { FindCharCommandType.FindCharEnterNext(FindCharValues.readFlags(it)) },
            { FindCharValues.writeFlags(it.flags) },
            { FindCharValues.flagArguments(it.flags) },
        )

    private val FIND_CHAR_ENTER_PREV_FORMAT =
        CommandFormat.optionalValues<FindCharCommandType.FindCharEnterPrev>(
            { FindCharCommandType.FindCharEnterPrev(FindCharValues.readFlags(it)) },
            { FindCharValues.writeFlags(it.flags) },
            { FindCharValues.flagArguments(it.flags) },
        )

    private val FIND_CHAR_EXIT_FORMAT =
        CommandFormat.noValues(FindCharCommandType.FindCharExit)

    private val FIND_CHAR_REPLAY_FORMAT =
        CommandFormat.noValues(FindCharCommandType.FindCharReplay)

    // The format [text] names together with the values that follow it, or
    // null when the text is not a command at all. The values are not read
    // here, only their presence is checked against the format's input.
    fun match(text: String): Pair<CommandFormat<*>, String?>? {
        if (!text.startsWith("\$")) return null
        val body = text.substring(1)
        val colon = body.indexOf(':')
        val nameText = if (colon < 0) body else body.substring(0, colon)
        val values = if (colon < 0) null else body.substring(colon + 1)
        val name = CommandNameType.entries.firstOrNull { it.name == nameText } ?: return null
        val format = of(name)
        val inputMatches = when (format.input) {
            CommandInputType.None -> values == null
            CommandInputType.Required -> values != null
            CommandInputType.Optional -> true
        }
        return if (inputMatches) format to values else null
    }

    private fun of(name: CommandNameType): CommandFormat<*> = when (name) {
        CommandNameType.Insert -> INSERT_FORMAT
        CommandNameType.Backspace -> BACKSPACE_FORMAT
        CommandNameType.Enter -> ENTER_FORMAT
        CommandNameType.Tab -> TAB_FORMAT
        CommandNameType.SelectAllText -> SELECT_ALL_TEXT_FORMAT
        CommandNameType.Copy -> COPY_FORMAT
        CommandNameType.Paste -> PASTE_FORMAT
        CommandNameType.Undo -> UNDO_FORMAT
        CommandNameType.Redo -> REDO_FORMAT
        CommandNameType.CursorMove -> CURSOR_MOVE_FORMAT
        CommandNameType.SelectionMoveAnchor -> SELECTION_MOVE_ANCHOR_FORMAT
        CommandNameType.SelectionMoveActive -> SELECTION_MOVE_ACTIVE_FORMAT
        CommandNameType.UndoLastInsert -> UNDO_LAST_INSERT_FORMAT
        CommandNameType.ModifierOn -> MODIFIER_ON_FORMAT
        CommandNameType.ModifierOff -> MODIFIER_OFF_FORMAT
        CommandNameType.Key -> KEY_FORMAT
        CommandNameType.KeyOrInsert -> KEY_OR_INSERT_FORMAT
        CommandNameType.ShowImeSwitcher -> SHOW_IME_SWITCHER_FORMAT
        CommandNameType.Dismiss -> DISMISS_FORMAT
        CommandNameType.OpenApp -> OPEN_APP_FORMAT
        CommandNameType.ResizerEnter -> RESIZER_ENTER_FORMAT
        CommandNameType.SwitchLayout -> SWITCH_LAYOUT_FORMAT
        CommandNameType.Notify -> NOTIFY_FORMAT
        CommandNameType.FindCharNext -> FIND_CHAR_NEXT_FORMAT
        CommandNameType.FindCharPrev -> FIND_CHAR_PREV_FORMAT
        CommandNameType.FindCharEnterNext -> FIND_CHAR_ENTER_NEXT_FORMAT
        CommandNameType.FindCharEnterPrev -> FIND_CHAR_ENTER_PREV_FORMAT
        CommandNameType.FindCharExit -> FIND_CHAR_EXIT_FORMAT
        CommandNameType.FindCharReplay -> FIND_CHAR_REPLAY_FORMAT
        CommandNameType.SetTarget -> SET_TARGET_FORMAT
        CommandNameType.BufferPull -> BUFFER_PULL_FORMAT
        CommandNameType.BufferCommit -> BUFFER_COMMIT_FORMAT
        CommandNameType.BufferReset -> BUFFER_RESET_FORMAT
        CommandNameType.BufferSelectionSwitchPost -> BUFFER_SELECTION_SWITCH_POST_FORMAT
    }

    // One case per command, so a new command type with no format fails the
    // build. [of] cannot do this job: it mixes command types, which is safe to
    // read from but not to write through.
    private fun formatted(command: BrickCommandType): Formatted<*> = when (command) {
        is ImeCommandType.Insert -> Formatted(CommandNameType.Insert, INSERT_FORMAT, command)
        is ImeCommandType.Backspace -> Formatted(CommandNameType.Backspace, BACKSPACE_FORMAT, command)
        is ImeCommandType.Enter -> Formatted(CommandNameType.Enter, ENTER_FORMAT, command)
        is ImeCommandType.Tab -> Formatted(CommandNameType.Tab, TAB_FORMAT, command)
        is ImeCommandType.Key -> Formatted(CommandNameType.Key, KEY_FORMAT, command)
        is ImeCommandType.KeyOrInsert -> Formatted(CommandNameType.KeyOrInsert, KEY_OR_INSERT_FORMAT, command)
        is ImeCommandType.ModifierOn -> Formatted(CommandNameType.ModifierOn, MODIFIER_ON_FORMAT, command)
        is ImeCommandType.ModifierOff -> Formatted(CommandNameType.ModifierOff, MODIFIER_OFF_FORMAT, command)
        is ImeCommandType.ShowImeSwitcher -> Formatted(CommandNameType.ShowImeSwitcher, SHOW_IME_SWITCHER_FORMAT, command)
        is ImeCommandType.Dismiss -> Formatted(CommandNameType.Dismiss, DISMISS_FORMAT, command)
        is ImeCommandType.OpenApp -> Formatted(CommandNameType.OpenApp, OPEN_APP_FORMAT, command)
        is ImeCommandType.ResizerEnter -> Formatted(CommandNameType.ResizerEnter, RESIZER_ENTER_FORMAT, command)
        is ImeCommandType.SelectAllText -> Formatted(CommandNameType.SelectAllText, SELECT_ALL_TEXT_FORMAT, command)
        is ImeCommandType.Copy -> Formatted(CommandNameType.Copy, COPY_FORMAT, command)
        is ImeCommandType.Paste -> Formatted(CommandNameType.Paste, PASTE_FORMAT, command)
        is ImeCommandType.Undo -> Formatted(CommandNameType.Undo, UNDO_FORMAT, command)
        is ImeCommandType.Redo -> Formatted(CommandNameType.Redo, REDO_FORMAT, command)
        is ImeCommandType.UndoLastInsert -> Formatted(CommandNameType.UndoLastInsert, UNDO_LAST_INSERT_FORMAT, command)
        is ImeCommandType.SwitchLayout -> Formatted(CommandNameType.SwitchLayout, SWITCH_LAYOUT_FORMAT, command)
        is ImeCommandType.CursorMove -> Formatted(CommandNameType.CursorMove, CURSOR_MOVE_FORMAT, command)
        is ImeCommandType.SelectionMoveAnchor ->
            Formatted(CommandNameType.SelectionMoveAnchor, SELECTION_MOVE_ANCHOR_FORMAT, command)
        is ImeCommandType.SelectionMoveActive ->
            Formatted(CommandNameType.SelectionMoveActive, SELECTION_MOVE_ACTIVE_FORMAT, command)
        is ImeCommandType.Notify -> Formatted(CommandNameType.Notify, NOTIFY_FORMAT, command)
        is ImeCommandType.SetTarget -> Formatted(CommandNameType.SetTarget, SET_TARGET_FORMAT, command)
        is ImeCommandType.BufferPull -> Formatted(CommandNameType.BufferPull, BUFFER_PULL_FORMAT, command)
        is ImeCommandType.BufferCommit -> Formatted(CommandNameType.BufferCommit, BUFFER_COMMIT_FORMAT, command)
        is ImeCommandType.BufferReset -> Formatted(CommandNameType.BufferReset, BUFFER_RESET_FORMAT, command)
        is ImeCommandType.BufferSelectionSwitchPost ->
            Formatted(CommandNameType.BufferSelectionSwitchPost, BUFFER_SELECTION_SWITCH_POST_FORMAT, command)
        is FindCharCommandType.FindCharNext -> Formatted(CommandNameType.FindCharNext, FIND_CHAR_NEXT_FORMAT, command)
        is FindCharCommandType.FindCharPrev -> Formatted(CommandNameType.FindCharPrev, FIND_CHAR_PREV_FORMAT, command)
        is FindCharCommandType.FindCharEnterNext ->
            Formatted(CommandNameType.FindCharEnterNext, FIND_CHAR_ENTER_NEXT_FORMAT, command)
        is FindCharCommandType.FindCharEnterPrev ->
            Formatted(CommandNameType.FindCharEnterPrev, FIND_CHAR_ENTER_PREV_FORMAT, command)
        is FindCharCommandType.FindCharExit -> Formatted(CommandNameType.FindCharExit, FIND_CHAR_EXIT_FORMAT, command)
        is FindCharCommandType.FindCharReplay ->
            Formatted(CommandNameType.FindCharReplay, FIND_CHAR_REPLAY_FORMAT, command)
    }

    fun write(command: BrickCommandType): String = formatted(command).text()

    fun arguments(command: BrickCommandType): List<CommandArgumentType> = formatted(command).arguments()

    private fun switchLayoutNInvalid(values: String) =
        DisplayText.Resource(Strings.command_switch_layout_n_invalid, listOf(values))

    // Free text is quoted so a space or an empty string can be seen.
    private fun quoted(text: String): String = "\"$text\""

    private class Formatted<T : BrickCommandType>(
        private val name: CommandNameType,
        private val format: CommandFormat<T>,
        private val command: T,
    ) {
        fun text(): String = "\$" + name.name + (format.write(command)?.let { ":$it" } ?: "")

        fun arguments(): List<CommandArgumentType> = format.arguments(command)
    }
}
