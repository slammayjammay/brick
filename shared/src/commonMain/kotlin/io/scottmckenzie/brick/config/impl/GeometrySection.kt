package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.ConfigDefaults
import io.scottmckenzie.brick.config.GeometryType
import io.scottmckenzie.brick.config.PartialGeometryType

internal object GeometrySection {
    fun merge(base: PartialGeometryType?, top: PartialGeometryType?): PartialGeometryType? =
        Tables.merge(base, top) { b, t ->
            PartialGeometryType(
                left = t.left ?: b.left,
                width = t.width ?: b.width,
                height = t.height ?: b.height,
                lift = t.lift ?: b.lift,
            )
        }

    fun resolve(geometry: PartialGeometryType?): GeometryType {
        val d = ConfigDefaults.GEOMETRY
        return GeometryType(
            left = geometry?.left ?: d.left,
            width = geometry?.width ?: d.width,
            height = geometry?.height ?: d.height,
            lift = geometry?.lift ?: d.lift,
        )
    }
}
