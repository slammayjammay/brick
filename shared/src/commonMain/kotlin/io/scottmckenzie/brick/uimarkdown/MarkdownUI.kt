package io.scottmckenzie.brick.uimarkdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import io.scottmckenzie.brick.markdown.MarkdownDocument
import io.scottmckenzie.brick.uimarkdown.impl.HeadingPlacements
import io.scottmckenzie.brick.uimarkdown.impl.MarkdownBlocksUI
import io.scottmckenzie.brick.uimarkdown.impl.MarkdownTextStyler

// [widgets] maps each tag name usable in [markdown], e.g. <Name/>, to its
// widget.
// [onLink] receives the target of a clicked [text](target) link as written.
// [onHeadingOffsets] receives each heading's anchor with its distance in
// pixels from the top of this view, and again whenever they change. An anchor
// is the heading text lowercased, with letters, digits and hyphens kept,
// spaces becoming "-", and everything else dropped: "Memorization tips" is
// "memorization-tips".
@Composable
internal fun MarkdownUI(
    markdown: String,
    modifier: Modifier = Modifier,
    styles: MarkdownStylesType = MarkdownStyles.default(),
    widgets: Map<String, MarkdownWidget> = emptyMap(),
    onLink: (String) -> Unit = {},
    onHeadingOffsets: (Map<String, Int>) -> Unit = {},
) {
    val document = remember(markdown, widgets) { MarkdownDocument.parse(markdown, widgets) }
    val currentOnLink by rememberUpdatedState(onLink)
    val styler = remember(styles.link, styles.accent, styles.codeBackground) {
        MarkdownTextStyler(styles.link, styles.accent, styles.codeBackground) { currentOnLink(it) }
    }
    val currentOnHeadingOffsets by rememberUpdatedState(onHeadingOffsets)
    val placements = remember(markdown) { HeadingPlacements { currentOnHeadingOffsets(it) } }
    MarkdownBlocksUI(
        blocks = document.blocks,
        styles = styles,
        styler = styler,
        widgets = widgets,
        placements = placements,
        modifier = modifier.onGloballyPositioned { placements.columnPlaced(it) },
    )
}
