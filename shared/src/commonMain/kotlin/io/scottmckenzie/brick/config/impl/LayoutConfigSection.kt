package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.GeometryRules
import io.scottmckenzie.brick.config.GridWeightsRules
import io.scottmckenzie.brick.config.LayoutConfigType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.config.PartialLayoutConfigType
import io.scottmckenzie.brick.config.PartialLayoutType
import io.scottmckenzie.brick.localization.DisplayText

internal object LayoutConfigSection {
    // [top] layered over [base]: a value [top] sets wins, one it leaves out
    // comes from [base].
    fun merge(base: PartialLayoutConfigType, top: PartialLayoutConfigType): PartialLayoutConfigType =
        PartialLayoutConfigType(
            displayMode = top.displayMode ?: base.displayMode,
            gestureThreshold = top.gestureThreshold ?: base.gestureThreshold,
            hold = KeyPressSection.mergeHold(base.hold, top.hold),
            repeat = KeyPressSection.mergeRepeat(base.repeat, top.repeat),
            gridWeights = GridWeightsSection.merge(base.gridWeights, top.gridWeights),
            geometry = GeometrySection.merge(base.geometry, top.geometry),
            notifier = NotifierSection.merge(base.notifier, top.notifier),
            overlay = OverlaySection.merge(base.overlay, top.overlay),
            theme = ThemeSection.merge(base.theme, top.theme),
            vibrate = VibrateSection.merge(base.vibrate, top.vibrate),
        )

    // [layout]'s config for [orientation], over [global]'s. Each has its
    // override for [orientation] layered over it; no override applies to a
    // null orientation.
    fun mergedFor(
        layout: PartialLayoutType,
        global: PartialLayoutConfigType,
        globalWhen: Map<OrientationType, PartialLayoutConfigType>,
        orientation: OrientationType?,
    ): PartialLayoutConfigType =
        merge(overriddenFor(global, globalWhen, orientation), overriddenFor(layout.config, layout.configWhen, orientation))

    private fun overriddenFor(
        config: PartialLayoutConfigType,
        overrides: Map<OrientationType, PartialLayoutConfigType>,
        orientation: OrientationType?,
    ): PartialLayoutConfigType = orientation?.let(overrides::get)?.let { merge(config, it) } ?: config

    // Why one of [config]'s values is not allowed, or null when every one is.
    fun problem(config: PartialLayoutConfigType): DisplayText? =
        KeyPressSection.gestureThresholdProblem(config.gestureThreshold)
            ?: KeyPressSection.holdProblem(config.hold)
            ?: KeyPressSection.repeatProblem(config.repeat)
            ?: config.gridWeights?.let(GridWeightsRules::problem)
            ?: config.geometry?.let(GeometryRules::problem)
            ?: config.notifier?.let(NotifierSection::problem)
            ?: config.overlay?.let(OverlaySection::problem)

    // [config], merged from every level, with every value filled in.
    fun resolve(config: PartialLayoutConfigType): LayoutConfigType = LayoutConfigType(
        displayMode = config.displayMode ?: ConfigDefaults.DISPLAY_MODE,
        gestureThreshold = KeyPressSection.resolveGestureThreshold(config.gestureThreshold),
        holdDelayMs = KeyPressSection.resolveHoldDelay(config.hold),
        repeat = KeyPressSection.resolveRepeat(config.repeat, ConfigDefaults.REPEAT),
        notifier = NotifierSection.resolve(config.notifier),
        overlay = OverlaySection.resolve(config.overlay),
        theme = ThemeSection.resolve(config.theme),
        vibrate = VibrateSection.resolve(config.vibrate),
    )
}
