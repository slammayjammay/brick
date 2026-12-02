package io.scottmckenzie.brick.textfield

// A clipboard that only lives as long as this object.
class InMemoryClipboard : TextClipboard {
    private var text = ""

    override fun copy(text: String) {
        this.text = text
    }

    override fun paste(onText: (String) -> Unit) = onText(text)
}
