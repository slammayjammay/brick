package io.scottmckenzie.brick.config

import io.scottmckenzie.brick.localization.DisplayText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConfigResolverMergedTest {

    private fun grid(rows: Int = 1, cols: Int = 1): PartialLayoutCellsType =
        List(rows) { List(cols) { PartialKeyCellType() } }

    private fun geometry(geometry: PartialGeometryType) = PartialLayoutConfigType(geometry = geometry)

    private fun layout(
        name: String = "a",
        config: PartialLayoutConfigType = PartialLayoutConfigType(),
        configWhen: Map<OrientationType, PartialLayoutConfigType> = emptyMap(),
        cells: PartialLayoutCellsType = grid(),
    ) = PartialLayoutType(name = name, config = config, cells = cells, configWhen = configWhen)

    private fun config(
        vararg layouts: PartialLayoutType,
        global: PartialLayoutConfigType = PartialLayoutConfigType(),
        globalWhen: Map<OrientationType, PartialLayoutConfigType> = emptyMap(),
    ) = PartialConfigType(
        globalLayoutsConfig = global,
        layouts = layouts.toList(),
        globalLayoutsConfigWhen = globalWhen,
    )

    private fun problemOf(config: PartialConfigType): ConfigProblemType =
        (ConfigResolver.resolve(config) as ConfigResolveResultType.Failed).problem

    private fun assertResolves(config: PartialConfigType) {
        assertTrue(ConfigResolver.resolve(config) is ConfigResolveResultType.Resolved)
    }

    private val leftWidthMessage = DisplayText.Resource("config_geometry_left_width")
    private val heightLiftMessage = DisplayText.Resource("config_geometry_height_lift", listOf(0.9f))

    // --- merged geometry across levels ---

    @Test fun `merged - left from global and width from the layout can pass 1`() {
        val global = geometry(PartialGeometryType(left = 0.5f))
        assertResolves(config(layout(config = geometry(PartialGeometryType(width = 0.4f))), global = global))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), leftWidthMessage),
            problemOf(config(layout(config = geometry(PartialGeometryType(width = 0.6f))), global = global)),
        )
    }

    @Test fun `merged - width from global and left from the layout can pass 1`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), leftWidthMessage),
            problemOf(
                config(
                    layout(config = geometry(PartialGeometryType(left = 0.5f))),
                    global = geometry(PartialGeometryType(width = 0.6f)),
                ),
            ),
        )
    }

    @Test fun `merged - a default left plus a width of 1 fits, and a layout left then breaks it`() {
        assertResolves(config(layout(config = geometry(PartialGeometryType(width = 1f)))))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), leftWidthMessage),
            problemOf(config(layout(config = geometry(PartialGeometryType(left = 0.2f, width = 1f))))),
        )
    }

    @Test fun `merged - a lift from global and a height from the layout can pass the cap`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), heightLiftMessage),
            problemOf(
                config(
                    layout(config = geometry(PartialGeometryType(height = 0.7f))),
                    global = geometry(PartialGeometryType(lift = 0.4f)),
                ),
            ),
        )
    }

    @Test fun `merged - a default height plus a lift can pass the cap`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), heightLiftMessage),
            problemOf(config(layout(config = geometry(PartialGeometryType(lift = 0.8f))))),
        )
    }

    @Test fun `merged - a layout value replaces the one global would have merged in`() {
        val global = geometry(PartialGeometryType(lift = 0.5f))
        val shorter = layout(name = "short", config = geometry(PartialGeometryType(height = 0.3f)))
        assertResolves(config(shorter, global = global))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("plain", null), heightLiftMessage),
            problemOf(config(shorter, layout(name = "plain"), global = global)),
        )
    }

    @Test fun `merged - a failing merge names the layout that fails`() {
        val ok = layout(name = "ok", config = geometry(PartialGeometryType(height = 0.3f)))
        val bad = layout(name = "bad", config = geometry(PartialGeometryType(height = 0.8f)))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("bad", null), heightLiftMessage),
            problemOf(config(ok, bad, global = geometry(PartialGeometryType(lift = 0.4f)))),
        )
    }

    @Test fun `merged - each level passes its own check when the merge fails`() {
        val global = geometry(PartialGeometryType(lift = 0.3f))
        val own = geometry(PartialGeometryType(height = 0.7f))
        assertResolves(config(layout(), global = global))
        assertResolves(config(layout(config = own)))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", null), heightLiftMessage),
            problemOf(config(layout(config = own), global = global)),
        )
    }

    @Test fun `merged - resolveLayout fails the same way`() {
        val result = ConfigResolver.resolveLayout(
            layout(config = geometry(PartialGeometryType(left = 0.5f))),
            geometry(PartialGeometryType(width = 0.6f)),
        )
        assertEquals(
            LayoutResolveResultType.Failed(ConfigProblemType(ConfigPlaceType.Layout("a", null), leftWidthMessage)),
            result,
        )
    }

    @Test fun `merged - a grid weights override that no longer matches the grid`() {
        val problem = problemOf(
            config(
                layout(
                    config = PartialLayoutConfigType(
                        gridWeights = PartialGridWeightsType(rowWeights = listOf(0.5f, 0.5f)),
                    ),
                    configWhen = mapOf(
                        OrientationType.LANDSCAPE to PartialLayoutConfigType(
                            gridWeights = PartialGridWeightsType(rowWeights = listOf(1f)),
                        ),
                    ),
                    cells = grid(rows = 2),
                ),
            ),
        )
        assertEquals(
            ConfigProblemType(
                ConfigPlaceType.Layout("a", OrientationType.LANDSCAPE),
                DisplayText.Plural("config_grid_row_weights_count", 2, listOf(2, 1)),
            ),
            problem,
        )
    }

    // --- failures in one orientation only ---

    @Test fun `orientation - a merge that fails only in landscape names landscape`() {
        val landscapeHeight = mapOf(OrientationType.LANDSCAPE to geometry(PartialGeometryType(height = 0.7f)))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", OrientationType.LANDSCAPE), heightLiftMessage),
            problemOf(
                config(
                    layout(config = geometry(PartialGeometryType(lift = 0.4f)), configWhen = landscapeHeight),
                    global = geometry(PartialGeometryType(height = 0.3f)),
                ),
            ),
        )
    }

    @Test fun `orientation - a merge that fails only in portrait names portrait`() {
        val portraitHeight = mapOf(OrientationType.PORTRAIT to geometry(PartialGeometryType(height = 0.7f)))
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", OrientationType.PORTRAIT), heightLiftMessage),
            problemOf(
                config(
                    layout(config = geometry(PartialGeometryType(lift = 0.4f)), configWhen = portraitHeight),
                    global = geometry(PartialGeometryType(height = 0.3f)),
                ),
            ),
        )
    }

    @Test fun `orientation - a global override breaks a layout in its orientation only`() {
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("a", OrientationType.LANDSCAPE), leftWidthMessage),
            problemOf(
                config(
                    layout(config = geometry(PartialGeometryType(left = 0.5f))),
                    global = geometry(PartialGeometryType(width = 0.4f)),
                    globalWhen = mapOf(OrientationType.LANDSCAPE to geometry(PartialGeometryType(width = 0.6f))),
                ),
            ),
        )
    }

    @Test fun `orientation - a failing orientation names the layout that fails`() {
        val ok = layout(name = "ok")
        val bad = layout(
            name = "bad",
            configWhen = mapOf(OrientationType.LANDSCAPE to geometry(PartialGeometryType(left = 0.5f, width = 0.6f))),
        )
        assertEquals(
            ConfigProblemType(ConfigPlaceType.Layout("bad", OrientationType.LANDSCAPE), leftWidthMessage),
            problemOf(config(ok, bad)),
        )
    }

    @Test fun `orientation - resolveLayout only fails for the orientation that breaks`() {
        val bad = layout(
            configWhen = mapOf(OrientationType.LANDSCAPE to geometry(PartialGeometryType(left = 0.5f, width = 0.6f))),
        )
        val global = PartialLayoutConfigType()
        assertTrue(ConfigResolver.resolveLayout(bad, global, orientation = null) is LayoutResolveResultType.Resolved)
        assertTrue(
            ConfigResolver.resolveLayout(bad, global, orientation = OrientationType.PORTRAIT)
                is LayoutResolveResultType.Resolved,
        )
        assertEquals(
            LayoutResolveResultType.Failed(
                ConfigProblemType(ConfigPlaceType.Layout("a", OrientationType.LANDSCAPE), leftWidthMessage),
            ),
            ConfigResolver.resolveLayout(bad, global, orientation = OrientationType.LANDSCAPE),
        )
    }

    @Test fun `orientation - a bad value in only the portrait global override`() {
        assertEquals(
            ConfigProblemType(
                ConfigPlaceType.GlobalConfig(OrientationType.PORTRAIT),
                DisplayText.Resource("config_geometry_height", listOf(0.01f, 0.9f)),
            ),
            problemOf(
                config(
                    layout(),
                    globalWhen = mapOf(OrientationType.PORTRAIT to geometry(PartialGeometryType(height = 0.95f))),
                ),
            ),
        )
    }

    @Test fun `orientation - a bad value in only the landscape layout override`() {
        assertEquals(
            ConfigProblemType(
                ConfigPlaceType.LayoutConfig("a", OrientationType.LANDSCAPE),
                DisplayText.Resource("config_geometry_lift", listOf(0.9f)),
            ),
            problemOf(
                config(
                    layout(
                        configWhen = mapOf(OrientationType.LANDSCAPE to geometry(PartialGeometryType(lift = 0.95f))),
                    ),
                ),
            ),
        )
    }

    @Test fun `orientation - an override whose own values are fine resolves for every orientation`() {
        val resolved = ConfigResolver.resolve(
            config(
                layout(
                    config = geometry(PartialGeometryType(height = 0.3f)),
                    configWhen = mapOf(OrientationType.LANDSCAPE to geometry(PartialGeometryType(lift = 0.5f))),
                ),
            ),
        ) as ConfigResolveResultType.Resolved
        val landscape = resolved.config.layoutsByNameFor(OrientationType.LANDSCAPE).getValue("a").geometry
        val portrait = resolved.config.layoutsByNameFor(OrientationType.PORTRAIT).getValue("a").geometry
        assertEquals(GeometryType(0f, 1f, 0.3f, 0.5f), landscape)
        assertEquals(GeometryType(0f, 1f, 0.3f, 0f), portrait)
    }
}
