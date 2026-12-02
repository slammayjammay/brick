package io.scottmckenzie.brick.config

data class PartialLayoutConfigType(
    val displayMode: DisplayModeType? = null,
    val gestureThreshold: Int? = null,
    val hold: PartialHoldType? = null,
    val repeat: PartialRepeatType? = null,
    val gridWeights: PartialGridWeightsType? = null,
    val geometry: PartialGeometryType? = null,
    val notifier: PartialLayoutNotifierType? = null,
    val overlay: PartialLayoutOverlayType? = null,
    val theme: PartialLayoutThemeType? = null,
    val vibrate: PartialLayoutVibrateType? = null,
)
