package io.scottmckenzie.brick.textfield

import platform.UIKit.UIPasteboard

// The system clipboard. Paste does nothing when the clipboard has no text.
object ClipboardIos : TextClipboard {
    override fun copy(text: String) {
        UIPasteboard.generalPasteboard.string = text
    }

    override fun paste(onText: (String) -> Unit) {
        val text = UIPasteboard.generalPasteboard.string ?: return
        onText(text)
    }
}
