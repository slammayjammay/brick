package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.config.GridWeightsType
import io.scottmckenzie.brick.config.PartialLayoutCellsType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.placement.GridPlacement
import io.scottmckenzie.brick.uilocalization.Localized

// Edits a layout's row and column count and moves its cells around. Apply
// hands the new cells and sizes to the caller and Back discards the edits.
@Composable
internal fun GridScreenUI(
    layout: PartialLayoutType,
    global: PartialLayoutConfigType,
    startGridWeights: GridWeightsType,
    onBack: () -> Unit,
    onApply: (PartialLayoutCellsType, GridWeightsType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember(layout) {
        mutableStateOf(GridDraft(cells = layout.cells, gridWeights = startGridWeights))
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            EditorHeaderUI(
                title = Localized.text(Strings.editor_grid_title),
                onBack = onBack,
                backTestTag = "layoutGridEditorBack",
                onApply = { onApply(draft.cells, draft.gridWeights) },
                applyTestTag = "layoutGridEditorApply",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(Localized.text(Strings.editor_grid_rows, draft.cells.size), modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { draft = draft.removeRow() },
                    enabled = draft.cells.size > 1,
                    modifier = Modifier.testTag("layoutGridEditorRemoveRow"),
                ) {
                    Icon(Icons.Default.Remove, contentDescription = Localized.text(Strings.editor_grid_remove_row))
                }
                IconButton(
                    onClick = { draft = draft.addRow() },
                    modifier = Modifier.testTag("layoutGridEditorAddRow"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = Localized.text(Strings.editor_grid_add_row))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(Localized.text(Strings.editor_grid_columns, draft.colCount), modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { draft = draft.removeCol() },
                    enabled = draft.colCount > 1,
                    modifier = Modifier.testTag("layoutGridEditorRemoveCol"),
                ) {
                    Icon(Icons.Default.Remove, contentDescription = Localized.text(Strings.editor_grid_remove_column))
                }
                IconButton(
                    onClick = { draft = draft.addCol() },
                    modifier = Modifier.testTag("layoutGridEditorAddCol"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = Localized.text(Strings.editor_grid_add_column))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                // The draft grid, drawn at the draft weights.
                val preview = rememberDraftPreview(
                    remember(layout, global, draft.cells, draft.gridWeights) {
                        ConfigResolver.resolveLayout(
                            layout.copy(
                                cells = draft.cells,
                                config = layout.config.copy(gridWeights = draft.gridWeights.toPartial()),
                            ),
                            global,
                        )
                    },
                )
                preview.layout?.let { previewLayout ->
                    LayoutPreviewUI(
                        layout = previewLayout,
                        orientation = null,
                        onCellTap = { draft = draft.tap(it) },
                        showBuffer = false,
                    )
                }
                draft.selected?.let { selected ->
                    SelectedCellHighlight(
                        rowCount = draft.cells.size,
                        colCount = draft.colCount,
                        gridWeights = draft.gridWeights,
                        row = selected.row,
                        col = selected.col,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                preview.problem?.let { DraftProblemUI(it, Modifier.align(Alignment.BottomCenter)) }
            }
        }
    }
}

// Outlines the cell at ([row], [col]) of the draft grid drawn under it.
@Composable
private fun SelectedCellHighlight(
    rowCount: Int,
    colCount: Int,
    gridWeights: GridWeightsType,
    row: Int,
    col: Int,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val cell = GridPlacement(
            bodyWidth = maxWidth.value,
            bodyHeight = maxHeight.value,
            rowCount = rowCount,
            colCount = colCount,
            rowWeights = gridWeights.rowWeights,
            colWeights = gridWeights.colWeights,
        ).cell(row, col)
        Box(
            modifier = Modifier
                .offset(x = cell.left.dp, y = cell.top.dp)
                .size(width = (cell.right - cell.left).dp, height = (cell.bottom - cell.top).dp)
                .border(3.dp, MaterialTheme.colorScheme.primary)
                .testTag("layoutGridEditorSelected-$row-$col"),
        )
    }
}
