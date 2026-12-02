package io.scottmckenzie.brick.companion

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

@Composable
fun SetupStepsUI() {
    val context = LocalContext.current

    Text(
        text = Localized.text(Strings.setup_steps),
        style = MaterialTheme.typography.bodyMedium,
    )
    Button(
        onClick = { openImeSettings(context) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(Localized.text(Strings.setup_enable))
    }
    OutlinedButton(
        onClick = { showImePicker(context) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(Localized.text(Strings.setup_switch))
    }
}

private fun openImeSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private fun showImePicker(context: Context) {
    (context.getSystemService(Context.INPUT_METHOD_SERVICE)
        as InputMethodManager).showInputMethodPicker()
}
