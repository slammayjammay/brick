package io.scottmckenzie.brick.configeditor.impl

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// The "Currently editing" dropdown, which picks the screen to show.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditingDropdownUI(
    top: TopScreenType,
    layoutNames: List<String>,
    onPick: (TopScreenType) -> Unit,
    onRawToml: () -> Unit,
    onAddLayout: () -> Unit,
) {
    val label = when (top) {
        is TopScreenType.Layout -> top.name
        TopScreenType.Global -> Localized.text(Strings.editor_global_config)
        TopScreenType.HostFieldRules -> Localized.text(Strings.editor_host_field_detect)
    }
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        TextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = { Text(Localized.text(Strings.editor_currently_editing)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth()
                .testTag("configEditorCurrentlyEditingDropdown"),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(Localized.text(Strings.editor_edit_raw_toml)) },
                onClick = {
                    onRawToml()
                    expanded = false
                },
                modifier = Modifier.testTag("configEditorRawTomlOption"),
            )
            DropdownMenuItem(
                text = { Text(Localized.text(Strings.editor_host_field_detect)) },
                onClick = {
                    onPick(TopScreenType.HostFieldRules)
                    expanded = false
                },
                modifier = Modifier.testTag("configEditorHostFieldDetectOption"),
            )
            DropdownMenuItem(
                text = { Text(Localized.text(Strings.editor_global_config)) },
                onClick = {
                    onPick(TopScreenType.Global)
                    expanded = false
                },
                modifier = Modifier.testTag("configEditorGlobalConfigOption"),
            )
            DropdownMenuSectionHeader(Localized.text(Strings.editor_layout_section))
            layoutNames.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onPick(TopScreenType.Layout(name))
                        expanded = false
                    },
                    contentPadding = SectionItemContentPadding,
                    modifier = Modifier.testTag("configEditorLayoutOption-$name"),
                )
            }
            DropdownMenuItem(
                text = { Text(Localized.text(Strings.editor_add_layout)) },
                onClick = {
                    onAddLayout()
                    expanded = false
                },
                contentPadding = SectionItemContentPadding,
                modifier = Modifier.testTag("configEditorAddLayoutOption"),
            )
        }
    }
}

// Indents the items under a section header relative to the header itself.
private val SectionItemContentPadding = PaddingValues(start = 24.dp, end = 12.dp)

@Composable
private fun DropdownMenuSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(MenuDefaults.DropdownMenuItemContentPadding)
            .padding(vertical = 8.dp),
    )
}
