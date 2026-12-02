package io.scottmckenzie.brick.configeditor.impl

import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.config.OrientationType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OpenScreensTest {

    private fun layoutScreens(name: String) = OpenScreens(TopScreenType.Layout(name))

    @Test fun `push shows a screen on top and pop closes it`() {
        val screens = layoutScreens("first")
        screens.push(PushedScreenType.Grid("first"))
        assertEquals(PushedScreenType.Grid("first"), screens.pushed)

        screens.pop()
        assertNull(screens.pushed)
        assertEquals(TopScreenType.Layout("first"), screens.top)
    }

    @Test fun `pick closes the screen on top`() {
        val screens = layoutScreens("first")
        screens.push(PushedScreenType.RawToml)

        screens.pick(TopScreenType.HostFieldRules)
        assertEquals(TopScreenType.HostFieldRules, screens.top)
        assertNull(screens.pushed)
    }

    @Test fun `screens for layouts that still exist stay open`() {
        val screens = layoutScreens("first")
        screens.push(PushedScreenType.Cell("first", CellPositionType(0, 0)))

        screens.keepLayouts(listOf("first", "second"))
        assertEquals(TopScreenType.Layout("first"), screens.top)
        assertEquals(PushedScreenType.Cell("first", CellPositionType(0, 0)), screens.pushed)
    }

    @Test fun `a missing layout falls back to the first layout`() {
        val screens = layoutScreens("gone")
        screens.push(PushedScreenType.Theme(EditTargetType.Layout("gone")))

        screens.keepLayouts(listOf("first", "second"))
        assertEquals(TopScreenType.Layout("first"), screens.top)
        assertNull(screens.pushed)
    }

    @Test fun `a pushed screen for a missing layout falls back to the screen under it`() {
        val screens = OpenScreens(TopScreenType.Global)
        screens.push(PushedScreenType.GeometryDialog(EditTargetType.Layout("gone")))

        screens.keepLayouts(listOf("first"))
        assertEquals(TopScreenType.Global, screens.top)
        assertNull(screens.pushed)
    }

    @Test fun `screens for the global config stay open`() {
        val screens = OpenScreens(TopScreenType.Global)
        screens.push(PushedScreenType.Theme(EditTargetType.Global()))

        screens.keepLayouts(listOf("first"))
        assertEquals(TopScreenType.Global, screens.top)
        assertEquals(PushedScreenType.Theme(EditTargetType.Global()), screens.pushed)
    }

    @Test fun `screens that name no layout stay open`() {
        val screens = OpenScreens(TopScreenType.HostFieldRules)
        screens.push(PushedScreenType.Rule(0))

        screens.keepLayouts(listOf("first"))
        assertEquals(TopScreenType.HostFieldRules, screens.top)
        assertEquals(PushedScreenType.Rule(0), screens.pushed)
    }

    @Test fun `pop shows the screen under the one closed`() {
        val screens = layoutScreens("first")
        val overrides = PushedScreenType.Overrides(EditTargetType.Layout("first", OrientationType.LANDSCAPE))
        screens.push(overrides)
        screens.push(PushedScreenType.Theme(EditTargetType.Layout("first", OrientationType.LANDSCAPE)))

        screens.pop()
        assertEquals(overrides, screens.pushed)
    }

    @Test fun `replace swaps only the screen shown`() {
        val screens = layoutScreens("first")
        screens.push(PushedScreenType.Overrides(EditTargetType.Layout("first", OrientationType.PORTRAIT)))
        val landscape = PushedScreenType.Overrides(EditTargetType.Layout("first", OrientationType.LANDSCAPE))

        screens.replace(landscape)
        assertEquals(landscape, screens.pushed)
        screens.pop()
        assertNull(screens.pushed)
    }

    @Test fun `a missing layout closes its screens and the ones on top of them`() {
        val screens = OpenScreens(TopScreenType.Global)
        screens.push(PushedScreenType.Overrides(EditTargetType.Global(OrientationType.PORTRAIT)))
        screens.push(PushedScreenType.Overrides(EditTargetType.Layout("gone", OrientationType.PORTRAIT)))
        screens.push(PushedScreenType.RawToml)

        screens.keepLayouts(listOf("first"))
        assertEquals(PushedScreenType.Overrides(EditTargetType.Global(OrientationType.PORTRAIT)), screens.pushed)
    }
}
