package io.scottmckenzie.brick.uireorderlist.impl

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

private val EDGE_SCROLL_ZONE = 56.dp
private val EDGE_SCROLL_SPEED = 500.dp // per second, at the very edge

// A dialog showing every one of [items] as a small row, each with a handle to
// drag it up or down. Nothing reaches the caller until Apply, which hands
// [onApply] all the items in their new order; Cancel, or backing out, drops
// the changes. Apply when the order did not change closes like Cancel.
// [itemContent] draws the inside of one row.
@Composable
internal fun <T> ReorderDialogUI(
    items: List<T>,
    itemKey: (T) -> Any,
    onCancel: () -> Unit,
    onApply: (List<T>) -> Unit,
    itemContent: @Composable (T) -> Unit,
) {
    val scrollState = rememberScrollState()
    val session = remember { ReorderSession(items, itemKey) { scrollState.value } }

    EdgeScrollEffect(session, scrollState)

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.9f),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(Localized.text(Strings.reorder_title), style = MaterialTheme.typography.titleLarge)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 12.dp)
                            .onSizeChanged { session.viewportHeight = it.height.toFloat() }
                            .verticalScroll(scrollState),
                    ) {
                        EqualHeightRowsUI(
                            onRowHeight = { session.rowHeight = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            session.items.forEachIndexed { index, item ->
                                key(itemKey(item)) {
                                    ReorderRowUI(index = index, session = session) {
                                        itemContent(item)
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onCancel) {
                            Text(Localized.text(Strings.button_cancel))
                        }
                        TextButton(
                            onClick = { if (session.hasChanged) onApply(session.items) else onCancel() },
                        ) {
                            Text(Localized.text(Strings.button_apply))
                        }
                    }
                }
            }
        }
    }
}

// While a row is dragged, scrolls [scrollState] every frame by whatever
// [session] asks for.
@Composable
private fun EdgeScrollEffect(session: ReorderSession<*>, scrollState: ScrollState) {
    val density = LocalDensity.current
    val edgeZonePx = with(density) { EDGE_SCROLL_ZONE.toPx() }
    val edgeSpeedPx = with(density) { EDGE_SCROLL_SPEED.toPx() }

    LaunchedEffect(session.isDragging) {
        if (!session.isDragging) return@LaunchedEffect
        var lastFrame = withFrameNanos { it }
        while (session.isDragging) {
            val frame = withFrameNanos { it }
            val seconds = (frame - lastFrame) / 1_000_000_000f
            lastFrame = frame
            val delta = session.edgeScrollDelta(edgeZone = edgeZonePx, maxStep = edgeSpeedPx * seconds)
            if (delta != 0f) scrollState.scrollBy(delta)
        }
    }
}
