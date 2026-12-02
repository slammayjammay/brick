package io.scottmckenzie.brick.configeditor.impl.cell

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configeditor.impl.command.CommandListUI
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// Edits one gesture binding of a cell. Apply hands the finished binding to
// the caller and Back discards the edits.
@Composable
internal fun ActionScreenUI(
    position: CellPositionType,
    path: GestureType,
    binding: PartialKeybindingType?,
    defaultRepeatDelayMs: Long,
    defaultRepeatRateMs: Long,
    onBack: () -> Unit,
    onApply: (PartialKeybindingType) -> Unit,
    onMessage: (DisplayText) -> Unit,
    modifier: Modifier = Modifier,
) {
    var form by remember(position, path) { mutableStateOf(ActionForm.of(binding)) }

    fun applyAction() {
        val newBinding = try {
            form.toBinding()
        } catch (e: Exception) {
            onMessage((e as? DisplayTextException)?.text ?: DisplayText.Resource(Strings.editor_invalid_input))
            return
        }
        onApply(newBinding)
    }

    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorHeaderUI(
                title = ConfigToml.cellName(position),
                onBack = onBack,
                backTestTag = "cellActionEditorBack",
                onApply = ::applyAction,
                applyTestTag = "cellActionEditorApply",
                titleStyle = MaterialTheme.typography.titleLarge,
            )
            Text(
                ConfigToml.gestureKey(path),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            )
            OutlinedTextField(
                value = form.label,
                onValueChange = { form = form.copy(label = it) },
                label = { Text(Localized.text(Strings.editor_action_label)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cellActionEditorLabel"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(Localized.text(Strings.editor_action_repeat), style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = form.repeatEnabled,
                    onCheckedChange = { form = form.copy(repeatEnabled = it) },
                    modifier = Modifier.testTag("cellActionEditorRepeatToggle"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.repeatDelay,
                    onValueChange = { form = form.copy(repeatDelay = it) },
                    label = { Text(Localized.text(Strings.editor_action_delay_ms, defaultRepeatDelayMs)) },
                    enabled = form.repeatEnabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cellActionEditorRepeatDelay"),
                )
                OutlinedTextField(
                    value = form.repeatRate,
                    onValueChange = { form = form.copy(repeatRate = it) },
                    label = { Text(Localized.text(Strings.editor_action_rate_ms, defaultRepeatRateMs)) },
                    enabled = form.repeatEnabled,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cellActionEditorRepeatRate"),
                )
            }
            CommandListUI(
                commands = form.commands,
                onCommandsChange = { form = form.copy(commands = it) },
                testTagPrefix = "cellActionEditorCommand",
            )
        }
    }
}
