package io.scottmckenzie.brick.companion.impl.localize

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

@Composable
internal fun TranslationProblemsDialogUI(
    problems: List<DisplayText>,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(Localized.text(Strings.localize_problems_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(Localized.text(Strings.localize_problems_text))
                for (problem in problems) Text(Localized.text(problem))
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(Localized.text(Strings.button_close))
            }
        },
    )
}
