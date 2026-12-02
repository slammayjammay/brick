package io.scottmckenzie.brick.textfield

// A place on a text grid that can fall between cells. [col] counts column
// edges, so col 3 is the edge between columns 2 and 3; [row] counts rows down.
// Whole numbers are a caret's place in the text.
internal data class GridPointType(val row: Float, val col: Float)
