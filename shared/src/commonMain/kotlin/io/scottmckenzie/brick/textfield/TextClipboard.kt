package io.scottmckenzie.brick.textfield

// Where InMemoryTextEditor's copy and paste go.
interface TextClipboard {
    fun copy(text: String)

    // Calls [onText] with the clipboard's text, now or later, or never when
    // the text cannot be read.
    fun paste(onText: (String) -> Unit)
}
