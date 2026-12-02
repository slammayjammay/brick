package io.scottmckenzie.brick.companion

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

@Composable
fun SetupStepsUI() {
    Text(
        text = Localized.text(Strings.setup_steps_ios),
        style = MaterialTheme.typography.bodyMedium,
    )
    Button(
        onClick = ::openAppSettings,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(Localized.text(Strings.setup_open_settings))
    }
}

// Opens this app's page in the Settings app, which lists its keyboards.
private fun openAppSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any?>(), completionHandler = null)
}
