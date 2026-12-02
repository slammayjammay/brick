package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// One layout: buttons for its other screens, and a preview whose cells open
// the cell screen when tapped.
@Composable
internal fun LayoutScreenUI(
    name: String,
    layout: PartialLayoutType,
    // [layout] as the keyboard draws it.
    previewLayout: LayoutType,
    onEditTheme: () -> Unit,
    onEditConfig: () -> Unit,
    onEditOverrides: () -> Unit,
    onEditBuffer: () -> Unit,
    onEditGrid: () -> Unit,
    onOpenGeometryDialog: () -> Unit,
    onCellTap: (CellPositionType) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    ButtonsAbovePreviewUI(
        previewLayout = previewLayout,
        orientation = null,
        onCellTap = onCellTap,
        modifier = modifier,
    ) {
        Text(
            text = Localized.text(Strings.editor_layout_title, name),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 8.dp, end = 20.dp),
        ) {
            OutlinedButton(
                onClick = { showRenameDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("configEditorRenameLayout-$name"),
            ) {
                Text(Localized.text(Strings.editor_layout_rename))
            }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("configEditorDeleteLayout-$name"),
            ) {
                Text(Localized.text(Strings.button_delete))
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 8.dp, end = 20.dp),
        ) {
            OutlinedButton(
                onClick = onEditGrid,
                modifier = Modifier
                    .weight(1f)
                    .testTag("configEditorEditGrid-$name"),
            ) {
                Text(Localized.text(Strings.editor_edit_grid))
            }
            OutlinedButton(
                onClick = onEditBuffer,
                modifier = Modifier
                    .weight(1f)
                    .testTag("configEditorEditBuffer-$name"),
            ) {
                Text(Localized.text(Strings.editor_edit_buffer))
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onOpenGeometryDialog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("configEditorShowGeometryPreview-$name"),
                ) {
                    Text(Localized.text(Strings.editor_resize_geometry))
                }
                OutlinedButton(
                    onClick = onEditTheme,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("configEditorEditLayoutTheme-$name"),
                ) {
                    Text(Localized.text(Strings.editor_edit_theme))
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onEditConfig,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("configEditorEditLayoutConfig-$name"),
                ) {
                    Text(Localized.text(Strings.editor_edit_other_config))
                }
                OutlinedButton(
                    onClick = onEditOverrides,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("configEditorEditLayoutOverrides-$name"),
                ) {
                    Text(Localized.text(Strings.editor_edit_overrides))
                }
            }
        }
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(Localized.text(Strings.editor_layout_rename_title)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(Localized.text(Strings.editor_layout_name)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("configEditorRenameLayoutField"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(newName)
                        showRenameDialog = false
                    },
                    enabled = newName.isNotBlank(),
                    modifier = Modifier.testTag("configEditorRenameLayoutConfirm"),
                ) {
                    Text(Localized.text(Strings.button_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(Localized.text(Strings.button_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(Localized.text(Strings.editor_layout_delete_title)) },
            text = { Text(Localized.text(Strings.editor_layout_delete_text, name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    },
                    modifier = Modifier.testTag("configEditorDeleteLayoutConfirm"),
                ) {
                    Text(Localized.text(Strings.button_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(Localized.text(Strings.button_cancel))
                }
            },
        )
    }
}
