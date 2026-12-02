package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

private data class OverrideField(
    val name: String,
    val isSet: (PartialLayoutConfigType) -> Boolean,
    val clear: (PartialLayoutConfigType) -> PartialLayoutConfigType,
)

// Named by their keys in the config file, in the order it writes them.
private val OVERRIDE_FIELDS = listOf(
    OverrideField("display_mode", { it.displayMode != null }) { it.copy(displayMode = null) },
    OverrideField("gesture_threshold", { it.gestureThreshold != null }) { it.copy(gestureThreshold = null) },
    OverrideField("hold", { it.hold != null }) { it.copy(hold = null) },
    OverrideField("repeat", { it.repeat != null }) { it.copy(repeat = null) },
    OverrideField("grid_weights", { it.gridWeights != null }) { it.copy(gridWeights = null) },
    OverrideField("geometry", { it.geometry != null }) { it.copy(geometry = null) },
    OverrideField("notifier", { it.notifier != null }) { it.copy(notifier = null) },
    OverrideField("overlay", { it.overlay != null }) { it.copy(overlay = null) },
    OverrideField("theme", { it.theme != null }) { it.copy(theme = null) },
    OverrideField("vibrate", { it.vibrate != null }) { it.copy(vibrate = null) },
)

// Lists the values [override] sets, each with a button to remove it. Nothing
// reaches the caller until Apply, which hands [onApply] the override without
// the removed values; Cancel drops the removals. Apply with nothing removed
// closes like Cancel.
@Composable
internal fun OverridesDialogUI(
    override: PartialLayoutConfigType,
    onApply: (PartialLayoutConfigType) -> Unit,
    onDismiss: () -> Unit,
) {
    var removed by remember { mutableStateOf(emptySet<String>()) }
    val shown = OVERRIDE_FIELDS.filter { it.isSet(override) && it.name !in removed }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(Localized.text(Strings.editor_overrides_dialog_title)) },
        text = {
            if (shown.isEmpty()) {
                Text(Localized.text(Strings.editor_overrides_none))
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    for (field in shown) {
                        OutlinedCard(modifier = Modifier.fillMaxWidth().testTag("override-${field.name}")) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { removed = removed + field.name },
                                    modifier = Modifier.testTag("overrideRemove-${field.name}"),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = Localized.text(Strings.button_remove))
                                }
                                Text(text = field.name, modifier = Modifier.padding(end = 8.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (removed.isEmpty()) {
                        onDismiss()
                    } else {
                        onApply(OVERRIDE_FIELDS.filter { it.name in removed }.fold(override) { config, field -> field.clear(config) })
                    }
                },
                modifier = Modifier.testTag("overridesDialogApply"),
            ) {
                Text(Localized.text(Strings.button_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("overridesDialogCancel")) {
                Text(Localized.text(Strings.button_cancel))
            }
        },
    )
}
