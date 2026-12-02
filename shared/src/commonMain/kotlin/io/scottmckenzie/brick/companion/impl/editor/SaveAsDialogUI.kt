package io.scottmckenzie.brick.companion.impl.editor

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

@Composable
internal fun SaveAsDialogUI(
    prefill: String,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    // The whole name starts selected so typing replaces it.
    var name by remember {
        mutableStateOf(TextFieldValue(prefill, selection = TextRange(0, prefill.length)))
    }
    val focusRequester = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(Localized.text(Strings.editor_save_as_title)) },
        text = {
            // The focus request must live in the same composition as the
            // field it targets. A dialog's content is composed separately
            // from the screen around it, so an effect placed out there can
            // run before the field exists -- and requesting focus on a field
            // that isn't attached yet throws.
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(Localized.text(Strings.editor_save_as_name)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("saveAsNameField"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.text) },
                enabled = name.text.isNotBlank(),
                modifier = Modifier.testTag("saveAsConfirm"),
            ) {
                Text(Localized.text(Strings.button_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(Localized.text(Strings.button_cancel))
            }
        },
    )
}
