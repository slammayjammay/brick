package io.scottmckenzie.brick.configeditor.impl.cell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.scottmckenzie.brick.config.LayoutConfigType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.uilocalization.Localized
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// A hold is recorded once the pause and the fill have both passed.
private const val HOLD_PAUSE_BEFORE_ANIMATION_MS = 300L

// unrelated to keyboard config's hold delay. this is a separate longer value
// used only to confirm a user definitely intends to indicate a hold.
private const val HOLD_ANIMATION_DURATION_MS = 1500

private val HOLD_PROGRESS_COLOR = Color(0xFF4A148C)
private val HOLD_COMPLETE_COLOR = Color(0xFF1B5E20)

// A dialog hosting a single cell that records a gesture path to bind. It never
// runs commands. The cell uses the layout's theme and gesture threshold so the
// detected directions match the real cell.
@Composable
internal fun GestureRecordDialogUI(
    layoutConfig: LayoutConfigType,
    onDismiss: () -> Unit,
    onContinue: (GestureType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var recordedPath by remember { mutableStateOf<GestureType?>(null) }
    // The path as it is being drawn, for the label.
    var displayPath by remember { mutableStateOf<GestureType?>(null) }
    val theme = layoutConfig.theme
    val gestureThreshold = layoutConfig.gestureThreshold

    // Restarted on each new rest (down, or a new segment), reset when the
    // gesture ends.
    val coroutineScope = rememberCoroutineScope()
    var holdAnimationJob by remember { mutableStateOf<Job?>(null) }
    val holdFraction = remember { Animatable(0f) }
    var holdComplete by remember { mutableStateOf(false) }

    fun restartHoldIndicator() {
        holdAnimationJob?.cancel()
        holdComplete = false
        holdAnimationJob = coroutineScope.launch {
            holdFraction.snapTo(0f)
            delay(HOLD_PAUSE_BEFORE_ANIMATION_MS)
            holdFraction.animateTo(1f, tween(HOLD_ANIMATION_DURATION_MS, easing = LinearEasing))
            holdComplete = true
        }
    }

    fun resetHoldIndicator() {
        holdAnimationJob?.cancel()
        holdAnimationJob = null
        holdComplete = false
        coroutineScope.launch { holdFraction.snapTo(0f) }
        displayPath = recordedPath
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .fillMaxHeight(0.7f)
                    .testTag("gestureInputPrompt"),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("gestureInputPromptClose"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = Localized.text(Strings.button_close))
                    }
                    val path = displayPath
                    val noneText = Localized.text(Strings.editor_none)
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                append(if (path == null) noneText else ConfigToml.gestureKey(path))
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState())
                            .testTag("gestureInputPromptText"),
                    )
                    GestureRecorderUI(
                        label = Localized.text(Strings.editor_gesture_perform),
                        gestureThresholdDp = gestureThreshold.toFloat(),
                        holdDelayMs = HOLD_PAUSE_BEFORE_ANIMATION_MS + HOLD_ANIMATION_DURATION_MS,
                        theme = theme,
                        onGesture = { path ->
                            recordedPath = path
                            displayPath = path
                        },
                        onPauseStart = ::restartHoldIndicator,
                        onGestureEnd = ::resetHoldIndicator,
                        onPathUpdate = { path -> displayPath = path },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(top = 16.dp)
                            .testTag("gestureInputPromptKeyboard"),
                    )
                    HoldIndicatorUI(
                        fraction = holdFraction.value,
                        complete = holdComplete,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 16.dp)
                            .testTag("gestureInputPromptHoldIndicator"),
                    )
                    Button(
                        onClick = { recordedPath?.let(onContinue) },
                        enabled = recordedPath != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                            .testTag("gestureInputPromptContinue"),
                    ) {
                        Text(Localized.text(Strings.editor_gesture_continue))
                    }
                }
            }
        }
    }
}

// A bar that fills with [fraction] and turns green once the hold is recorded.
@Composable
private fun HoldIndicatorUI(
    fraction: Float,
    complete: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val fillColor = if (complete) HOLD_COMPLETE_COLOR else HOLD_PROGRESS_COLOR
    Box(
        modifier = modifier
            .width(120.dp)
            .height(40.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(if (complete) 1f else fraction.coerceIn(0f, 1f))
                .background(fillColor),
        )
        Text(Localized.text(Strings.editor_gesture_hold), color = if (complete) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
