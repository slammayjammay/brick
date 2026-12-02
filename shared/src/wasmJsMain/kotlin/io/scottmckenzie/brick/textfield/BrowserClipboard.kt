@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.textfield

import kotlin.js.ExperimentalWasmJsInterop

// The browser's clipboard. Copy and paste that the browser refuses do
// nothing.
class BrowserClipboard : TextClipboard {
    override fun copy(text: String) = jsWriteClipboard(text)

    override fun paste(onText: (String) -> Unit) = jsReadClipboard(onText)
}

@JsFun(""" (text) => { navigator.clipboard?.writeText(text).catch(() => {}); } """)
private external fun jsWriteClipboard(text: String)

@JsFun(""" (onText) => { navigator.clipboard?.readText().then(onText).catch(() => {}); } """)
private external fun jsReadClipboard(onText: (String) -> Unit)
