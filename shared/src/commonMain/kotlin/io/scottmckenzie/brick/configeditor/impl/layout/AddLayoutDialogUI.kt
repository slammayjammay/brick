package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// Picks the layout a new layout copies, if any. [onCreate] gets the picked
// layout's name, or null for a blank layout.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddLayoutDialogUI(
    layoutNames: List<String>,
    onCreate: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var copyFrom by remember { mutableStateOf<String?>(null) }
    val blank = Localized.text(Strings.editor_add_layout_blank)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Localized.text(Strings.editor_add_layout_title)) },
        text = {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
            ) {
                OutlinedTextField(
                    value = copyFrom ?: blank,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(Localized.text(Strings.editor_add_layout_copy_from)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                        .fillMaxWidth()
                        .testTag("addLayoutDialogCopyFromDropdown"),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(blank) },
                        onClick = {
                            copyFrom = null
                            expanded = false
                        },
                        modifier = Modifier.testTag("addLayoutDialogBlankOption"),
                    )
                    layoutNames.forEach { name ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                copyFrom = name
                                expanded = false
                            },
                            modifier = Modifier.testTag("addLayoutDialogLayoutOption-$name"),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(copyFrom) },
                modifier = Modifier.testTag("addLayoutDialogCreate"),
            ) {
                Text(Localized.text(Strings.editor_add_layout_create))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("addLayoutDialogCancel")) {
                Text(Localized.text(Strings.button_cancel))
            }
        },
    )
}
