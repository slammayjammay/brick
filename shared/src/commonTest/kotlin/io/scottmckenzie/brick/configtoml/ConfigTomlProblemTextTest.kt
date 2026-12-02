package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.ConfigPlaceType
import io.scottmckenzie.brick.config.ConfigProblemType
import io.scottmckenzie.brick.config.OrientationType
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.flat
import kotlin.test.Test
import kotlin.test.assertEquals

class ConfigTomlProblemTextTest {
    private fun textAt(place: ConfigPlaceType) = ConfigToml.problemText(ConfigProblemType(place, DisplayText.Plain("broken"))).flat()

    @Test fun `a problem with the whole config has no path`() {
        assertEquals("broken", textAt(ConfigPlaceType.Config))
    }

    @Test fun `the global config and its overrides name their tables`() {
        assertEquals("toml_problem_at(global.layouts_config, broken)", textAt(ConfigPlaceType.GlobalConfig(null)))
        assertEquals(
            "toml_problem_at(global.layouts_config_when.orientation_landscape, broken)",
            textAt(ConfigPlaceType.GlobalConfig(OrientationType.LANDSCAPE)),
        )
    }

    @Test fun `a layout's config and its overrides name their tables`() {
        assertEquals("toml_problem_at(layouts.az.config, broken)", textAt(ConfigPlaceType.LayoutConfig("az", null)))
        assertEquals(
            "toml_problem_at(layouts.az.config_when.orientation_portrait, broken)",
            textAt(ConfigPlaceType.LayoutConfig("az", OrientationType.PORTRAIT)),
        )
    }

    @Test fun `a layout as a whole names the layout and the orientation`() {
        assertEquals("toml_problem_at(layouts.az, broken)", textAt(ConfigPlaceType.Layout("az", null)))
        assertEquals(
            "toml_problem_at(toml_path_for_orientation(layouts.az, orientation_portrait), broken)",
            textAt(ConfigPlaceType.Layout("az", OrientationType.PORTRAIT)),
        )
    }

    @Test fun `a binding names its cell and gesture key`() {
        assertEquals(
            "toml_problem_at(layouts.az.cells.r1c2.up_left, broken)",
            textAt(ConfigPlaceType.Binding("az", 1, 2, listOf(DirectionType.Up, DirectionType.Left))),
        )
    }
}
