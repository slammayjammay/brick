@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.uitheme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlinx.browser.window
import kotlinx.coroutines.await
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.w3c.fetch.Response
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.wasm.unsafe.UnsafeWasmMemoryApi
import kotlin.wasm.unsafe.withScopedMemoryAllocator

// Null until loadWebFonts has run.
internal var webMonospaceFont: FontFamily? = null
    private set


// Loads the fonts appWeb serves. Text drawn before this finishes does not
// use them. unifont is never named in a text style: preloading it lets it fill
// in glyphs the other fonts lack, such as the default config's symbol labels.
suspend fun loadWebFonts(resolver: FontFamily.Resolver) {
    resolver.preload(fetchFont("/unifont.otf", "unifont"))
    webMonospaceFont = fetchFont("/NotoSansMono-Regular.ttf", "noto-sans-mono").also { resolver.preload(it) }
}

private suspend fun fetchFont(url: String, name: String): FontFamily {
    val buffer = window.fetch(url).await<Response>().arrayBuffer().await<ArrayBuffer>()
    return FontFamily(Font(name, buffer.toByteArray()))
}

@JsFun(
    """ (src, size, dstAddr) => {
        const mem8 = new Int8Array(wasmExports.memory.buffer, dstAddr, size);
        mem8.set(src);
    }
    """
)
private external fun jsExportInt8ArrayToWasm(src: Int8Array, size: Int, dstAddr: Int)

private fun ArrayBuffer.toByteArray(): ByteArray {
    val source = Int8Array(this, 0, byteLength)
    val size = source.length
    @OptIn(UnsafeWasmMemoryApi::class)
    return withScopedMemoryAllocator { allocator ->
        val memBuffer = allocator.allocate(size)
        val dstAddress = memBuffer.address.toInt()
        jsExportInt8ArrayToWasm(source, size, dstAddress)
        ByteArray(size) { i -> (memBuffer + i).loadByte() }
    }
}
