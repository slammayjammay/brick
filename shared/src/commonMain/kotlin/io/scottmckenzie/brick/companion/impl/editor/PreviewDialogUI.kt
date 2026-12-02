package io.scottmckenzie.brick.companion.impl.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

@Composable
internal fun PreviewDialogUI(onClose: () -> Unit, onClearPreview: () -> Unit) {
    val initialText = Localized.text(Strings.editor_preview_text)
    var text by remember {
        mutableStateOf(TextFieldValue(initialText, selection = TextRange(initialText.length)))
    }
    val focusRequester = remember { FocusRequester() }

    Dialog(onDismissRequest = onClose) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Same reason as the save dialog: the focus request has to be
                // inside the dialog's own composition, next to the field.
                LaunchedEffect(Unit) {
                    focusRequester.requestFocus()
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        Localized.text(Strings.editor_preview_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("previewClose"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = Localized.text(Strings.button_close))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // A scratchpad for users to test out their edited config.
                // Auto-focusing the field is what makes the system keyboard
                // load the previewed config.
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("previewTextField"),
                    minLines = 5,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onClearPreview,
                    modifier = Modifier
                        .align(Alignment.End)
                        .testTag("previewClear"),
                ) {
                    Text(Localized.text(Strings.editor_preview_clear))
                }
            }
        }
    }
}
