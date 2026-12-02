package io.scottmckenzie.brick.uimarkdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle

// Text style for each kind of markdown element. [heading3] also covers
// headings deeper than level 3. [code] is drawn in a monospace font
// regardless of its font family. [link] is applied on top of the text style
// of whatever contains the link. [accent] is applied the same way to accent
// text. [codeBackground] sits behind code blocks and inline code.
internal data class MarkdownStylesType(
    val heading1: TextStyle,
    val heading2: TextStyle,
    val heading3: TextStyle,
    val paragraph: TextStyle,
    val listMarker: TextStyle,
    val code: TextStyle,
    val codeBackground: Color,
    val link: SpanStyle,
    val accent: SpanStyle,
)
