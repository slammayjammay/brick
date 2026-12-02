package io.scottmckenzie.brick.tutorial.impl.tryout

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// A button showing the current mode that switches to the next mode on click.
@Composable
internal fun TryOutModeButtonUI(
    mode: TryOutModeType,
    onSelect: (TryOutModeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = {
            val modes = TryOutModeType.entries
            onSelect(modes[(mode.ordinal + 1) % modes.size])
        },
        modifier = modifier.testTag("tryOutModeButton"),
    ) {
        Text(Localized.text(Strings.tutorial_try_out_mode, Localized.text(mode.label)))
    }
}
