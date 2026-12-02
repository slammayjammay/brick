package io.scottmckenzie.brick.uimarkdown.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.markdown.MarkdownBlockType
import io.scottmckenzie.brick.uimarkdown.MarkdownStylesType
import io.scottmckenzie.brick.uimarkdown.MarkdownWidget

@Composable
internal fun MarkdownBlocksUI(
    blocks: List<MarkdownBlockType>,
    styles: MarkdownStylesType,
    styler: MarkdownTextStyler,
    widgets: Map<String, MarkdownWidget>,
    placements: HeadingPlacements,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlockType.Heading ->
                    Text(
                        remember(block.text, styler) { styler.style(block.text) },
                        style = styles.heading(block.level),
                        modifier = Modifier.onGloballyPositioned { placements.headingPlaced(block.anchor, it) },
                    )
                is MarkdownBlockType.Paragraph ->
                    Text(remember(block.text, styler) { styler.style(block.text) }, style = styles.paragraph)
                is MarkdownBlockType.CodeBlock -> MarkdownCodeBlockUI(block, styles)
                is MarkdownBlockType.ListBlock -> MarkdownListUI(block, styles, styler, widgets, placements)
                is MarkdownBlockType.Widget -> widgets.getValue(block.widget.name).draw(block.widget)
            }
        }
    }
}

@Composable
private fun MarkdownCodeBlockUI(block: MarkdownBlockType.CodeBlock, styles: MarkdownStylesType) {
    Text(
        block.code,
        style = styles.code.copy(fontFamily = FontFamily.Monospace),
        softWrap = false,
        modifier = Modifier
            .fillMaxWidth()
            .background(styles.codeBackground, MaterialTheme.shapes.small)
            .horizontalScroll(rememberScrollState())
            .padding(8.dp),
    )
}

@Composable
private fun MarkdownListUI(
    list: MarkdownBlockType.ListBlock,
    styles: MarkdownStylesType,
    styler: MarkdownTextStyler,
    widgets: Map<String, MarkdownWidget>,
    placements: HeadingPlacements,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        list.items.forEach { item ->
            Row {
                Text("${item.marker}  ", style = styles.listMarker)
                MarkdownBlocksUI(item.blocks, styles, styler, widgets, placements)
            }
        }
    }
}

private fun MarkdownStylesType.heading(level: Int): TextStyle = when (level) {
    1 -> heading1
    2 -> heading2
    else -> heading3
}
