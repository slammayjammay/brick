package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

object GeometryRules {
    // Narrowest the keyboard may be, as a fraction of the screen width.
    const val MIN_WIDTH: Float = 0.01f

    // Shortest the keyboard may be, as a fraction of the screen height.
    const val MIN_HEIGHT: Float = 0.01f

    const val MAX_HEIGHT_PLUS_LIFT: Float = 0.9f

    // Why one of [geometry]'s values is not allowed, or null when every one is.
    fun problem(geometry: PartialGeometryType): DisplayText? {
        val (left, width, height, lift) = geometry
        return when {
            left != null && left !in 0f..1f -> DisplayText.Resource(Strings.config_geometry_left)
            width != null && width !in MIN_WIDTH..1f ->
                DisplayText.Resource(Strings.config_geometry_width, listOf(MIN_WIDTH))
            height != null && height !in MIN_HEIGHT..MAX_HEIGHT_PLUS_LIFT ->
                DisplayText.Resource(Strings.config_geometry_height, listOf(MIN_HEIGHT, MAX_HEIGHT_PLUS_LIFT))
            lift != null && lift !in 0f..MAX_HEIGHT_PLUS_LIFT ->
                DisplayText.Resource(Strings.config_geometry_lift, listOf(MAX_HEIGHT_PLUS_LIFT))
            else -> null
        }
    }

    // Why [geometry]'s values do not fit together, or null when they do.
    fun problem(geometry: GeometryType): DisplayText? = when {
        geometry.left + geometry.width > 1f -> DisplayText.Resource(Strings.config_geometry_left_width)
        geometry.height + geometry.lift > MAX_HEIGHT_PLUS_LIFT ->
            DisplayText.Resource(Strings.config_geometry_height_lift, listOf(MAX_HEIGHT_PLUS_LIFT))
        else -> null
    }

    // The allowed geometry nearest [geometry].
    fun clamp(geometry: GeometryType): GeometryType {
        val d = ConfigDefaults.GEOMETRY
        val width = geometry.width.finiteOr(d.width).coerceIn(MIN_WIDTH, 1f)
        val height = geometry.height.finiteOr(d.height).coerceIn(MIN_HEIGHT, MAX_HEIGHT_PLUS_LIFT)
        val left = geometry.left.finiteOr(d.left).coerceIn(0f, 1f - width)
        val lift = geometry.lift.finiteOr(d.lift).coerceIn(0f, MAX_HEIGHT_PLUS_LIFT - height)
        return GeometryType(left = left, width = width, height = height, lift = lift)
    }

    private fun Float.finiteOr(fallback: Float): Float = if (isFinite()) this else fallback
}
