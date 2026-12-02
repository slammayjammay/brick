package io.scottmckenzie.brick.uidropdown

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

/**
 * A dropdown that lets the user pick any number of [options]. Stateless: the
 * caller owns [selected] and receives the new set from [onSelectedChange] each
 * time a row is toggled. The only internal state is whether the menu is open.
 * With nothing selected the field shows [noneLabel].
 *
 * Built from the same Material3 primitives as [SelectDropdownFieldUI], except each
 * row carries a checkbox and toggling a row leaves the menu open so several
 * options can be picked in one go. The menu closes on an outside tap. The
 * checkbox sits in the row content rather than the [DropdownMenuItem] leadingIcon
 * slot: that slot is sized for a ~24dp icon and clips the checkbox's 48dp touch
 * target.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MultiSelectDropdownFieldUI(
    label: String,
    options: List<String>,
    selected: Set<String>,
    onSelectedChange: (Set<String>) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    noneLabel: String = Localized.text(Strings.dropdown_none),
) {
    var expanded by remember(options) { mutableStateOf(false) }
    val fieldEnabled = enabled && options.isNotEmpty()
    val summary = options.filter { it in selected }.joinToString(", ")

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (fieldEnabled) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = summary.ifEmpty { noneLabel },
            onValueChange = {},
            readOnly = true,
            enabled = fieldEnabled,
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
            options.forEach { option ->
                val checked = option in selected
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Text(option, modifier = Modifier.padding(start = 8.dp))
                        }
                    },
                    onClick = {
                        onSelectedChange(
                            if (checked) selected - option else selected + option,
                        )
                    },
                    modifier = Modifier.testTag("$testTag-option-$option"),
                )
            }
        }
    }
}
