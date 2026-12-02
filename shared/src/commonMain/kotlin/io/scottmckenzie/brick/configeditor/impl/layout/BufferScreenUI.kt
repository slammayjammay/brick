package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.LayoutBufferType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

private enum class BufferPickTarget { Start, End }

// Picks a layout's buffer view box by its start and end cells. They are kept
// as picked and only put in order on Apply.
@Composable
internal fun BufferScreenUI(
    layout: PartialLayoutType,
    // [layout] as the keyboard draws it.
    previewLayout: LayoutType,
    onBack: () -> Unit,
    onApply: (LayoutBufferType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var start by remember(layout) {
        mutableStateOf(layout.buffer?.start)
    }
    var end by remember(layout) {
        mutableStateOf(layout.buffer?.end)
    }
    var picking by remember { mutableStateOf<BufferPickTarget?>(null) }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            EditorHeaderUI(
                title = Localized.text(Strings.editor_buffer_title),
                onBack = onBack,
                backTestTag = "layoutBufferEditorBack",
                onApply = {
                    val s = start
                    val e = end
                    val view = if (s != null && e != null) {
                        LayoutBufferType(
                            start = CellPositionType(minOf(s.row, e.row), minOf(s.col, e.col)),
                            end = CellPositionType(maxOf(s.row, e.row), maxOf(s.col, e.col)),
                        )
                    } else {
                        null
                    }
                    onApply(view)
                },
                applyEnabled = (start == null) == (end == null),
                applyTestTag = "layoutBufferEditorApply",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            Text(
                text = Localized.text(Strings.editor_buffer_help),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CellPickerButton(
                    label = Strings.editor_buffer_start,
                    cell = start,
                    onClick = { picking = BufferPickTarget.Start },
                    testTag = "layoutBufferEditorStartCell",
                    modifier = Modifier.weight(1f),
                )
                CellPickerButton(
                    label = Strings.editor_buffer_end,
                    cell = end,
                    onClick = { picking = BufferPickTarget.End },
                    testTag = "layoutBufferEditorEndCell",
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedButton(
                onClick = {
                    start = null
                    end = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("layoutBufferEditorRemove"),
            ) {
                Text(Localized.text(Strings.editor_buffer_remove))
            }
        }
    }

    picking?.let { target ->
        Dialog(
            onDismissRequest = { picking = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.fillMaxWidth(0.8f), contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier.testTag("layoutBufferEditorPicker"),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        LayoutPreviewUI(
                            layout = previewLayout,
                            orientation = null,
                            onCellTap = { cell ->
                                when (target) {
                                    BufferPickTarget.Start -> start = cell
                                    BufferPickTarget.End -> end = cell
                                }
                                picking = null
                            },
                            showBuffer = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CellPickerButton(
    label: String,
    cell: CellPositionType?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
    ) {
        val cellText = cell?.let { ConfigToml.cellName(it) } ?: Localized.text(Strings.editor_none)
        Text(Localized.text(label, cellText))
    }
}
