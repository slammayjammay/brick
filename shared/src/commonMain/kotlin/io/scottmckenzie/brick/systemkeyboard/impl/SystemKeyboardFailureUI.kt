package io.scottmckenzie.brick.systemkeyboard.impl

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uitheme.BrickTheme

// Why there is no keyboard.
@Composable
internal fun SystemKeyboardFailureUI(message: DisplayText) {
    BrickTheme {
        Surface(Modifier.fillMaxWidth()) {
            Text(Localized.text(message), Modifier.padding(16.dp))
        }
    }
}
