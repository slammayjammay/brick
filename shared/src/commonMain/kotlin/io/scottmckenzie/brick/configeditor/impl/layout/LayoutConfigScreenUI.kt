package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.DisplayModeType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.VibrationSettingType
import io.scottmckenzie.brick.config.VibrationType
import io.scottmckenzie.brick.configeditor.impl.EditTargetType
import io.scottmckenzie.brick.configeditor.impl.EditorHeaderUI
import io.scottmckenzie.brick.configeditor.impl.OrientationLabel
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.DisplayTextException
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uidropdown.SelectDropdownFieldUI
import io.scottmckenzie.brick.uilocalization.Localized

private fun List<String>.replacing(index: Int, value: String): List<String> =
    mapIndexed { i, s -> if (i == index) value else s }

// Edits the global config's or one layout's display mode, gesture, hold,
// repeat, vibrate, overlay and notifier settings.
@Composable
internal fun LayoutConfigScreenUI(
    target: EditTargetType,
    draft: PartialConfigType,
    onApply: (PartialLayoutConfigType) -> Unit,
    onMessage: (DisplayText) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val config = target.configIn(draft) ?: return
    val header = when (target) {
        is EditTargetType.Global -> Localized.text(Strings.editor_other_global_title)
        is EditTargetType.Layout -> Localized.text(Strings.editor_other_layout_title, target.name)
    } + OrientationLabel.suffix(target.orientation)
    var form by remember(config) { mutableStateOf(LayoutConfigForm.of(config)) }

    fun applyEdits() {
        val edited = try {
            form.applyTo(config)
        } catch (e: IllegalArgumentException) {
            onMessage((e as? DisplayTextException)?.text ?: DisplayText.Resource(Strings.editor_invalid_input))
            return
        }
        onApply(edited)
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
                title = header,
                onBack = onBack,
                backTestTag = "layoutMiscEditorBack",
                onApply = ::applyEdits,
                applyTestTag = "layoutMiscEditorApply",
            )

            Text(Localized.text(Strings.editor_other_display_mode), style = MaterialTheme.typography.labelMedium)
            SelectDropdownFieldUI(
                label = Localized.text(Strings.editor_other_mode),
                value = form.displayMode?.configName,
                options = DisplayModeType.entries.map { it.configName },
                onSelect = { picked ->
                    form = form.copy(displayMode = DisplayModeType.entries.firstOrNull { it.configName == picked })
                },
                noneLabel = "",
                testTag = "layoutMiscEditorDisplayMode",
                modifier = Modifier.fillMaxWidth(),
            )

            Text(Localized.text(Strings.editor_other_gesture_threshold), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = form.gestureThreshold,
                onValueChange = { form = form.copy(gestureThreshold = it) },
                label = { Text(Localized.text(Strings.editor_other_threshold_dp)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("layoutMiscEditorGestureThreshold"),
            )

            Text(Localized.text(Strings.editor_other_hold), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = form.holdDelay,
                onValueChange = { form = form.copy(holdDelay = it) },
                label = { Text(Localized.text(Strings.editor_other_delay_ms)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("layoutMiscEditorHoldDelay"),
            )

            Text(Localized.text(Strings.editor_other_repeat), style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.repeatDelay,
                    onValueChange = { form = form.copy(repeatDelay = it) },
                    label = { Text(Localized.text(Strings.editor_other_delay_ms)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorRepeatDelay"),
                )
                OutlinedTextField(
                    value = form.repeatRate,
                    onValueChange = { form = form.copy(repeatRate = it) },
                    label = { Text(Localized.text(Strings.editor_other_rate_ms)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorRepeatRate"),
                )
            }

            Text(Localized.text(Strings.editor_other_vibrate), style = MaterialTheme.typography.labelMedium)
            VibrationNameField(
                value = form.vibrateStart,
                onValueChange = { form = form.copy(vibrateStart = it) },
                label = Localized.text(Strings.editor_other_action_start),
                testTag = "layoutMiscEditorVibrateStart",
            )
            VibrationNameField(
                value = form.vibrateCancel,
                onValueChange = { form = form.copy(vibrateCancel = it) },
                label = Localized.text(Strings.editor_other_action_cancel),
                testTag = "layoutMiscEditorVibrateCancel",
            )
            VibrationNameField(
                value = form.vibrateChoose,
                onValueChange = { form = form.copy(vibrateChoose = it) },
                label = Localized.text(Strings.editor_other_action_choose),
                testTag = "layoutMiscEditorVibrateChoose",
            )

            Text(Localized.text(Strings.editor_other_overlay), style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.overlay[0],
                    onValueChange = { form = form.copy(overlay = form.overlay.replacing(0, it)) },
                    label = { Text(Localized.text(Strings.editor_other_left)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorOverlayLeft"),
                )
                OutlinedTextField(
                    value = form.overlay[1],
                    onValueChange = { form = form.copy(overlay = form.overlay.replacing(1, it)) },
                    label = { Text(Localized.text(Strings.editor_other_top)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorOverlayTop"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.overlay[2],
                    onValueChange = { form = form.copy(overlay = form.overlay.replacing(2, it)) },
                    label = { Text(Localized.text(Strings.editor_other_right)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorOverlayRight"),
                )
                OutlinedTextField(
                    value = form.overlay[3],
                    onValueChange = { form = form.copy(overlay = form.overlay.replacing(3, it)) },
                    label = { Text(Localized.text(Strings.editor_other_bottom)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorOverlayBottom"),
                )
            }

            Text(Localized.text(Strings.editor_other_notifier), style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.notifier[0],
                    onValueChange = { form = form.copy(notifier = form.notifier.replacing(0, it)) },
                    label = { Text(Localized.text(Strings.editor_other_left)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorNotifierLeft"),
                )
                OutlinedTextField(
                    value = form.notifier[1],
                    onValueChange = { form = form.copy(notifier = form.notifier.replacing(1, it)) },
                    label = { Text(Localized.text(Strings.editor_other_top)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorNotifierTop"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = form.notifier[2],
                    onValueChange = { form = form.copy(notifier = form.notifier.replacing(2, it)) },
                    label = { Text(Localized.text(Strings.editor_other_right)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorNotifierRight"),
                )
                OutlinedTextField(
                    value = form.notifier[3],
                    onValueChange = { form = form.copy(notifier = form.notifier.replacing(3, it)) },
                    label = { Text(Localized.text(Strings.editor_other_bottom)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("layoutMiscEditorNotifierBottom"),
                )
            }
            OutlinedTextField(
                value = form.notifierTimeout,
                onValueChange = { form = form.copy(notifierTimeout = it) },
                label = { Text(Localized.text(Strings.editor_other_timeout_ms)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("layoutMiscEditorNotifierTimeout"),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VibrationNameField(
    value: VibrationSettingType?,
    onValueChange: (VibrationSettingType?) -> Unit,
    label: String,
    testTag: String,
) {
    var expanded by remember { mutableStateOf(false) }
    val offLabel = Localized.text(Strings.editor_other_off)
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = when (value) {
                null -> ""
                VibrationSettingType.Off -> offLabel
                is VibrationSettingType.On -> value.vibration.name
            },
            onValueChange = {},
            readOnly = true,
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
            DropdownMenuItem(
                text = { Text("") },
                onClick = {
                    onValueChange(null)
                    expanded = false
                },
                modifier = Modifier.testTag("$testTag-option-unset"),
            )
            DropdownMenuItem(
                text = { Text(offLabel) },
                onClick = {
                    onValueChange(VibrationSettingType.Off)
                    expanded = false
                },
                modifier = Modifier.testTag("$testTag-option-off"),
            )
            VibrationType.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name) },
                    onClick = {
                        onValueChange(VibrationSettingType.On(option))
                        expanded = false
                    },
                    modifier = Modifier.testTag("$testTag-option-${option.name}"),
                )
            }
        }
    }
}
