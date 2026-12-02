package io.scottmckenzie.brick.companion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.uitheme.BrickTheme
import io.scottmckenzie.brick.uitheme.loadWebFonts

private val MAX_WIDTH = 500.dp

// Blank until the fonts load.
@Composable
fun WebAppUI(content: @Composable () -> Unit) {
    val fontFamilyResolver = LocalFontFamilyResolver.current
    var fontsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        loadWebFonts(fontFamilyResolver)
        fontsLoaded = true
    }
    BrickTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.TopCenter) {
                Box(modifier = Modifier.widthIn(max = MAX_WIDTH).fillMaxSize()) {
                    if (fontsLoaded) content()
                }
            }
        }
    }
}
