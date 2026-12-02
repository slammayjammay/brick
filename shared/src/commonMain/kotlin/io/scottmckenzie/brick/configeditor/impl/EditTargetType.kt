package io.scottmckenzie.brick.configeditor.impl

import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialConfigType
import io.scottmckenzie.brick.config.PartialLayoutConfigType

// The layout config an edit is for: the global config's or one layout's, or
// their override for [orientation].
internal sealed interface EditTargetType {
    // Null is the config itself rather than an override.
    val orientation: OrientationType?

    // This target's config in [config], or null when [config] has no such layout.
    // An override [config] does not have yet is empty.
    fun configIn(config: PartialConfigType): PartialLayoutConfigType?

    // The same config's override for [orientation], or the config itself when null.
    fun withOrientation(orientation: OrientationType?): EditTargetType

    // [config] with this target's config replaced by [layoutConfig]. An empty
    // override is removed rather than kept.
    fun replacedIn(config: PartialConfigType, layoutConfig: PartialLayoutConfigType): PartialConfigType

    data class Global(override val orientation: OrientationType? = null) : EditTargetType {
        override fun withOrientation(orientation: OrientationType?): EditTargetType = copy(orientation = orientation)

        override fun configIn(config: PartialConfigType): PartialLayoutConfigType =
            orientation?.let { config.globalLayoutsConfigWhen[it] ?: PartialLayoutConfigType() }
                ?: config.globalLayoutsConfig

        override fun replacedIn(config: PartialConfigType, layoutConfig: PartialLayoutConfigType): PartialConfigType =
            if (orientation == null) {
                config.copy(globalLayoutsConfig = layoutConfig)
            } else {
                config.copy(globalLayoutsConfigWhen = config.globalLayoutsConfigWhen.overridden(orientation, layoutConfig))
            }
    }

    data class Layout(val name: String, override val orientation: OrientationType? = null) : EditTargetType {
        override fun withOrientation(orientation: OrientationType?): EditTargetType = copy(orientation = orientation)

        override fun configIn(config: PartialConfigType): PartialLayoutConfigType? {
            val layout = config.layoutsByName[name] ?: return null
            return orientation?.let { layout.configWhen[it] ?: PartialLayoutConfigType() } ?: layout.config
        }

        override fun replacedIn(config: PartialConfigType, layoutConfig: PartialLayoutConfigType): PartialConfigType =
            config.copy(
                layouts = config.layouts.map { layout ->
                    when {
                        layout.name != name -> layout
                        orientation == null -> layout.copy(config = layoutConfig)
                        else -> layout.copy(configWhen = layout.configWhen.overridden(orientation, layoutConfig))
                    }
                },
            )
    }
}

private fun Map<OrientationType, PartialLayoutConfigType>.overridden(
    orientation: OrientationType,
    config: PartialLayoutConfigType,
): Map<OrientationType, PartialLayoutConfigType> =
    if (config == PartialLayoutConfigType()) this - orientation else this + (orientation to config)
