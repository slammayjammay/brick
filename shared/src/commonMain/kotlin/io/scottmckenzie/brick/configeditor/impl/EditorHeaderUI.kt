package io.scottmckenzie.brick.configeditor.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// A config editor screen's title, with its Back and Apply buttons when it
// has them.
@Composable
internal fun EditorHeaderUI(
    title: String,
    onBack: (() -> Unit)? = null,
    backTestTag: String? = null,
    onApply: (() -> Unit)? = null,
    applyEnabled: Boolean = true,
    applyTestTag: String? = null,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Weighted so a long title wraps instead of pushing the buttons off.
        Text(text = title, style = titleStyle, modifier = Modifier.weight(1f, fill = false))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                TextButton(
                    onClick = onBack,
                    modifier = backTestTag?.let { Modifier.testTag(it) } ?: Modifier,
                ) {
                    Text(Localized.text(Strings.button_back))
                }
            }
            if (onApply != null) {
                TextButton(
                    onClick = onApply,
                    enabled = applyEnabled,
                    modifier = applyTestTag?.let { Modifier.testTag(it) } ?: Modifier,
                ) {
                    Text(Localized.text(Strings.button_apply))
                }
            }
        }
    }
}
