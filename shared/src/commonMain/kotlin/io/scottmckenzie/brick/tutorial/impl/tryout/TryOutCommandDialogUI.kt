package io.scottmckenzie.brick.tutorial.impl.tryout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.command.CommandText
import io.scottmckenzie.brick.command.BrickCommandType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uimarkdown.MarkdownStyles
import io.scottmckenzie.brick.uimarkdown.MarkdownUI

@Composable
internal fun TryOutCommandDialogUI(
    commands: List<BrickCommandType>,
    onClose: () -> Unit,
) {
    val styles = MarkdownStyles.default()
    AlertDialog(
        onDismissRequest = onClose,
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                commands.forEach { command ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(CommandText.emitFull(command), style = styles.heading3, color = styles.accent.color)
                        MarkdownUI(markdown = Localized.text(TryOutCommandReference.of(command)))
                        CommandText.arguments(command).forEach { argument ->
                            Row {
                                Text("-  ", style = styles.listMarker)
                                Text(
                                    buildAnnotatedString {
                                        append("${argument.name}: ")
                                        withStyle(styles.accent) { append(argument.value) }
                                    },
                                    style = styles.paragraph,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(Localized.text(Strings.button_close))
            }
        },
    )
}
