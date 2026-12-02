package io.scottmckenzie.brick.uitheme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

@Composable
actual fun themeFontFamily(): FontFamily = FontFamily.Default

actual fun monospaceFontFamily(): FontFamily = webMonospaceFont ?: FontFamily.Monospace
