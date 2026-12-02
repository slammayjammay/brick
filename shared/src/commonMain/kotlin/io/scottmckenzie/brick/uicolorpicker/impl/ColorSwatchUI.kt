package io.scottmckenzie.brick.uicolorpicker.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SWATCH_SIZE = 28.dp
private val SWATCH_BORDER = Color(0xFF808080)

@Composable
internal fun ColorSwatchUI(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(SWATCH_SIZE)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, SWATCH_BORDER, CircleShape),
    )
}
