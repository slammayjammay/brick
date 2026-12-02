package io.scottmckenzie.brick.uireorderlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import io.scottmckenzie.brick.uireorderlist.impl.ReorderDialogUI

/**
 * A vertical list of [items], each drawn by [itemContent], with a Reorder
 * button above it. The caller owns [items]. [itemKey] must be unique per item.
 * Does not scroll; the caller decides that.
 *
 * Reorder opens a dialog where each item is drawn by [reorderItemContent]
 * instead: a smaller version of the item, with no buttons of its own, that
 * the dialog puts a drag handle beside. Applying the dialog calls
 * [onReorder] once with the items in their new order, unless the order did not
 * change. The button is disabled while there is nothing to reorder.
 */
@Composable
internal fun <T> ReorderableListUI(
    items: List<T>,
    itemKey: (T) -> Any,
    onReorder: (List<T>) -> Unit,
    reorderItemContent: @Composable (T) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit,
) {
    var showReorderDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { showReorderDialog = true },
            enabled = items.size >= 2,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(Localized.text(Strings.reorder_open))
        }
        items.forEach { item ->
            key(itemKey(item)) {
                itemContent(item)
            }
        }
    }

    if (showReorderDialog) {
        ReorderDialogUI(
            items = items,
            itemKey = itemKey,
            onCancel = { showReorderDialog = false },
            onApply = { reordered ->
                showReorderDialog = false
                onReorder(reordered)
            },
            itemContent = reorderItemContent,
        )
    }
}
