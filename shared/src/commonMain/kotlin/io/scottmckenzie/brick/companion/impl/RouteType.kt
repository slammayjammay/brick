package io.scottmckenzie.brick.companion.impl

import kotlinx.serialization.Serializable

/** Every screen the companion app's nav graph can navigate to. */
@Serializable
internal sealed interface RouteType {
    @Serializable
    data object Home : RouteType

    @Serializable
    data object KeyboardConfig : RouteType

    @Serializable
    data object ConfigEditor : RouteType

    // [sectionId] is the id of the tutorial section to open on.
    @Serializable
    data class Tutorial(val sectionId: String) : RouteType

    @Serializable
    data object Localize : RouteType
}
