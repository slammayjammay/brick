package io.scottmckenzie.brick.config.impl

import io.scottmckenzie.brick.config.PositionType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings

internal object PositionCheck {
    // Why [position] is not a box inside the keyboard, or null when it is.
    // [owner] is the config table that holds it.
    fun problem(position: PositionType, owner: String): DisplayText? = when {
        listOf(position.left, position.top, position.right, position.bottom).any { it !in 0f..1f } ->
            DisplayText.Resource(Strings.config_position_edges, listOf(owner))
        position.left >= position.right -> DisplayText.Resource(Strings.config_position_left_right, listOf(owner))
        position.top >= position.bottom -> DisplayText.Resource(Strings.config_position_top_bottom, listOf(owner))
        else -> null
    }
}
