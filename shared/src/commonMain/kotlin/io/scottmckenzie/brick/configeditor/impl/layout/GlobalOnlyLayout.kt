package io.scottmckenzie.brick.configeditor.impl.layout

import io.scottmckenzie.brick.config.ConfigResolver
import io.scottmckenzie.brick.config.LayoutResolveResultType
import io.scottmckenzie.brick.config.LayoutType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialLayoutType

// Shows the global config as a keyboard. A null orientation applies no
// override.
internal object GlobalOnlyLayout {
    // A one-key layout with no config of its own.
    fun of(config: PartialConfigType, orientation: OrientationType? = null): LayoutType {
        val layout = PartialLayoutType(name = "global", cells = listOf(listOf(PartialKeyCellType())))
        return when (val resolved = resolve(layout, config, orientation)) {
            is LayoutResolveResultType.Resolved -> resolved.layout
            is LayoutResolveResultType.Failed -> error("global config does not resolve: ${resolved.problem}")
        }
    }



    fun themePreview(
        config: PartialConfigType,
        orientation: OrientationType? = null,
        wantsBuffer: Boolean = false,
    ): LayoutResolveResultType {
        val shown = config.layouts.firstOrNull { wantsBuffer && it.buffer != null }
            ?: config.layouts.first()
        val themeless = shown.copy(
            config = shown.config.copy(theme = null),
            configWhen = shown.configWhen.mapValues { (_, override) -> override.copy(theme = null) },
        )
        return resolve(themeless, config, orientation)
    }

    private fun resolve(layout: PartialLayoutType, config: PartialConfigType, orientation: OrientationType?) =
        ConfigResolver.resolveLayout(layout, config.globalLayoutsConfig, config.globalLayoutsConfigWhen, orientation)
}
