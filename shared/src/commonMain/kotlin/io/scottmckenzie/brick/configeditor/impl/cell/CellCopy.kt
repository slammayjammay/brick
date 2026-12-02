package io.scottmckenzie.brick.configeditor.impl.cell

import io.scottmckenzie.brick.config.PartialKeyCellType
import io.scottmckenzie.brick.configtoml.ConfigToml
import io.scottmckenzie.brick.gesture.GestureType

// The fields of [source] to copy into another cell, minus the ones the user
// removed. Kept fields overwrite or add to the other cell's; none of its
// fields are deleted.
internal data class CellCopy(
    val source: PartialKeyCellType,
    val removed: Set<Field> = emptySet(),
) {
    sealed interface Field {
        data object Name : Field
        data object Label : Field
        data class Gesture(val path: GestureType) : Field
    }

    // The fields still to copy, in the order they're listed.
    val fields: List<Field>
        get() = buildList {
            if (source.name != null) add(Field.Name)
            if (source.label != null) add(Field.Label)
            source.gestures.keys
                .sortedWith(compareBy({ it.isNotEmpty() }, { ConfigToml.gestureKey(it) }))
                .forEach { add(Field.Gesture(it)) }
        }.filter { it !in removed }

    fun remove(field: Field): CellCopy = copy(removed = removed + field)

    fun applyTo(target: PartialKeyCellType): PartialKeyCellType = target.copy(
        gestures = target.gestures + source.gestures.filterKeys { Field.Gesture(it) !in removed },
        label = source.label.takeIf { Field.Label !in removed } ?: target.label,
        name = source.name.takeIf { Field.Name !in removed } ?: target.name,
    )

    companion object {
        // What a cell is called in the cell picker: its name, else its label.
        fun cellText(cell: PartialKeyCellType): String = cell.name?.ifEmpty { null } ?: cell.label.orEmpty()
    }
}
