package io.scottmckenzie.brick.configeditor.impl.cell

import io.scottmckenzie.brick.command.ImeCommandType
import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.config.PartialKeybindingType
import io.scottmckenzie.brick.configeditor.impl.cell.CellCopy.Field
import io.scottmckenzie.brick.gesture.DirectionType
import kotlin.test.Test
import kotlin.test.assertEquals

class CellCopyTest {

    private val center = emptyList<DirectionType>()
    private val up = listOf(DirectionType.Up)
    private val down = listOf(DirectionType.Down)

    private fun binding(text: String) = PartialKeybindingType(text, ImeCommandType.Insert(text))

    private val source = PartialKeyCellType(
        gestures = mapOf(down to binding("d"), center to binding("c"), up to binding("u")),
        label = "s",
        name = "src",
    )

    @Test fun `fields list name then label then gestures with center first`() {
        assertEquals(
            listOf(Field.Name, Field.Label, Field.Gesture(center), Field.Gesture(down), Field.Gesture(up)),
            CellCopy(source).fields,
        )
    }

    @Test fun `fields leave out what the source does not have`() {
        val cell = PartialKeyCellType(gestures = mapOf(up to binding("u")))
        assertEquals(listOf(Field.Gesture(up)), CellCopy(cell).fields)
    }

    @Test fun `removed fields are not listed`() {
        val cellCopy = CellCopy(source).remove(Field.Label).remove(Field.Gesture(down))
        assertEquals(listOf(Field.Name, Field.Gesture(center), Field.Gesture(up)), cellCopy.fields)
    }

    @Test fun `kept fields overwrite or add to the target and the rest of the target stays`() {
        val target = PartialKeyCellType(
            gestures = mapOf(center to binding("t"), listOf(DirectionType.Left) to binding("l")),
            label = "t",
        )
        val expected = PartialKeyCellType(
            gestures = mapOf(
                center to binding("c"),
                listOf(DirectionType.Left) to binding("l"),
                down to binding("d"),
                up to binding("u"),
            ),
            label = "s",
            name = "src",
        )
        assertEquals(expected, CellCopy(source).applyTo(target))
    }

    @Test fun `removed fields leave the target's own values`() {
        val target = PartialKeyCellType(gestures = mapOf(center to binding("t")), label = "t", name = "tgt")
        val cellCopy = CellCopy(source)
            .remove(Field.Name)
            .remove(Field.Label)
            .remove(Field.Gesture(center))
            .remove(Field.Gesture(up))
        val expected = PartialKeyCellType(
            gestures = mapOf(center to binding("t"), down to binding("d")),
            label = "t",
            name = "tgt",
        )
        assertEquals(expected, cellCopy.applyTo(target))
    }

    @Test fun `cell text is the name when set`() {
        assertEquals("src", CellCopy.cellText(PartialKeyCellType(label = "s", name = "src")))
    }

    @Test fun `cell text is the label when there is no name or the name is empty`() {
        assertEquals("s", CellCopy.cellText(PartialKeyCellType(label = "s")))
        assertEquals("s", CellCopy.cellText(PartialKeyCellType(label = "s", name = "")))
    }

    @Test fun `cell text is empty when there is no name or label`() {
        assertEquals("", CellCopy.cellText(PartialKeyCellType(gestures = mapOf(up to binding("u")))))
    }
}
