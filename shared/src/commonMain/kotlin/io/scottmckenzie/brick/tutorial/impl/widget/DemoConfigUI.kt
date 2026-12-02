package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.scottmckenzie.brick.config.ConfigType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.savedconfig.ConfigLoadResultType
import io.scottmckenzie.brick.uilocalization.Localized

// [content] on the config [demoConfig] loads, [placeholder] until it loads,
// or the error when it fails.
@Composable
internal fun DemoConfigUI(
    demoConfig: DemoConfig,
    placeholder: @Composable () -> Unit,
    content: @Composable (ConfigType) -> Unit,
) {
    LaunchedEffect(demoConfig) { demoConfig.load() }
    when (val result = demoConfig.result) {
        null -> placeholder()
        is ConfigLoadResultType.Failed -> Text(Localized.text(Strings.tutorial_load_failed, result.message))
        is ConfigLoadResultType.Loaded -> content(result.config)
    }
}
