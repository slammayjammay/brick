package io.scottmckenzie.brick.configeditor.impl.command

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.command.CommandNameType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uidropdown.MultiSelectDropdownFieldUI
import io.scottmckenzie.brick.uidropdown.SelectDropdownFieldUI
import io.scottmckenzie.brick.uilocalization.Localized

// The dialog behind CommandListUI's "Add" button: pick a command, fill in
// whatever fields it needs, and Save turns that into a command text row.
@Composable
internal fun AddCommandDialogUI(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val commandOptions = remember { CommandCatalog.order.map { it.name } }
    val groupHeaders = CommandCatalog.headers.entries.associate { (name, title) -> name.name to Localized.text(title) }
    var form by remember { mutableStateOf(AddCommandForm.of(CommandCatalog.order.first())) }
    var errorMessage by remember(form.name) { mutableStateOf<DisplayText?>(null) }
    var showDescription by remember(form.name) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(Localized.text(Strings.editor_command_add_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SelectDropdownFieldUI(
                    label = Localized.text(Strings.editor_command_pick),
                    value = form.name.name,
                    options = commandOptions,
                    allowNone = false,
                    groupHeaders = groupHeaders,
                    onSelect = { selected ->
                        if (selected != null) form = AddCommandForm.of(CommandNameType.valueOf(selected))
                    },
                    testTag = "addCommandDialogCommand",
                )
                form.fields.forEach { field ->
                    CommandFieldRowUI(
                        field = field,
                        value = form.values.getValue(field.key),
                        onValueChange = { form = form.withValue(field.key, it) },
                        testTag = "addCommandDialogField-${field.key}",
                    )
                }
                errorMessage?.let {
                    Text(
                        Localized.text(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    IconButton(
                        onClick = { showDescription = true },
                        modifier = Modifier.testTag("addCommandDialogHelp"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Help,
                            contentDescription = Localized.text(Strings.editor_command_help, form.name.name),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = form.canSave,
                onClick = {
                    try {
                        onSave(form.commandText())
                    } catch (e: Exception) {
                        errorMessage = (e as? DisplayTextException)?.text
                            ?: DisplayText.Resource(Strings.editor_invalid_input)
                    }
                },
                modifier = Modifier.testTag("addCommandDialogSave"),
            ) { Text(Localized.text(Strings.button_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("addCommandDialogCancel")) {
                Text(Localized.text(Strings.button_cancel))
            }
        },
    )

    if (showDescription) {
        AlertDialog(
            onDismissRequest = { showDescription = false },
            title = { Text(form.name.name) },
            text = { Text(Localized.text(CommandCatalog.description(form.name))) },
            confirmButton = {
                TextButton(
                    onClick = { showDescription = false },
                    modifier = Modifier.testTag("addCommandDialogHelpClose"),
                ) { Text(Localized.text(Strings.button_close)) }
            },
        )
    }
}

// Renders whichever widget matches [field]'s kind. This is the one place that
// has to grow when a new CommandFieldType kind is added -- every command's
// dialog spec reuses it as-is.
@Composable
private fun CommandFieldRowUI(
    field: CommandFieldType,
    value: CommandFieldValueType,
    onValueChange: (CommandFieldValueType) -> Unit,
    testTag: String,
) {
    // A field the dialog would refuse to Save while blank is marked with a
    // trailing "*"; every other field is marked "(optional)" instead. Both
    // are derived from the same rule that gates Save, so the marker and the
    // button can never disagree.
    val marker = if (!field.isSatisfiedBy(field.initialValue())) {
        Strings.editor_command_field_required
    } else {
        Strings.editor_command_field_optional
    }
    val label = Localized.text(marker, Localized.text(field.label))

    when (field) {
        is CommandFieldType.StringField -> OutlinedTextField(
            value = (value as CommandFieldValueType.StringValue).text,
            onValueChange = { onValueChange(CommandFieldValueType.StringValue(it)) },
            label = { Text(label) },
            placeholder = { Text(Localized.text(field.placeholder)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
        is CommandFieldType.NumberField -> OutlinedTextField(
            value = (value as CommandFieldValueType.StringValue).text,
            onValueChange = { onValueChange(CommandFieldValueType.StringValue(it)) },
            label = { Text(label) },
            placeholder = { Text(Localized.text(field.placeholder)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
        is CommandFieldType.ChoiceField -> SelectDropdownFieldUI(
            label = label,
            value = (value as CommandFieldValueType.ChoiceValue).selected,
            options = field.options,
            allowNone = false,
            onSelect = { onValueChange(CommandFieldValueType.ChoiceValue(it)) },
            testTag = testTag,
            modifier = Modifier.fillMaxWidth(),
        )
        is CommandFieldType.MultiChoiceField -> MultiSelectDropdownFieldUI(
            label = label,
            options = field.options,
            selected = (value as CommandFieldValueType.MultiChoiceValue).selected,
            onSelectedChange = { onValueChange(CommandFieldValueType.MultiChoiceValue(it)) },
            testTag = testTag,
            modifier = Modifier.fillMaxWidth(),
        )
        is CommandFieldType.GatedMultiChoiceField -> {
            val gatedValue = value as CommandFieldValueType.GatedMultiChoiceValue
            val overridden = gatedValue.selected != null
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        Localized.text(field.toggleLabel),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = overridden,
                        onCheckedChange = { checked ->
                            onValueChange(
                                CommandFieldValueType.GatedMultiChoiceValue(
                                    if (checked) emptySet() else null,
                                ),
                            )
                        },
                        modifier = Modifier.testTag("$testTag-toggle"),
                    )
                }
                MultiSelectDropdownFieldUI(
                    label = label,
                    options = field.options,
                    selected = gatedValue.selected ?: emptySet(),
                    onSelectedChange = { onValueChange(CommandFieldValueType.GatedMultiChoiceValue(it)) },
                    enabled = overridden,
                    testTag = testTag,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
