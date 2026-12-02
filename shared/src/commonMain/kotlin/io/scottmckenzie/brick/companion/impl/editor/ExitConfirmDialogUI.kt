package io.scottmckenzie.brick.companion.impl.editor

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

@Composable
internal fun ExitConfirmDialogUI(
    onExit: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(Localized.text(Strings.editor_exit_confirm_title)) },
        text = { Text(Localized.text(Strings.editor_exit_confirm_text)) },
        confirmButton = {
            TextButton(onClick = onExit) {
                Text(Localized.text(Strings.editor_exit_confirm_exit))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(Localized.text(Strings.button_cancel))
            }
        },
    )
}
