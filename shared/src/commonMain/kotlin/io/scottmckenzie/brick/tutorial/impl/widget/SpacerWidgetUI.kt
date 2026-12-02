package io.scottmckenzie.brick.tutorial.impl.widget

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.markdown.MarkdownWidgetTagType

// The <Spacer size="12"/> markdown widget: empty space the size attribute in dp tall.
@Composable
internal fun SpacerWidgetUI(tag: MarkdownWidgetTagType) {
    Spacer(Modifier.height(SpacerWidgetTag.sizeDp(tag).dp))
}

// Reads a <Spacer size="12"/> markdown tag.
internal object SpacerWidgetTag {
    // The height in dp.
    fun sizeDp(tag: MarkdownWidgetTagType): Float {
        require(tag.values.keys == setOf("size") && tag.flags.isEmpty()) {
            "Spacer needs exactly the attribute size, got values ${tag.values.keys} and flags ${tag.flags}"
        }
        val value = tag.values.getValue("size")
        val size = requireNotNull(value.toFloatOrNull()) { "Spacer size is not a number: $value" }
        require(size.isFinite() && size >= 0f) { "Spacer size must be 0 or more: $value" }
        return size
    }
}
