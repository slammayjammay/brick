package io.scottmckenzie.brick.companion.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.companion.impl.ScreenFrameUI
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// [setup] is the platform's own setup steps, shown above the buttons.
@Composable
internal fun HomeScreenUI(
    onTutorialClick: () -> Unit,
    onKeyboardConfigClick: () -> Unit,
    onTryOutClick: () -> Unit,
    onLocalizeClick: () -> Unit,
    setup: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFrameUI(modifier) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = Localized.text(Strings.home_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            setup()
            OutlinedButton(
                onClick = onTutorialClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(Localized.text(Strings.home_tutorial))
            }
            OutlinedButton(
                onClick = onKeyboardConfigClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(Localized.text(Strings.home_edit_keyboard_config))
            }
            OutlinedButton(
                onClick = onTryOutClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(Localized.text(Strings.home_try_out))
            }
            OutlinedButton(
                onClick = onLocalizeClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(Localized.text(Strings.home_localize))
            }
        }
    }
}
