package io.scottmckenzie.brick.uidropdown

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// TODO: use this package in the rest of the codebase more. extract shareables
// with the multi-select variation

/**
 * A dropdown that lets the user pick exactly one of [options], or nothing when
 * [allowNone] is true, shown as [noneLabel]. Stateless: the caller owns [value] and receives the new
 * choice from [onSelect]. The only internal state is whether the menu is open.
 *
 * [groupHeaders] optionally splits the open menu into labelled runs. It maps
 * an option to the heading drawn above it, so the caller marks the first
 * option of each run and [options] order decides where the runs fall.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectDropdownFieldUI(
    label: String,
    value: String?,
    options: List<String>,
    onSelect: (String?) -> Unit,
    testTag: String,
    allowNone: Boolean = true,
    noneLabel: String = Localized.text(Strings.dropdown_none),
    groupHeaders: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier,
) {
    var expanded by remember(options) { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (options.isNotEmpty()) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = value ?: noneLabel,
            onValueChange = {},
            readOnly = true,
            enabled = options.isNotEmpty(),
            label = { Text(label) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                .fillMaxWidth()
                .testTag(testTag),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (allowNone) {
                DropdownMenuItem(
                    text = { Text(noneLabel) },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    },
                    modifier = Modifier.testTag("$testTag-option-none"),
                )
            }
            options.forEachIndexed { index, option ->
                groupHeaders[option]?.let { header ->
                    // Space above every heading but the one the menu opens
                    // on, which already sits against the menu's own padding.
                    val leadingGap = if (index > 0 || allowNone) 12.dp else 0.dp
                    Text(
                        header,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = leadingGap)
                            .padding(MenuDefaults.DropdownMenuItemContentPadding),
                    )
                }
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    modifier = Modifier.testTag("$testTag-option-$option"),
                )
            }
        }
    }
}
