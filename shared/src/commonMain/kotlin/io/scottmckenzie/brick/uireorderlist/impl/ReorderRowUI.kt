package io.scottmckenzie.brick.uireorderlist.impl

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized

// The row at [index] of [session]: a card with [content] and, at the end, the
// handle that starts a drag. Where the row sits is decided by the layout
// around it; this only nudges it from there: the dragged row follows the
// pointer, and the others slide one slot to open a gap.
@Composable
internal fun ReorderRowUI(
    index: Int,
    session: ReorderSession<*>,
    content: @Composable () -> Unit,
) {
    val isDragged = session.isDragged(index)
    val isDragging = session.isDragging
    // The animated value only catches up a frame after its target changes.
    // Letting go reorders the rows in that frame, so the shift is ignored
    // below unless a drag is under way, and snaps back to zero meanwhile.
    val shift by animateFloatAsState(
        targetValue = session.shiftSteps(index).toFloat(),
        animationSpec = if (isDragging) spring() else snap(),
    )
    val latestIndex by rememberUpdatedState(index)

    Box(
        modifier = Modifier
            .zIndex(if (isDragged) 1f else 0f)
            .graphicsLayer {
                translationY = when {
                    isDragged -> session.dragOffset()
                    isDragging -> shift * session.rowHeight
                    else -> 0f
                }
            }
            .padding(vertical = 4.dp),
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxSize(),
            elevation = CardDefaults.outlinedCardElevation(defaultElevation = if (isDragged) 8.dp else 0.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                ) {
                    content()
                }
                VerticalDivider()
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pointerInput(session) {
                            detectDragGestures(
                                onDragStart = { session.startDrag(latestIndex) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    session.dragBy(latestIndex, amount.y)
                                },
                                onDragEnd = { session.endDrag(latestIndex) },
                                onDragCancel = { session.cancelDrag(latestIndex) },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.DragHandle, contentDescription = Localized.text(Strings.reorder_drag))
                }
            }
        }
    }
}
