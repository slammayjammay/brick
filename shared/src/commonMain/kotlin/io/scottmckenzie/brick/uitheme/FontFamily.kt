package io.scottmckenzie.brick.uitheme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

@Composable
expect fun themeFontFamily(): FontFamily

expect fun monospaceFontFamily(): FontFamily
