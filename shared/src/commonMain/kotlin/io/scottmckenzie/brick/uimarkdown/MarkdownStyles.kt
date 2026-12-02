package io.scottmckenzie.brick.uimarkdown

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration

internal object MarkdownStyles {
    // The styles drawn from the current Material theme. Callers that want
    // something different copy these and change what they need.
    @Composable
    fun default(): MarkdownStylesType {
        val typography = MaterialTheme.typography
        return MarkdownStylesType(
            heading1 = typography.headlineMedium,
            heading2 = typography.headlineSmall,
            heading3 = typography.titleLarge,
            paragraph = typography.bodyLarge,
            listMarker = typography.bodyLarge,
            code = typography.bodyLarge,
            codeBackground = MaterialTheme.colorScheme.surfaceVariant,
            link = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
            accent = SpanStyle(color = MaterialTheme.colorScheme.tertiary),
        )
    }
}
