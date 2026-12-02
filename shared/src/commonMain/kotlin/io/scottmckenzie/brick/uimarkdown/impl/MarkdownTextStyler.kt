package io.scottmckenzie.brick.uimarkdown.impl

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import io.scottmckenzie.brick.markdown.MarkdownInlineType

// Turns inline pieces into drawable text. [link] is applied to the text of
// every link and [accent] to accent text. Inline code is drawn on
// [codeBackground]. Clicking a link calls [onLink] with its target.
internal class MarkdownTextStyler(
    private val link: SpanStyle,
    private val accent: SpanStyle,
    codeBackground: Color,
    private val onLink: (String) -> Unit,
) {
    private val code = SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)

    fun style(inlines: List<MarkdownInlineType>): AnnotatedString =
        buildAnnotatedString { appendAll(inlines) }

    private fun AnnotatedString.Builder.appendAll(inlines: List<MarkdownInlineType>) {
        for (inline in inlines) {
            when (inline) {
                is MarkdownInlineType.Text -> append(inline.text)
                is MarkdownInlineType.Italic ->
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { appendAll(inline.children) }
                is MarkdownInlineType.Bold ->
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { appendAll(inline.children) }
                is MarkdownInlineType.Code ->
                    withStyle(code) { append(inline.code) }
                is MarkdownInlineType.Link ->
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = inline.target,
                            styles = TextLinkStyles(link),
                            linkInteractionListener = LinkInteractionListener { onLink(inline.target) },
                        ),
                    ) {
                        appendAll(inline.children)
                    }
                is MarkdownInlineType.Accent -> withStyle(accent) { appendAll(inline.children) }
            }
        }
    }
}
