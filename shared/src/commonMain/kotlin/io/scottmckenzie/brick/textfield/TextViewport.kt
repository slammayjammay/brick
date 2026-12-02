package io.scottmckenzie.brick.textfield

// How much of its text a view shows. A text editor reads it for moves that go
// by a screenful; the view that draws the text writes it. Whoever creates both
// gives them the same one.
class TextViewport {
    // Whole rows in view, or null when no view has measured them.
    var rows: Int? = null
}
