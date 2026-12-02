package io.scottmckenzie.brick.brickui.impl

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

private const val SIDE = 0.3f
private const val CENTER = 0.4f

private const val CENTER_FONT_SCALE = 0.9f
private const val SIDE_FONT_SCALE = 0.75f

@Composable
internal fun BrickOverlayUI(
    state: BrickOptionsType,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // One line of text fills the height of a center or side cell.
        val centerFontDp = maxHeight.value * CENTER / OverlayLabelFit.LINE_HEIGHT_PER_FONT
        val sideFontDp = maxHeight.value * SIDE / OverlayLabelFit.LINE_HEIGHT_PER_FONT
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrickOverlayUIOption(
                "up", state.up?.label,
                Modifier.fillMaxWidth(SIDE).weight(SIDE),
                sideFontDp, SIDE_FONT_SCALE, color,
            )
            Row(
                modifier = Modifier.fillMaxWidth().weight(CENTER),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrickOverlayUIOption(
                    "left", state.left?.label,
                    Modifier.fillMaxHeight().weight(SIDE),
                    sideFontDp, SIDE_FONT_SCALE, color,
                )
                BrickOverlayUIOption(
                    "center", state.center?.label,
                    Modifier.fillMaxHeight().weight(CENTER),
                    centerFontDp, CENTER_FONT_SCALE, color,
                )
                BrickOverlayUIOption(
                    "right", state.right?.label,
                    Modifier.fillMaxHeight().weight(SIDE),
                    sideFontDp, SIDE_FONT_SCALE, color,
                )
            }
            BrickOverlayUIOption(
                "down", state.down?.label,
                Modifier.fillMaxWidth(SIDE).weight(SIDE),
                sideFontDp, SIDE_FONT_SCALE, color,
            )
        }
    }
}

@Composable
private fun BrickOverlayUIOption(
    tag: String,
    label: String?,
    modifier: Modifier,
    baseFontDp: Float,
    fontScale: Float,
    color: Color,
) {
    val fit = remember(label) { OverlayLabelFit(label.orEmpty()) }
    BoxWithConstraints(
        modifier = modifier
            .testTag("brick-cell-$tag")
            .semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.Center,
    ) {
        // Dp to sp cancels the system font scale, so text doesn't outgrow its cell.
        val fontSize = with(LocalDensity.current) {
            (fit.fontDp(baseFontDp, maxWidth.value, maxHeight.value) * fontScale).dp.toSp()
        }
        Text(
            fit.text,
            color = color,
            fontSize = fontSize,
            lineHeight = OverlayLabelFit.LINE_HEIGHT_PER_FONT.em,
            textAlign = TextAlign.Center,
            softWrap = false,
        )
    }
}
