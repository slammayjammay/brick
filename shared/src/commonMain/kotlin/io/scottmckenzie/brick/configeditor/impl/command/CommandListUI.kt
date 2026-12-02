package io.scottmckenzie.brick.configeditor.impl.command

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uireorderlist.ReorderableListUI

// The command text rows of one action, each editable and reorderable, with an
// Add button for building a new row from a form.
@Composable
internal fun CommandListUI(
    commands: List<String>,
    onCommandsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "commandListEditorCommand",
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(Localized.text(Strings.editor_command_list_title), style = MaterialTheme.typography.titleMedium)
        var showAddDialog by remember { mutableStateOf(false) }
        OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}Add"),
        ) {
            Text(Localized.text(Strings.editor_command_list_add))
        }
        if (showAddDialog) {
            AddCommandDialogUI(
                onDismiss = { showAddDialog = false },
                onSave = { command ->
                    onCommandsChange(commands + command)
                    showAddDialog = false
                },
            )
        }
        ReorderableListUI(
            items = commands.withIndex().toList(),
            itemKey = { it.index },
            onReorder = { reordered -> onCommandsChange(reordered.map { it.value }) },
            reorderItemContent = { (_, command) ->
                Text(text = command, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
        ) { (index, command) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { new ->
                        onCommandsChange(commands.toMutableList().also { it[index] = new })
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("$testTagPrefix-$index"),
                )
                IconButton(
                    onClick = {
                        onCommandsChange(commands.toMutableList().also { it.removeAt(index) })
                    },
                    modifier = Modifier.testTag("${testTagPrefix}Remove-$index"),
                ) {
                    Icon(Icons.Default.Close, contentDescription = Localized.text(Strings.editor_command_list_remove))
                }
            }
        }
    }
}
