package io.scottmckenzie.brick.configeditor.impl.cell

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.LayoutConfigType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// Edits one cell: its label, name, and gesture bindings. Editing a binding, or
// recording a gesture with "Add new action", opens the action screen; a
// recorded gesture that is already bound edits that binding. The action
// screen is hosted here so its edits land in this screen's draft, which
// reaches the caller only on Apply.
@Composable
internal fun CellScreenUI(
    position: CellPositionType,
    cell: PartialKeyCellType,
    allLayouts: Map<String, PartialLayoutType>,
    layoutConfig: LayoutConfigType,
    onBack: () -> Unit,
    onApply: (PartialKeyCellType) -> Unit,
    onMessage: (DisplayText) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(position) { mutableStateOf(cell) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var showGestureRecordDialog by remember { mutableStateOf(false) }
    var editingActionPath by remember { mutableStateOf<GestureType?>(null) }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = editingActionPath != null,
        onBackCompleted = { editingActionPath = null },
    )

    val activeActionPath = editingActionPath
    Surface(modifier = modifier.fillMaxSize()) {
        if (activeActionPath != null) {
            ActionScreenUI(
                position = position,
                path = activeActionPath,
                binding = draft.gestures[activeActionPath],
                defaultRepeatDelayMs = layoutConfig.repeat.delayMs,
                defaultRepeatRateMs = layoutConfig.repeat.rateMs,
                onBack = { editingActionPath = null },
                onApply = { newBinding ->
                    draft = draft.copy(gestures = draft.gestures + (activeActionPath to newBinding))
                    editingActionPath = null
                },
                onMessage = onMessage,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                EditorHeaderUI(
                    title = Localized.text(Strings.editor_cell_title, ConfigToml.cellName(position)),
                    onBack = onBack,
                    backTestTag = "cellEditorBack",
                    onApply = { onApply(draft) },
                    applyTestTag = "cellEditorApply",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft.label ?: "",
                        onValueChange = { draft = draft.copy(label = it.ifEmpty { null }) },
                        label = { Text(Localized.text(Strings.editor_cell_label)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cellEditorLabel"),
                    )
                    OutlinedTextField(
                        value = draft.name ?: "",
                        onValueChange = { draft = draft.copy(name = it.ifEmpty { null }) },
                        label = { Text(Localized.text(Strings.editor_cell_name)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cellEditorName"),
                    )
                }
                OutlinedButton(
                    onClick = { showCopyDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("cellEditorCopyFromCell"),
                ) {
                    Text(Localized.text(Strings.editor_cell_copy))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) {
                    OutlinedButton(
                        onClick = { showGestureRecordDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cellEditorAddGesture"),
                    ) {
                        Text(Localized.text(Strings.editor_cell_add_action))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        draft.gestures.keys
                            .sortedWith(compareBy({ it.isNotEmpty() }, { ConfigToml.gestureKey(it) }))
                            .forEach { gesturePath ->
                                GestureListItem(
                                    pathLabel = ConfigToml.gestureKey(gesturePath),
                                    actionLabel = draft.gestures[gesturePath]?.label ?: "",
                                    onEdit = { editingActionPath = gesturePath },
                                    onDelete = {
                                        draft = draft.copy(gestures = draft.gestures.filterKeys { it != gesturePath })
                                    },
                                )
                            }
                    }
                }
            }
        }
    }

    if (showCopyDialog) {
        CopyCellDialogUI(
            allLayouts = allLayouts,
            onDismiss = { showCopyDialog = false },
            onConfirm = { cellCopy ->
                draft = cellCopy.applyTo(draft)
                showCopyDialog = false
            },
        )
    }

    if (showGestureRecordDialog) {
        GestureRecordDialogUI(
            layoutConfig = layoutConfig,
            onDismiss = { showGestureRecordDialog = false },
            onContinue = { path ->
                showGestureRecordDialog = false
                editingActionPath = path
            },
        )
    }
}

@Composable
private fun GestureListItem(
    pathLabel: String,
    actionLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cellEditorGesture-$pathLabel"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.testTag("cellEditorDeleteGesture-$pathLabel"),
            ) {
                Icon(Icons.Filled.Close, contentDescription = Localized.text(Strings.button_delete))
            }
            VerticalDivider()
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("cellEditorEditGesture-$pathLabel"),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = Localized.text(Strings.button_edit))
            }
            VerticalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp, end = 16.dp),
            ) {
                Text(
                    text = pathLabel,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                )
                Box(
                    modifier = Modifier.widthIn(min = 32.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (actionLabel.isNotBlank()) {
                        Text(
                            text = actionLabel,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(Localized.text(Strings.editor_cell_delete_action_title)) },
            text = { Text(Localized.text(Strings.editor_cell_delete_action_text, pathLabel)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    },
                    modifier = Modifier.testTag("cellEditorDeleteGestureConfirm-$pathLabel"),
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
