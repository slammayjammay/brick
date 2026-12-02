package io.scottmckenzie.brick.configeditor.impl.layout

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.LayoutResolveResultType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.configeditor.impl.EditTargetType
import io.scottmckenzie.brick.resizer.KeyboardResizerUI

// Shows [target]'s layout full-screen at true scale, in its own dialog window
// so the keyboard's box is the whole screen, and lets the user drag it into
// place. [onSave] gets [target]'s config with the new geometry. Reset goes
// back to the [saved] values.
@Composable
internal fun GeometryDialogUI(
    target: EditTargetType,
    draft: PartialConfigType,
    saved: PartialConfigType,
    onSave: (PartialLayoutConfigType) -> Unit,
    onCancel: () -> Unit,
) {
    val config = target.configIn(draft) ?: return
    val layout = remember(target, draft) { resolvedTarget(target, draft) } ?: return
    val rowCount = layout.cells.size
    val colCount = layout.cells.first().size
    val savedLayout = remember(target, saved) { resolvedTarget(target, saved) }
    // A layout the saved file does not have takes the saved global geometry.
    val resetGeometry = savedLayout?.geometry ?: GlobalOnlyLayout.of(saved, target.orientation).geometry
    // The saved file's weights, unless the grid has changed shape since it was
    // saved.
    val resetGridWeights = savedLayout?.gridWeights?.takeIf { GridWeightsRules.fits(it, rowCount, colCount) }
        ?: ConfigDefaults.gridWeights(rowCount, colCount)

    Dialog(
        onDismissRequest = onCancel,
        properties = geometryDialogProperties(),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            BoxWithConstraints {
                KeyboardResizerUI(
                    layout = layout,
                    screenHeightDp = maxHeight.value,
                    resetGeometry = resetGeometry,
                    resetGridWeights = resetGridWeights,
                    onSave = { geometry, gridWeights ->
                        onSave(
                            when (target) {
                                // The global config is shown as a one-key layout, so its grid
                                // weights are not the global ones.
                                is EditTargetType.Global -> config.copy(geometry = geometry.toPartial())
                                is EditTargetType.Layout -> config.copy(
                                    geometry = geometry.toPartial(),
                                    gridWeights = gridWeights.toPartial(),
                                )
                            },
                        )
                    },
                    onCancel = onCancel,
                )
            }
        }
    }
}

// The layout [target] resizes in [config], or null when [config] has no such
// layout.
private fun resolvedTarget(target: EditTargetType, config: PartialConfigType): LayoutType? = when (target) {
    is EditTargetType.Global -> GlobalOnlyLayout.of(config, target.orientation)
    is EditTargetType.Layout -> config.layoutsByName[target.name]?.let { resolved(it, config, target.orientation) }
}

private fun resolved(layout: PartialLayoutType, config: PartialConfigType, orientation: OrientationType?): LayoutType =
    when (
        val resolved = ConfigResolver.resolveLayout(
            layout,
            config.globalLayoutsConfig,
            config.globalLayoutsConfigWhen,
            orientation,
        )
    ) {
        is LayoutResolveResultType.Resolved -> resolved.layout
        is LayoutResolveResultType.Failed -> error("editor config does not resolve: ${resolved.problem}")
    }
