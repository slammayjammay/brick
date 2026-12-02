package io.scottmckenzie.brick.resizer.impl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.scottmckenzie.brick.color.toCompose
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.LayoutThemeType
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.placement.KeyboardPlacement
import io.scottmckenzie.brick.uilocalization.Localized
import kotlin.math.roundToInt

/** Height of the exit button bar above the keyboard body; the buttons fill it. */
private const val EXIT_BAR_HEIGHT_DP: Float = 44f

/** Padding above and below the exit buttons, inside the bar. */
private const val EXIT_BAR_VERTICAL_PADDING_DP: Float = 4f

/** Gap between the exit buttons. */
private const val EXIT_BUTTON_SPACING_DP: Float = 2f

// The (cancel) / (save) / (reset weights) exit row, directly above the
// keyboard container whose geometry is [keyboardGeometry], with heights as
// fractions of [screenHeightDp].
@Composable
internal fun ResizerExitBarUI(
    keyboardGeometry: GeometryType,
    screenHeightDp: Float,
    theme: LayoutThemeType,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val placement = KeyboardPlacement(
            left = keyboardGeometry.left,
            width = keyboardGeometry.width,
            height = keyboardGeometry.height,
            lift = keyboardGeometry.lift,
            boxWidthDp = maxWidth.value,
            boxHeightDp = screenHeightDp,
        )
        val containerHeightPx = with(density) { placement.containerHeightDp.dp.toPx() }

        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .offset { IntOffset(0, -containerHeightPx.roundToInt()) },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(EXIT_BAR_HEIGHT_DP.dp)
                    .background(Color.Black)
                    .padding(
                        horizontal = 8.dp,
                        vertical = EXIT_BAR_VERTICAL_PADDING_DP.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(EXIT_BUTTON_SPACING_DP.dp),
                ) {
                    ResizerButton(Localized.text(Strings.resizer_close), Icons.Filled.Close, onCancel, theme)
                    ResizerButton(Localized.text(Strings.resizer_save), Icons.Filled.Check, onSave, theme)
                    ResizerButton("reset", Icons.Filled.RestartAlt, onReset, theme, testTag = "resizer-reset")
                }
            }
        }
    }
}

@Composable
private fun ResizerButton(
    label: String,
    iconVector: ImageVector,
    onClick: () -> Unit,
    theme: LayoutThemeType,
    testTag: String? = null,
) {
    IconButton(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(1f)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        onClick = onClick,
        shape = RectangleShape,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = theme.keyboardBorder.toCompose()
        ),
    ) {
        Icon(
            contentDescription = label,
            imageVector = iconVector,
            tint = Color.White
        )
    }
}
