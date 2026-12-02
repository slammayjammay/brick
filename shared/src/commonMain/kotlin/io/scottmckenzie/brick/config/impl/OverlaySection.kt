package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.LayoutOverlayType
import io.scottmckenzie.brick.config.PartialLayoutOverlayType
import io.scottmckenzie.brick.localization.DisplayText

internal object OverlaySection {
    fun merge(base: PartialLayoutOverlayType?, top: PartialLayoutOverlayType?): PartialLayoutOverlayType? =
        Tables.merge(base, top) { b, t -> PartialLayoutOverlayType(position = t.position ?: b.position) }

    fun problem(overlay: PartialLayoutOverlayType): DisplayText? =
        overlay.position?.let { PositionCheck.problem(it, "overlay") }

    fun resolve(overlay: PartialLayoutOverlayType?): LayoutOverlayType =
        LayoutOverlayType(position = overlay?.position ?: ConfigDefaults.OVERLAY.position)
}
