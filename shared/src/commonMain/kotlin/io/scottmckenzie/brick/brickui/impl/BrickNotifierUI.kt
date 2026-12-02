package io.scottmckenzie.brick.brickui.impl

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.uilocalization.Localized

@Composable
internal fun BrickNotifierUI(
    message: DisplayText,
    modifier: Modifier = Modifier,
    color: Color,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = Localized.text(message),
            color = color,
            fontSize = 14.sp,
        )
    }
}
