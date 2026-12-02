package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// The global config: buttons for its other screens, and a preview of it.
@Composable
internal fun GlobalScreenUI(
    // The global config as a keyboard.
    previewLayout: LayoutType,
    onOpenGeometryDialog: () -> Unit,
    onEditTheme: () -> Unit,
    onEditConfig: () -> Unit,
    onEditOverrides: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ButtonsAbovePreviewUI(previewLayout = previewLayout, orientation = null, modifier = modifier) {
        Text(
            text = Localized.text(Strings.editor_global_config),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        )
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
                        .testTag("configEditorShowGlobalGeometryPreview"),
                ) {
                    Text(Localized.text(Strings.editor_resize_geometry))
                }
                OutlinedButton(
                    onClick = onEditTheme,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("configEditorEditGlobalTheme"),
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
                        .testTag("configEditorEditGlobalConfig"),
                ) {
                    Text(Localized.text(Strings.editor_edit_other_config))
                }
                OutlinedButton(
                    onClick = onEditOverrides,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("configEditorEditGlobalOverrides"),
                ) {
                    Text(Localized.text(Strings.editor_edit_overrides))
                }
            }
        }
    }
}
