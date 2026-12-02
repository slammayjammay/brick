package io.scottmckenzie.brick.configeditor.impl.cell

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uidropdown.SelectDropdownFieldUI
import io.scottmckenzie.brick.uilocalization.Localized

private data class CellOption(val position: CellPositionType, val cell: PartialKeyCellType, val text: String)

// Picks a cell from any layout and lists its fields, each of which the user
// can remove before copying.
@Composable
internal fun CopyCellDialogUI(
    allLayouts: Map<String, PartialLayoutType>,
    onDismiss: () -> Unit,
    onConfirm: (CellCopy) -> Unit,
) {
    var selectedLayout by remember { mutableStateOf<String?>(null) }
    var selectedCell by remember { mutableStateOf<CellPositionType?>(null) }

    val cellOptions = selectedLayout
        ?.let { allLayouts[it] }
        ?.cells
        ?.flatMapIndexed { r, rowCells ->
            rowCells.mapIndexedNotNull { c, cell ->
                if (cell.isBlank) return@mapIndexedNotNull null
                val position = CellPositionType(r, c)
                val text = Localized.text(
                    Strings.editor_cell_copy_option,
                    ConfigToml.cellName(position),
                    CellCopy.cellText(cell),
                )
                CellOption(position, cell, text)
            }
        }
        ?: emptyList()
    val source = cellOptions.firstOrNull { it.position == selectedCell }?.cell
    var cellCopy by remember(selectedLayout, selectedCell, source) { mutableStateOf(source?.let(::CellCopy)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .fillMaxHeight(0.7f)
                    .testTag("cellEditorCopyDialog"),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    SelectDropdownFieldUI(
                        label = Localized.text(Strings.editor_cell_copy_layout),
                        value = selectedLayout,
                        options = allLayouts.keys.toList(),
                        onSelect = {
                            selectedLayout = it
                            selectedCell = null
                        },
                        testTag = "cellEditorCopyLayoutDropdown",
                        allowNone = false,
                        noneLabel = "",
                    )
                    SelectDropdownFieldUI(
                        label = Localized.text(Strings.editor_cell_copy_cell),
                        value = cellOptions.firstOrNull { it.position == selectedCell }?.text,
                        options = cellOptions.map { it.text },
                        onSelect = { text -> selectedCell = cellOptions.firstOrNull { it.text == text }?.position },
                        testTag = "cellEditorCopyCellDropdown",
                        allowNone = false,
                        noneLabel = "",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 16.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        cellCopy?.let { current ->
                            for (field in current.fields) {
                                CopyFieldItem(
                                    text = copyFieldText(field, current.source),
                                    actionLabel = (field as? CellCopy.Field.Gesture)
                                        ?.let { current.source.gestures[it.path]?.label }
                                        .orEmpty(),
                                    tag = copyFieldTag(field),
                                    onRemove = { cellCopy = current.remove(field) },
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                    ) {
                        TextButton(onClick = onDismiss, modifier = Modifier.testTag("cellEditorCopyCancel")) {
                            Text(Localized.text(Strings.button_cancel))
                        }
                        TextButton(
                            onClick = { cellCopy?.let(onConfirm) },
                            enabled = cellCopy?.fields?.isNotEmpty() == true,
                            modifier = Modifier.testTag("cellEditorCopyConfirm"),
                        ) {
                            Text(Localized.text(Strings.editor_cell_copy_confirm))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun copyFieldText(field: CellCopy.Field, source: PartialKeyCellType): String = when (field) {
    CellCopy.Field.Name -> Localized.text(Strings.editor_cell_copy_name, source.name.orEmpty())
    CellCopy.Field.Label -> Localized.text(Strings.editor_cell_copy_label, source.label.orEmpty())
    is CellCopy.Field.Gesture -> ConfigToml.gestureKey(field.path)
}

private fun copyFieldTag(field: CellCopy.Field): String = when (field) {
    CellCopy.Field.Name -> "name"
    CellCopy.Field.Label -> "label"
    is CellCopy.Field.Gesture -> "gesture-${ConfigToml.gestureKey(field.path)}"
}

@Composable
private fun CopyFieldItem(
    text: String,
    actionLabel: String,
    tag: String,
    onRemove: () -> Unit,
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth().testTag("cellEditorCopyField-$tag")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("cellEditorCopyRemove-$tag"),
            ) {
                Icon(Icons.Filled.Close, contentDescription = Localized.text(Strings.button_remove))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp, end = 16.dp),
            ) {
                Text(
                    text = text,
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
}
