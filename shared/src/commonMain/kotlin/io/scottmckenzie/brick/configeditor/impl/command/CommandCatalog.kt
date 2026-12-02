package io.scottmckenzie.brick.configeditor.impl.command

import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.DEFAULT_MOVE_Y
import io.scottmckenzie.brick.command.EditTargetType
import io.scottmckenzie.brick.command.FindCharCommandType
import io.scottmckenzie.brick.command.FindCharFlags
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.command.KeyModifiersType
import io.scottmckenzie.brick.configeditor.impl.FormNumbers
import io.scottmckenzie.brick.key.KeyType
import io.scottmckenzie.brick.key.ModifierKeyType
import io.scottmckenzie.brick.localization.Content
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings

// Every command the add-command dialog offers: where it sits in the dropdown,
// what it does, and the fields that build it.
internal object CommandCatalog {
    // Sorted by group, keeping CommandNameType's declaration order within each group.
    val order: List<CommandNameType> = CommandNameType.entries.sortedBy { commandGroup(it).ordinal }

    // Each group's title, keyed by the first command shown under it.
    val headers: Map<CommandNameType, String> = order.groupBy { commandGroup(it) }
        .entries.associate { (group, names) -> names.first() to group.title }

    fun spec(name: CommandNameType): CommandSpecType = when (name) {
        // -- ImeCommandType --
        CommandNameType.Insert -> CommandSpecType(
            fields = listOf(
                CommandFieldType.StringField(
                    key = "text",
                    label = Strings.editor_command_field_text,
                    placeholder = Strings.editor_command_field_text_placeholder,
                    required = true,
                ),
            ),
            build = { values -> ImeCommandType.Insert(values.string("text")) },
        )
        CommandNameType.Backspace -> noFieldsSpec(ImeCommandType.Backspace)
        CommandNameType.Enter -> noFieldsSpec(ImeCommandType.Enter)
        CommandNameType.Tab -> noFieldsSpec(ImeCommandType.Tab)
        CommandNameType.ModifierOn -> CommandSpecType(MODIFIER_CHOICE_FIELDS) { values ->
            ImeCommandType.ModifierOn(buildModifier(values))
        }
        CommandNameType.ModifierOff -> CommandSpecType(MODIFIER_CHOICE_FIELDS) { values ->
            ImeCommandType.ModifierOff(buildModifier(values))
        }
        CommandNameType.Key -> CommandSpecType(KEY_FIELDS) { values ->
            ImeCommandType.Key(buildKeyName(values), buildModifiers(values))
        }
        CommandNameType.KeyOrInsert -> CommandSpecType(KEY_FIELDS) { values ->
            ImeCommandType.KeyOrInsert(buildKeyName(values), buildModifiers(values))
        }
        CommandNameType.ShowImeSwitcher -> noFieldsSpec(ImeCommandType.ShowImeSwitcher)
        CommandNameType.Dismiss -> noFieldsSpec(ImeCommandType.Dismiss)
        CommandNameType.OpenApp -> noFieldsSpec(ImeCommandType.OpenApp)
        CommandNameType.ResizerEnter -> noFieldsSpec(ImeCommandType.ResizerEnter)
        CommandNameType.SelectAllText -> noFieldsSpec(ImeCommandType.SelectAllText)
        CommandNameType.Copy -> noFieldsSpec(ImeCommandType.Copy)
        CommandNameType.Paste -> noFieldsSpec(ImeCommandType.Paste)
        CommandNameType.Undo -> noFieldsSpec(ImeCommandType.Undo)
        CommandNameType.Redo -> noFieldsSpec(ImeCommandType.Redo)
        CommandNameType.UndoLastInsert -> noFieldsSpec(ImeCommandType.UndoLastInsert)
        CommandNameType.SwitchLayout -> CommandSpecType(
            fields = listOf(
                CommandFieldType.StringField(
                    key = "layoutName",
                    label = Strings.editor_command_field_layout_name,
                    placeholder = Strings.editor_command_field_layout_name,
                    required = true,
                ),
                CommandFieldType.NumberField(
                    key = "revertAfter",
                    label = Strings.editor_command_field_revert_after,
                    placeholder = Strings.editor_command_field_revert_after_placeholder,
                    required = false,
                ),
            ),
            build = { values ->
                ImeCommandType.SwitchLayout(
                    values.string("layoutName"),
                    values.string("revertAfter").toOptionalInt(Strings.editor_command_field_revert_after),
                )
            },
        )
        CommandNameType.CursorMove -> CommandSpecType(CURSOR_MOVE_FIELDS) { values ->
            ImeCommandType.CursorMove(
                values.string("x").toRequiredInt(Strings.editor_command_field_x),
                values.string("y").toOptionalInt(Strings.editor_command_field_y) ?: DEFAULT_MOVE_Y,
            )
        }
        CommandNameType.SelectionMoveAnchor -> CommandSpecType(CURSOR_MOVE_FIELDS) { values ->
            ImeCommandType.SelectionMoveAnchor(
                values.string("x").toRequiredInt(Strings.editor_command_field_x),
                values.string("y").toOptionalInt(Strings.editor_command_field_y) ?: DEFAULT_MOVE_Y,
            )
        }
        CommandNameType.SelectionMoveActive -> CommandSpecType(CURSOR_MOVE_FIELDS) { values ->
            ImeCommandType.SelectionMoveActive(
                values.string("x").toRequiredInt(Strings.editor_command_field_x),
                values.string("y").toOptionalInt(Strings.editor_command_field_y) ?: DEFAULT_MOVE_Y,
            )
        }
        CommandNameType.Notify -> CommandSpecType(
            fields = listOf(
                CommandFieldType.StringField(
                    key = "message",
                    label = Strings.editor_command_field_message,
                    placeholder = Strings.editor_command_field_message_placeholder,
                    required = true,
                ),
            ),
            build = { values -> ImeCommandType.Notify(values.string("message")) },
        )
        CommandNameType.SetTarget -> CommandSpecType(listOf(SET_TARGET_FIELD)) { values ->
            val chosen = values.choice("target")
            ImeCommandType.SetTarget(EditTargetType.entries.firstOrNull { it.configName == chosen })
        }
        CommandNameType.BufferPull -> noFieldsSpec(ImeCommandType.BufferPull)
        CommandNameType.BufferCommit -> noFieldsSpec(ImeCommandType.BufferCommit)
        CommandNameType.BufferReset -> noFieldsSpec(ImeCommandType.BufferReset)
        CommandNameType.BufferSelectionSwitchPost -> noFieldsSpec(ImeCommandType.BufferSelectionSwitchPost)

        // -- FindCharCommandType --
        CommandNameType.FindCharNext -> CommandSpecType(FIND_CHAR_TARGET_FIELDS) { values ->
            FindCharCommandType.FindCharNext(buildFindCharTarget(values), buildFindCharFlags(values))
        }
        CommandNameType.FindCharPrev -> CommandSpecType(FIND_CHAR_TARGET_FIELDS) { values ->
            FindCharCommandType.FindCharPrev(buildFindCharTarget(values), buildFindCharFlags(values))
        }
        CommandNameType.FindCharEnterNext ->
            CommandSpecType(listOf(FIND_CHAR_FLAGS_FIELD)) { values ->
                FindCharCommandType.FindCharEnterNext(buildFindCharFlags(values))
            }
        CommandNameType.FindCharEnterPrev ->
            CommandSpecType(listOf(FIND_CHAR_FLAGS_FIELD)) { values ->
                FindCharCommandType.FindCharEnterPrev(buildFindCharFlags(values))
            }
        CommandNameType.FindCharExit -> noFieldsSpec(FindCharCommandType.FindCharExit)
        CommandNameType.FindCharReplay -> noFieldsSpec(FindCharCommandType.FindCharReplay)
    }

    // What each command does, shown from the add-command dialog's "?" button.
    fun description(name: CommandNameType): DisplayText = when (name) {
        CommandNameType.Insert -> Content.commands.insert.short
        CommandNameType.Backspace -> Content.commands.backspace.short
        CommandNameType.Enter -> Content.commands.enter.short
        CommandNameType.Tab -> Content.commands.tab.short
        CommandNameType.SelectAllText -> Content.commands.selectAllText.short
        CommandNameType.Copy -> Content.commands.copy.short
        CommandNameType.Paste -> Content.commands.paste.short
        CommandNameType.Undo -> Content.commands.undo.short
        CommandNameType.Redo -> Content.commands.redo.short
        CommandNameType.CursorMove -> Content.commands.cursorMove.short
        CommandNameType.SelectionMoveAnchor -> Content.commands.selectionMoveAnchor.short
        CommandNameType.SelectionMoveActive -> Content.commands.selectionMoveActive.short
        CommandNameType.UndoLastInsert -> Content.commands.undoLastInsert.short
        CommandNameType.ModifierOn -> Content.commands.modifierOn.short
        CommandNameType.ModifierOff -> Content.commands.modifierOff.short
        CommandNameType.Key -> Content.commands.key.short
        CommandNameType.KeyOrInsert -> Content.commands.keyOrInsert.short
        CommandNameType.ShowImeSwitcher -> Content.commands.showImeSwitcher.short
        CommandNameType.Dismiss -> Content.commands.dismiss.short
        CommandNameType.OpenApp -> Content.commands.openApp.short
        CommandNameType.ResizerEnter -> Content.commands.resizerEnter.short
        CommandNameType.SwitchLayout -> Content.commands.switchLayout.short
        CommandNameType.Notify -> Content.commands.notify.short
        CommandNameType.FindCharNext -> Content.commands.findCharNext.short
        CommandNameType.FindCharPrev -> Content.commands.findCharPrev.short
        CommandNameType.FindCharEnterNext -> Content.commands.findCharEnterNext.short
        CommandNameType.FindCharEnterPrev -> Content.commands.findCharEnterPrev.short
        CommandNameType.FindCharExit -> Content.commands.findCharExit.short
        CommandNameType.FindCharReplay -> Content.commands.findCharReplay.short
        CommandNameType.SetTarget -> Content.commands.setTarget.short
        CommandNameType.BufferPull -> Content.commands.bufferPull.short
        CommandNameType.BufferCommit -> Content.commands.bufferCommit.short
        CommandNameType.BufferReset -> Content.commands.bufferReset.short
        CommandNameType.BufferSelectionSwitchPost -> Content.commands.bufferSelectionSwitchPost.short
    }
}

private enum class CommandGroupType(val title: String) {
    BasicEditing(Strings.editor_command_group_basic_editing),
    KeysWithModifiers(Strings.editor_command_group_keys_with_modifiers),
    Misc(Strings.editor_command_group_misc),
    FindChar(Strings.editor_command_group_find_char),
    Buffer(Strings.editor_command_group_buffer),
}

private fun commandGroup(name: CommandNameType): CommandGroupType = when (name) {
    CommandNameType.Insert -> CommandGroupType.BasicEditing
    CommandNameType.Backspace -> CommandGroupType.BasicEditing
    CommandNameType.Enter -> CommandGroupType.BasicEditing
    CommandNameType.Tab -> CommandGroupType.BasicEditing
    CommandNameType.SelectAllText -> CommandGroupType.BasicEditing
    CommandNameType.Copy -> CommandGroupType.BasicEditing
    CommandNameType.Paste -> CommandGroupType.BasicEditing
    CommandNameType.Undo -> CommandGroupType.BasicEditing
    CommandNameType.Redo -> CommandGroupType.BasicEditing
    CommandNameType.CursorMove -> CommandGroupType.BasicEditing
    CommandNameType.SelectionMoveAnchor -> CommandGroupType.BasicEditing
    CommandNameType.SelectionMoveActive -> CommandGroupType.BasicEditing
    CommandNameType.UndoLastInsert -> CommandGroupType.BasicEditing
    CommandNameType.ModifierOn -> CommandGroupType.KeysWithModifiers
    CommandNameType.ModifierOff -> CommandGroupType.KeysWithModifiers
    CommandNameType.Key -> CommandGroupType.KeysWithModifiers
    CommandNameType.KeyOrInsert -> CommandGroupType.KeysWithModifiers
    CommandNameType.ShowImeSwitcher -> CommandGroupType.Misc
    CommandNameType.Dismiss -> CommandGroupType.Misc
    CommandNameType.OpenApp -> CommandGroupType.Misc
    CommandNameType.ResizerEnter -> CommandGroupType.Misc
    CommandNameType.SwitchLayout -> CommandGroupType.Misc
    CommandNameType.Notify -> CommandGroupType.Misc
    CommandNameType.FindCharNext -> CommandGroupType.FindChar
    CommandNameType.FindCharPrev -> CommandGroupType.FindChar
    CommandNameType.FindCharEnterNext -> CommandGroupType.FindChar
    CommandNameType.FindCharEnterPrev -> CommandGroupType.FindChar
    CommandNameType.FindCharExit -> CommandGroupType.FindChar
    CommandNameType.FindCharReplay -> CommandGroupType.FindChar
    CommandNameType.SetTarget -> CommandGroupType.Buffer
    CommandNameType.BufferPull -> CommandGroupType.Buffer
    CommandNameType.BufferCommit -> CommandGroupType.Buffer
    CommandNameType.BufferReset -> CommandGroupType.Buffer
    CommandNameType.BufferSelectionSwitchPost -> CommandGroupType.Buffer
}

private fun noFieldsSpec(command: BrickCommandType) = CommandSpecType(emptyList()) { command }

private val MODIFIER_OPTION_NAMES: List<String> = ModifierKeyType.entries.map { it.name }

private val KEY_FIELDS = listOf(
    CommandFieldType.StringField(
        key = "key",
        label = Strings.editor_command_field_key,
        placeholder = Strings.editor_command_field_key_placeholder,
        required = true,
    ),
    CommandFieldType.GatedMultiChoiceField(
        key = "modifiers",
        label = Strings.editor_command_field_modifiers,
        toggleLabel = Strings.editor_command_field_modifiers_toggle,
        options = MODIFIER_OPTION_NAMES,
    ),
)

private fun buildKeyName(values: Map<String, CommandFieldValueType>): KeyType =
    CommandText.parseKeyName(values.string("key"))

private fun buildModifiers(values: Map<String, CommandFieldValueType>): KeyModifiersType =
    values.gatedMultiChoice("modifiers")
        ?.let { names -> KeyModifiersType.Exactly(names.map { ModifierKeyType.valueOf(it) }.toSet()) }
        ?: KeyModifiersType.Armed

private val MODIFIER_CHOICE_FIELDS = listOf(
    CommandFieldType.ChoiceField(
        key = "modifier",
        label = Strings.editor_command_field_modifier,
        options = MODIFIER_OPTION_NAMES,
    ),
)

private fun buildModifier(values: Map<String, CommandFieldValueType>): ModifierKeyType =
    ModifierKeyType.valueOf(values.choice("modifier"))

private val CURSOR_MOVE_FIELDS = listOf(
    CommandFieldType.NumberField(
        key = "x",
        label = Strings.editor_command_field_x,
        placeholder = Strings.editor_command_field_x,
        required = true,
    ),
    CommandFieldType.NumberField(
        key = "y",
        label = Strings.editor_command_field_y,
        placeholder = Strings.editor_command_field_y,
        required = false,
        prefill = DEFAULT_MOVE_Y.toString(),
    ),
)

// "toggle" stands for no target, which swaps between the two.
private val SET_TARGET_FIELD = CommandFieldType.ChoiceField(
    key = "target",
    label = Strings.editor_command_field_target,
    options = listOf("toggle") + EditTargetType.entries.map { it.configName },
)

private val FIND_CHAR_FLAGS_FIELD = CommandFieldType.MultiChoiceField(
    key = "flags",
    label = Strings.editor_command_field_flags,
    options = listOf("sameLine", "anyCase"),
)

private val FIND_CHAR_TARGET_FIELDS = listOf(
    CommandFieldType.StringField(
        key = "target",
        label = Strings.editor_command_field_character,
        placeholder = Strings.editor_command_field_character_placeholder,
        required = true,
    ),
    FIND_CHAR_FLAGS_FIELD,
)

private fun buildFindCharTarget(values: Map<String, CommandFieldValueType>): Char {
    val text = values.string("target")
    return text.singleOrNull()
        ?: throw DisplayTextException(DisplayText.Resource(Strings.editor_find_char_target_invalid, listOf(text)))
}

private fun buildFindCharFlags(values: Map<String, CommandFieldValueType>): FindCharFlags {
    val chosen = values.multiChoice("flags")
    return FindCharFlags(sameLine = "sameLine" in chosen, anyCase = "anyCase" in chosen)
}

private fun String.toRequiredInt(field: String): Int = FormNumbers.wholeNumber(this, field).toInt()

private fun String.toOptionalInt(field: String): Int? =
    FormNumbers.optionalWholeNumber(this, field)?.toInt()

// A build lambda only runs on values made from its own command's fields, so
// the value kind at each key always matches the field kind that made it.
private fun Map<String, CommandFieldValueType>.string(key: String): String =
    (getValue(key) as CommandFieldValueType.StringValue).text

private fun Map<String, CommandFieldValueType>.choice(key: String): String =
    (getValue(key) as CommandFieldValueType.ChoiceValue).selected ?: error("no selection for $key")

private fun Map<String, CommandFieldValueType>.multiChoice(key: String): Set<String> =
    (getValue(key) as CommandFieldValueType.MultiChoiceValue).selected

private fun Map<String, CommandFieldValueType>.gatedMultiChoice(key: String): Set<String>? =
    (getValue(key) as CommandFieldValueType.GatedMultiChoiceValue).selected
