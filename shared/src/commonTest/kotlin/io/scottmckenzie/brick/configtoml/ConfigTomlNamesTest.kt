package io.scottmckenzie.brick.configtoml

import io.scottmckenzie.brick.config.CellPositionType
import io.scottmckenzie.brick.gesture.DirectionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConfigTomlNamesTest {

    @Test fun `cell name is written and read back`() {
        assertEquals("r1c2", ConfigToml.cellName(CellPositionType(1, 2)))
        assertEquals(CellPositionType(1, 2), ConfigToml.parseCellName("r1c2"))
    }

    @Test fun `text that is not a cell name reads as null`() {
        assertNull(ConfigToml.parseCellName("row1"))
    }

    @Test fun `no directions is the center gesture key`() {
        assertEquals("center", ConfigToml.gestureKey(emptyList()))
        assertEquals(emptyList(), ConfigToml.parseGestureKey("center"))
    }

    @Test fun `gesture key is written and read back`() {
        val gesture = listOf(DirectionType.Down, DirectionType.Up, DirectionType.Hold)
        assertEquals("down_up_hold", ConfigToml.gestureKey(gesture))
        assertEquals(gesture, ConfigToml.parseGestureKey("down_up_hold"))
    }

    @Test fun `text that is not a gesture key reads as null`() {
        assertNull(ConfigToml.parseGestureKey("sideways"))
    }
}
