package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.configeditor.impl.EditTargetType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uidropdown.SelectDropdownFieldUI
import io.scottmckenzie.brick.uilocalization.Localized

// The override [target] names, picked from a dropdown: buttons for the screens
// that edit it and a dialog listing what it sets, above a preview of
// [previewLayout]. [onRemove] gets the override without the values the dialog
// removed.
@Composable
internal fun OverridesScreenUI(
    target: EditTargetType,
    draft: PartialConfigType,
    // [target]'s layout as the keyboard draws it in that orientation.
    previewLayout: LayoutType,
    onPickOrientation: (OrientationType) -> Unit,
    onOpenGeometryDialog: () -> Unit,
    onEditTheme: () -> Unit,
    onEditConfig: () -> Unit,
    onRemove: (PartialLayoutConfigType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val override = target.configIn(draft) ?: return
    val title = when (target) {
        is EditTargetType.Global -> Localized.text(Strings.editor_overrides_global_title)
        is EditTargetType.Layout -> Localized.text(Strings.editor_overrides_layout_title, target.name)
    }
    var showDialog by remember { mutableStateOf(false) }

    Surface(modifier = modifier.fillMaxSize()) {
        ButtonsAbovePreviewUI(
            previewLayout = previewLayout,
            orientation = target.orientation,
            modifier = Modifier.fillMaxSize(),
        ) {
            EditorHeaderUI(
                title = title,
                onBack = onBack,
                backTestTag = "overridesBack",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            Text(
                text = Localized.text(Strings.editor_overrides_help),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            )
            SelectDropdownFieldUI(
                label = Localized.text(Strings.editor_overrides_pick),
                value = target.orientation?.let(ConfigToml::orientationKey),
                options = OrientationType.entries.map(ConfigToml::orientationKey),
                onSelect = { picked ->
                    OrientationType.entries.firstOrNull { ConfigToml.orientationKey(it) == picked }
                        ?.let(onPickOrientation)
                },
                testTag = "overridesOrientation",
                allowNone = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 24.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onOpenGeometryDialog,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overridesGeometry"),
                    ) {
                        Text(Localized.text(Strings.editor_resize_geometry))
                    }
                    OutlinedButton(
                        onClick = onEditTheme,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overridesTheme"),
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
                            .testTag("overridesConfig"),
                    ) {
                        Text(Localized.text(Strings.editor_edit_other_config))
                    }
                    OutlinedButton(
                        onClick = { showDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overridesSee"),
                    ) {
                        Text(Localized.text(Strings.editor_overrides_see))
                    }
                }
            }
        }
    }

    if (showDialog) {
        OverridesDialogUI(
            override = override,
            onApply = { remaining ->
                onRemove(remaining)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}
