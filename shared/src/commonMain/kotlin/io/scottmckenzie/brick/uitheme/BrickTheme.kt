package io.scottmckenzie.brick.uitheme

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFB5A0),
    onPrimary = Color(0xFF5B1A08),
    tertiary = Color(0xFFFCB3C8),
    background = Color(0xFF1A1210),
    onBackground = Color(0xFFF1DFD9),
    surface = Color(0xFF1A1210),
    onSurface = Color(0xFFF1DFD9),
    surfaceVariant = Color(0xFF53433D),
    onSurfaceVariant = Color(0xFFD8C2BA),
    outline = Color(0xFFA08C85),
    outlineVariant = Color(0xFF53433D),
    surfaceContainer = Color(0xFF271D1A),
    surfaceContainerHigh = Color(0xFF322724),
    surfaceContainerHighest = Color(0xFF3D322E),
    error = Color(0xFFFFB2BC),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF9D462F),
    onPrimary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF8A3E5C),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF231A16),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF231A16),
    surfaceVariant = Color(0xFFF5DED5),
    onSurfaceVariant = Color(0xFF53433D),
    outline = Color(0xFF85736C),
    outlineVariant = Color(0xFFD8C2BA),
    surfaceContainer = Color(0xFFFCEAE2),
    surfaceContainerHigh = Color(0xFFF6E4DB),
    surfaceContainerHighest = Color(0xFFF0DED5),
    error = Color(0xFFB3203F),
)

@Composable
fun BrickTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val fontFamily = themeFontFamily()
    val base = Typography()
    MaterialTheme(
        content = content,
        colorScheme = colorScheme,
        typography = Typography(
            displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
            displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
            displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
            titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
            titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
            labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
            labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
            labelSmall = base.labelSmall.copy(fontFamily = fontFamily),
        ),
    )
}
