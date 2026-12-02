package io.scottmckenzie.brick.uimarkdown

import androidx.compose.runtime.Composable
import io.scottmckenzie.brick.markdown.MarkdownWidgetReader
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType

// What a widget tag draws. [draw] is only given tags [reader] accepts.
internal class MarkdownWidget(
    reader: MarkdownWidgetReader,
    val draw: @Composable (MarkdownWidgetTagType) -> Unit,
) : MarkdownWidgetReader by reader
