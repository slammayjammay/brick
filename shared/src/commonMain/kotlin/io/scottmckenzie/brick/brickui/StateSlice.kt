package io.scottmckenzie.brick.brickui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.structuralEqualityPolicy
import kotlinx.coroutines.flow.StateFlow

// The part of the flow's value that [select] picks. A composable reading it
// redraws only when that part changes, not on every change to the whole value.
@Composable
fun <T, R> StateFlow<T>.collectSliceAsState(select: (T) -> R): State<R> {
    val whole = collectAsState()
    val currentSelect = rememberUpdatedState(select)
    return remember(whole) {
        derivedStateOf(structuralEqualityPolicy()) { currentSelect.value(whole.value) }
    }
}
