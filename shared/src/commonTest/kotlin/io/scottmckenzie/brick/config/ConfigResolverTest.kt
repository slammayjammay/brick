package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.color.ColorType
import io.scottmckenzie.brick.configtoml.parseAndResolveOrThrow
import io.scottmckenzie.brick.configtoml.parseOrThrow
import io.scottmckenzie.brick.gesture.DirectionType
import io.scottmckenzie.brick.gesture.GestureType
import io.scottmckenzie.brick.gesture.RepeatType
import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConfigResolverTest {

    // --- geometry ---

    private val globalGeometry = PartialGeometryType(0f, 1f, 0.4f, 0f)
    private val layoutGeometry = PartialGeometryType(0f, 0.9f, 0.4f, 0f)

    private fun geoConfig(geometry: PartialGeometryType? = null) =
        PartialLayoutConfigType(geometry = geometry)

    // A [rows] x [cols] layout of empty keys with [config], resolved over [global].
    private fun resolvedLayout(
        config: PartialLayoutConfigType,
        global: PartialLayoutConfigType = PartialLayoutConfigType(),
        rows: Int = 1,
        cols: Int = 1,
    ): LayoutType {
        val layout = PartialLayoutType(
            name = "a",
            config = config,
            cells = List(rows) { List(cols) { PartialKeyCellType() } },
        )
        return when (val resolved = ConfigResolver.resolveLayout(layout, global)) {
            is LayoutResolveResultType.Resolved -> resolved.layout
            is LayoutResolveResultType.Failed -> throw IllegalArgumentException(resolved.problem.toString())
        }
    }

    private fun mergedGeometry(layout: PartialGeometryType?, global: PartialGeometryType?) =
        resolvedLayout(geoConfig(layout), geoConfig(global)).geometry

    @Test fun `geometry - layout wins over global`() {
        assertEquals(GeometryType(0f, 0.9f, 0.4f, 0f), mergedGeometry(layoutGeometry, globalGeometry))
    }

    @Test fun `geometry - global used when the layout has none`() {
        assertEquals(GeometryType(0f, 1f, 0.4f, 0f), mergedGeometry(null, globalGeometry))
    }

    @Test fun `geometry - a layout only changes the values it sets`() {
        assertEquals(
            GeometryType(0f, 1f, 0.7f, 0f),
            mergedGeometry(PartialGeometryType(height = 0.7f), globalGeometry),
        )
    }

    @Test fun `geometry - a value nothing sets comes from the defaults`() {
        assertEquals(
            ConfigDefaults.GEOMETRY.copy(height = 0.7f),
            mergedGeometry(PartialGeometryType(height = 0.7f), null),
        )
    }

    @Test fun `geometry - resolves to the default when nothing is set`() {
        assertEquals(ConfigDefaults.GEOMETRY, mergedGeometry(null, null))
    }

    // --- grid weights ---

    @Test fun `weights - the layout's own weights are used`() {
        assertEquals(
            GridWeightsType(listOf(0.4f, 0.6f), listOf(0.5f, 0.5f)),
            weightsFor(PartialGridWeightsType(listOf(0.4f, 0.6f), listOf(0.5f, 0.5f)), 2, 2),
        )
    }

    @Test fun `weights - a side the layout leaves out is even`() {
        assertEquals(
            GridWeightsType(listOf(0.4f, 0.6f), listOf(1f / 3, 1f / 3, 1f / 3)),
            weightsFor(PartialGridWeightsType(rowWeights = listOf(0.4f, 0.6f)), 2, 3),
        )
    }

    @Test fun `weights - resolves to even weights for the grid when the layout has none`() {
        assertEquals(ConfigDefaults.gridWeights(2, 3), weightsFor(null, 2, 3))
    }

    @Test fun `weights - a weight under the minimum is raised to it`() {
        val weights = weightsFor(PartialGridWeightsType(rowWeights = listOf(0f, 1f)), 2, 1).rowWeights
        assertTrue(weights[0] >= GridWeightsRules.MIN_WEIGHT, "weights were: $weights")
        assertEquals(1f, weights.sum(), 0.001f)
    }

    private fun weightsFor(weights: PartialGridWeightsType?, rows: Int, cols: Int) =
        resolvedLayout(PartialLayoutConfigType(gridWeights = weights), rows = rows, cols = cols).gridWeights

    // --- resolve ---

    private fun resolve(toml: String, name: String = "a"): LayoutType =
        parseAndResolveOrThrow(toml).layoutsByName.getValue(name)

    // One key whose paths repeat in every way a binding can.
    private val cell = """
        [layouts.a.cells.r0c0]
        center = "x"
        up = { command = "${'$'}Backspace", repeat = true }
        down = { command = "${'$'}Backspace", repeat = { delay = 111 } }
        right = { command = "${'$'}Backspace", repeat = { delay = 5, rate = 6 } }
    """.trimIndent()

    private fun LayoutType.repeatAt(path: GestureType): RepeatType? =
        cells[0][0].gestures.getValue(path).repeat

    private val up = listOf(DirectionType.Up)
    private val down = listOf(DirectionType.Down)
    private val right = listOf(DirectionType.Right)

    @Test fun `resolve - a path with no repeat key does not repeat`() {
        assertNull(resolve(cell).repeatAt(emptyList()))
    }

    @Test fun `resolve - the binding's own repeat values win`() {
        val layout = resolve("""
            [global.layouts_config]
            repeat = { delay = 300, rate = 30 }
        """.trimIndent() + "\n" + cell)
        assertEquals(RepeatType(5, 6), layout.repeatAt(right))
    }

    @Test fun `resolve - a repeat value the binding leaves out comes from the layout, then global`() {
        val layout = resolve("""
            [global.layouts_config]
            repeat = { delay = 300, rate = 30 }
            [layouts.a.config]
            repeat = { rate = 20 }
        """.trimIndent() + "\n" + cell)
        assertEquals(RepeatType(111, 20), layout.repeatAt(down))
        assertEquals(RepeatType(300, 20), layout.repeatAt(up))
        assertEquals(RepeatType(300, 20), layout.config.repeat)
    }

    @Test fun `resolve - a repeat value nothing sets comes from the defaults`() {
        val layout = resolve(cell)
        assertEquals(ConfigDefaults.REPEAT, layout.repeatAt(up))
        assertEquals(RepeatType(111, ConfigDefaults.REPEAT.rateMs), layout.repeatAt(down))
    }

    @Test fun `resolve - threshold and hold come from the layout, then global, then the defaults`() {
        val global = """
            [global.layouts_config]
            gesture_threshold = 30
            hold = { delay = 500 }
            [layouts.a.config]
            gesture_threshold = 40
        """.trimIndent() + "\n" + cell
        assertEquals(40, resolve(global).config.gestureThreshold)
        assertEquals(500L, resolve(global).config.holdDelayMs)
        assertEquals(ConfigDefaults.GESTURE_THRESHOLD_DP, resolve(cell).config.gestureThreshold)
        assertEquals(ConfigDefaults.HOLD_DELAY_MS, resolve(cell).config.holdDelayMs)
    }

    @Test fun `resolve - display mode comes from the layout, then global, then the defaults`() {
        val global = """
            [global.layouts_config]
            display_mode = "docked"
        """.trimIndent() + "\n" + cell
        val layout = """
            [global.layouts_config]
            display_mode = "docked"
            [layouts.a.config]
            display_mode = "floating"
        """.trimIndent() + "\n" + cell
        assertEquals(DisplayModeType.Docked, resolve(global).config.displayMode)
        assertEquals(DisplayModeType.Floating, resolve(layout).config.displayMode)
        assertEquals(ConfigDefaults.DISPLAY_MODE, resolve(cell).config.displayMode)
    }

    @Test fun `resolve - sizes are filled from the config`() {
        val layout = resolve("""
            [global.layouts_config.geometry]
            left = 0.0
            lift = 0.0
            width = 1.0
            height = 0.3
            [layouts.a.config.grid_weights]
            rows = [1.0]
            cols = [1.0]
        """.trimIndent() + "\n" + cell)
        assertEquals(GeometryType(0f, 1f, 0.3f, 0f), layout.geometry)
        assertEquals(GridWeightsType(listOf(1f), listOf(1f)), layout.gridWeights)
    }

    @Test fun `resolve - height plus lift over the cap throws`() {
        val e = assertFailsWith<IllegalArgumentException> {
            resolve("""
                [global.layouts_config.geometry]
                height = 0.6
                lift = 0.35
            """.trimIndent() + "\n" + cell)
        }
        assertTrue(e.message!!.contains("config_geometry_height_lift(0.9)"), "message was: " + e.message)
    }

    @Test fun `resolve - sizes nothing sets come from the defaults`() {
        val layout = resolve(cell)
        assertEquals(ConfigDefaults.GEOMETRY, layout.geometry)
        assertEquals(ConfigDefaults.gridWeights(1, 1), layout.gridWeights)
    }

    @Test fun `resolve - a layout vibrate only changes the values it sets`() {
        val layout = resolve("""
            [global.layouts_config.vibrate]
            action_start = "KeyboardTap"
            [layouts.a.config.vibrate]
            action_choose = "Confirm"
        """.trimIndent() + "\n" + cell)
        assertEquals(LayoutVibrateType(actionStart = VibrationType.KeyboardTap, actionCancel = null, actionChoose = VibrationType.Confirm), layout.config.vibrate)
    }

    @Test fun `resolve - an empty vibration name turns off the one global sets`() {
        val layout = resolve("""
            [global.layouts_config.vibrate]
            action_start = "KeyboardTap"
            action_choose = "Confirm"
            [layouts.a.config.vibrate]
            action_start = ""
        """.trimIndent() + "\n" + cell)
        assertEquals(LayoutVibrateType(actionStart = null, actionCancel = null, actionChoose = VibrationType.Confirm), layout.config.vibrate)
    }

    @Test fun `resolve - a layout notifier only changes the values it sets`() {
        val layout = resolve("""
            [global.layouts_config.notifier]
            timeout = 900
            [layouts.a.config.notifier]
            position = [0.0, 0.5, 1.0, 1.0]
        """.trimIndent() + "\n" + cell)
        assertEquals(LayoutNotifierType(PositionType(0f, 0.5f, 1f, 1f), 900), layout.config.notifier)
    }

    @Test fun `resolve - a layout theme only changes the colors it sets`() {
        val layout = resolve("""
            [global.layouts_config.theme]
            key_bg = "#111111ff"
            key_fg = "#222222ff"
            [layouts.a.config.theme]
            key_fg = "#333333ff"
        """.trimIndent() + "\n" + cell)
        assertEquals(
            ConfigDefaults.THEME.copy(keyBg = ColorType(0x111111ffu), keyFg = ColorType(0x333333ffu)),
            layout.config.theme,
        )
    }

    @Test fun `resolve - an empty layout overlay keeps global's position`() {
        val layout = resolve("""
            [global.layouts_config.overlay]
            position = [0.1, 0.1, 0.5, 0.5]
            [layouts.a.config.overlay]
        """.trimIndent() + "\n" + cell)
        assertEquals(LayoutOverlayType(PositionType(0.1f, 0.1f, 0.5f, 0.5f)), layout.config.overlay)
    }

    @Test fun `resolve - with no layout table, global's table is used`() {
        val layout = resolve("""
            [global.layouts_config.theme]
            key_bg = "#111111ff"
            [global.layouts_config.overlay]
            position = [0.1, 0.1, 0.5, 0.5]
            [global.layouts_config.vibrate]
            action_start = "KeyboardTap"
        """.trimIndent() + "\n" + cell)
        assertEquals(ConfigDefaults.THEME.copy(keyBg = ColorType(0x111111ffu)), layout.config.theme)
        assertEquals(LayoutOverlayType(PositionType(0.1f, 0.1f, 0.5f, 0.5f)), layout.config.overlay)
        assertEquals(LayoutVibrateType(actionStart = VibrationType.KeyboardTap, actionCancel = null, actionChoose = null), layout.config.vibrate)
    }

    @Test fun `resolve - with no table anywhere, the defaults are used and nothing vibrates`() {
        val layout = resolve(cell)
        assertEquals(ConfigDefaults.THEME, layout.config.theme)
        assertEquals(ConfigDefaults.NOTIFIER, layout.config.notifier)
        assertEquals(ConfigDefaults.OVERLAY, layout.config.overlay)
        assertEquals(LayoutVibrateType(null, null, null), layout.config.vibrate)
    }

    @Test fun `resolve - an empty layout theme changes nothing`() {
        val layout = resolve("""
            [global.layouts_config.theme]
            key_bg = "#111111ff"
            [layouts.a.config.theme]
        """.trimIndent() + "\n" + cell)
        assertEquals(ConfigDefaults.THEME.copy(keyBg = ColorType(0x111111ffu)), layout.config.theme)
    }

    // --- config_when ---

    private fun heightFor(toml: String, orientation: OrientationType?): Float =
        resolveOrThrow(parseOrThrow(toml.trimIndent() + "\n" + cell))
            .layoutsByNameFor(orientation).getValue("a").geometry.height

    @Test fun `config_when - resolveLayout applies both overrides for its orientation`() {
        val partial = parseOrThrow(
            """
            [global.layouts_config_when.orientation_landscape.geometry]
            height = 0.6
            [layouts.a.config_when.orientation_landscape.geometry]
            lift = 0.1
            """.trimIndent() + "\n" + cell,
        )
        fun geometryFor(orientation: OrientationType?) = when (
            val resolved = ConfigResolver.resolveLayout(
                partial.layouts.single(),
                partial.globalLayoutsConfig,
                partial.globalLayoutsConfigWhen,
                orientation,
            )
        ) {
            is LayoutResolveResultType.Resolved -> resolved.layout.geometry
            is LayoutResolveResultType.Failed -> throw IllegalArgumentException(resolved.problem.toString())
        }
        val landscape = geometryFor(OrientationType.LANDSCAPE)
        assertEquals(0.6f, landscape.height)
        assertEquals(0.1f, landscape.lift)
        assertEquals(geometryFor(OrientationType.PORTRAIT), geometryFor(null))
    }

    @Test fun `config_when - an override only applies to its own orientation`() {
        val toml = """
            [layouts.a.config.geometry]
            height = 0.4
            [layouts.a.config_when.orientation_landscape.geometry]
            height = 0.7
        """
        assertEquals(0.7f, heightFor(toml, OrientationType.LANDSCAPE))
        assertEquals(0.4f, heightFor(toml, OrientationType.PORTRAIT))
        assertEquals(0.4f, heightFor(toml, null))
    }

    @Test fun `config_when - order is global, global override, layout, layout override`() {
        val global = """
            [global.layouts_config.geometry]
            height = 0.3
        """
        val globalOverride = """
            [global.layouts_config_when.orientation_landscape.geometry]
            height = 0.4
        """
        val layout = """
            [layouts.a.config.geometry]
            height = 0.5
        """
        val layoutOverride = """
            [layouts.a.config_when.orientation_landscape.geometry]
            height = 0.6
        """
        fun height(vararg parts: String) = heightFor(parts.joinToString("\n") { it.trimIndent() }, OrientationType.LANDSCAPE)
        assertEquals(0.3f, height(global))
        assertEquals(0.4f, height(global, globalOverride))
        assertEquals(0.5f, height(global, globalOverride, layout))
        assertEquals(0.6f, height(global, globalOverride, layout, layoutOverride))
    }

    @Test fun `config_when - an override only changes the values it sets`() {
        val layout = resolveOrThrow(
            parseOrThrow("""
                [global.layouts_config.theme]
                key_bg = "#111111ff"
                key_fg = "#222222ff"
                [global.layouts_config_when.orientation_portrait.theme]
                key_fg = "#333333ff"
            """.trimIndent() + "\n" + cell),
        ).layoutsByNameFor(OrientationType.PORTRAIT).getValue("a")
        assertEquals(
            ConfigDefaults.THEME.copy(keyBg = ColorType(0x111111ffu), keyFg = ColorType(0x333333ffu)),
            layout.config.theme,
        )
    }

    @Test fun `config_when - resolve fails when only an override breaks a config rule`() {
        val partial = parseOrThrow("""
            [layouts.a.config.geometry]
            left = 0.5
            width = 0.5
            [layouts.a.config_when.orientation_landscape.geometry]
            width = 0.8
        """.trimIndent() + "\n" + cell)
        assertTrue(ConfigResolver.resolveLayout(partial.layouts.single(), partial.globalLayoutsConfig) is LayoutResolveResultType.Resolved)
        val e = assertFailsWith<IllegalArgumentException> { resolveOrThrow(partial) }
        assertTrue("orientation_landscape" in e.message!!, e.message)
    }

    @Test fun `resolve - keeps the layouts in order and the root config`() {
        val partial = parseOrThrow("""
            [config.on_host_field_detect]
            text = { kind = "text", commands = [ "${'$'}SwitchLayout:b" ] }
        """.trimIndent() + "\n" + cell + "\n" + cell.replace("layouts.a.", "layouts.b."))
        val config = resolveOrThrow(partial)
        assertEquals(listOf("a", "b"), config.layouts.map { it.name })
        assertEquals(partial.hostFieldRules, config.hostFieldRules)
        assertTrue(config.layoutsByName.getValue("b").cells[0][0].gestures.isNotEmpty())
    }

    @Test fun `resolve - keeps every orientation's layouts in order`() {
        val config = resolveOrThrow(
            parseOrThrow(cell + "\n" + cell.replace("layouts.a.", "layouts.b.")),
        )
        for (orientation in OrientationType.entries) {
            assertEquals(listOf("a", "b"), config.layoutsByOrientation.getValue(orientation).map { it.name })
        }
    }

    // --- problems ---

    private fun problemOf(toml: String): ConfigProblemType =
        when (val resolved = ConfigResolver.resolve(parseOrThrow(toml))) {
            is ConfigResolveResultType.Resolved -> throw AssertionError("config resolved")
            is ConfigResolveResultType.Failed -> resolved.problem
        }

    @Test fun `problem - a config with no layouts`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource("config_no_layouts")),
            problemOf("[global.layouts_config]\ngesture_threshold = 30"),
        )
    }

    @Test fun `problem - two layouts with one name`() {
        val config = parseOrThrow(cell)
        val problem = (ConfigResolver.resolve(config.copy(layouts = config.layouts + config.layouts)) as ConfigResolveResultType.Failed).problem
        assertEquals(ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource("config_layout_names_repeated", listOf("a"))), problem)
    }

    @Test fun `problem - a layout with a blank name`() {
        val config = parseOrThrow(cell)
        val blank = config.copy(layouts = config.layouts.map { it.copy(name = " ") })
        val problem = (ConfigResolver.resolve(blank) as ConfigResolveResultType.Failed).problem
        assertEquals(ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource("config_layout_name_blank")), problem)
    }

    private fun layoutNameProblem(name: String): ConfigProblemType? {
        val config = parseOrThrow(cell)
        val renamed = config.copy(layouts = config.layouts.map { it.copy(name = name) })
        return (ConfigResolver.resolve(renamed) as? ConfigResolveResultType.Failed)?.problem
    }

    @Test fun `problem - a layout name with a character other than letters, digits, hyphen and underscore`() {
        for (name in listOf("a b", "a:b", "a.b", "café", "a\"")) {
            assertEquals(
                ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource("config_layout_name_chars", listOf(name))),
                layoutNameProblem(name),
                name,
            )
        }
    }

    @Test fun `a layout name of letters, digits, hyphen and underscore resolves`() {
        for (name in listOf("az", "AZ", "az2", "2az", "a-b", "a_b", "-", "_")) {
            assertEquals(null, layoutNameProblem(name), name)
        }
    }

    private val ruleConfig = parseOrThrow("""
        [config.on_host_field_detect]
        text = { kind = "text", commands = [ "${'$'}SwitchLayout:a" ] }
    """.trimIndent() + "\n" + cell)

    @Test fun `problem - a host field rule with a blank name`() {
        val config = ruleConfig.copy(hostFieldRules = ruleConfig.hostFieldRules.map { it.copy(name = " ") })
        val problem = (ConfigResolver.resolve(config) as ConfigResolveResultType.Failed).problem
        assertEquals(ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource("config_rule_name_blank")), problem)
    }

    @Test fun `problem - two host field rules with one name`() {
        val config = ruleConfig.copy(hostFieldRules = ruleConfig.hostFieldRules + ruleConfig.hostFieldRules)
        val problem = (ConfigResolver.resolve(config) as ConfigResolveResultType.Failed).problem
        assertEquals(ConfigProblemType(ConfigPlaceType.Config, DisplayText.Resource("config_rule_names_repeated", listOf("text"))), problem)
    }

    @Test fun `problem - a layout with no cells`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), DisplayText.Resource("config_layout_no_cells")),
            problemOf("[layouts.a.config]\ngesture_threshold = 30"),
        )
    }

    @Test fun `problem - a value at a level a later level overrides`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.GlobalConfig(null), DisplayText.Resource("config_hold_delay_negative")),
            problemOf("[global.layouts_config]\nhold = { delay = -1 }\n[layouts.a.config]\nhold = { delay = 10 }\n$cell"),
        )
    }

    @Test fun `problem - a zero gesture threshold`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.LayoutConfig("a", null), DisplayText.Resource("config_gesture_threshold")),
            problemOf("[layouts.a.config]\ngesture_threshold = 0\n$cell"),
        )
    }

    @Test fun `problem - a zero hold delay is allowed`() {
        assertEquals(0L, resolve("[layouts.a.config]\nhold = { delay = 0 }\n$cell").config.holdDelayMs)
    }

    @Test fun `problem - a zero repeat rate`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.GlobalConfig(null), DisplayText.Resource("config_repeat_rate")),
            problemOf("[global.layouts_config]\nrepeat = { rate = 0 }\n$cell"),
        )
    }

    @Test fun `problem - a negative repeat delay on a binding`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Binding("a", 0, 0, up), DisplayText.Resource("config_repeat_delay_negative")),
            problemOf("[layouts.a.cells.r0c0]\nup = { command = \"x\", repeat = { delay = -5 } }"),
        )
    }

    @Test fun `problem - a negative notifier timeout`() {
        assertEquals(
            ConfigProblemType(
                ConfigPlaceType.LayoutConfig("a", OrientationType.PORTRAIT),
                DisplayText.Resource("config_notifier_timeout_negative"),
            ),
            problemOf("[layouts.a.config_when.orientation_portrait.notifier]\ntimeout = -1\n$cell"),
        )
    }

    @Test fun `problem - an overlay position past the keyboard`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.GlobalConfig(null), DisplayText.Resource("config_position_edges", listOf("overlay"))),
            problemOf("[global.layouts_config.overlay]\nposition = [0.0, 0.0, 1.5, 1.0]\n$cell"),
        )
    }

    @Test fun `problem - a notifier position with left past right`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.GlobalConfig(null), DisplayText.Resource("config_position_left_right", listOf("notifier"))),
            problemOf("[global.layouts_config.notifier]\nposition = [0.8, 0.0, 0.2, 1.0]\n$cell"),
        )
    }

    @Test fun `problem - grid weights in the global config`() {
        val config = parseOrThrow(cell)
        val global = PartialLayoutConfigType(gridWeights = PartialGridWeightsType(rowWeights = listOf(1f)))
        val problem = (ConfigResolver.resolve(config.copy(globalLayoutsConfig = global)) as ConfigResolveResultType.Failed).problem
        assertEquals(ConfigProblemType(ConfigPlaceType.GlobalConfig(null), DisplayText.Resource("config_global_grid_weights")), problem)
    }

    @Test fun `problem - grid weights that do not add up to 1`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.LayoutConfig("a", null), DisplayText.Resource("config_grid_row_weights_sum")),
            problemOf("[layouts.a.config.grid_weights]\nrows = [0.5, 0.6]\n$cell"),
        )
    }

    @Test fun `problem - grid weights that do not match the grid`() {
        assertEquals(
            ConfigProblemType(
                ConfigPlaceType.Layout("a", null),
                DisplayText.Plural("config_grid_row_weights_count", 1, listOf(1, 2)),
            ),
            problemOf("[layouts.a.config.grid_weights]\nrows = [0.5, 0.5]\n$cell"),
        )
    }

    @Test fun `problem - a repeating binding that a hold continues`() {
        assertEquals(
            ConfigProblemType(
                ConfigPlaceType.Binding("a", 0, 0, up),
                DisplayText.Resource("config_binding_repeat_hold"),
            ),
            problemOf("[layouts.a.cells.r0c0]\nup = { command = \"x\", repeat = true }\nup_hold = \"y\""),
        )
    }

    @Test fun `problem - resolveLayout checks the global config too`() {
        val layout = parseOrThrow(cell).layouts.single()
        val global = PartialLayoutConfigType(gestureThreshold = -1)
        assertEquals(
            LayoutResolveResultType.Failed(
                ConfigProblemType(ConfigPlaceType.GlobalConfig(null), DisplayText.Resource("config_gesture_threshold")),
            ),
            ConfigResolver.resolveLayout(layout, global),
        )
    }
}
