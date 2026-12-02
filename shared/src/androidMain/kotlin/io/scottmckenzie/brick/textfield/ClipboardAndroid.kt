package io.scottmckenzie.brick.textfield

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

// The system clipboard. Paste does nothing when the clipboard is empty.
class ClipboardAndroid(private val context: Context) : TextClipboard {
    private val manager = context.getSystemService(ClipboardManager::class.java)

    override fun copy(text: String) = manager.setPrimaryClip(ClipData.newPlainText(null, text))

    override fun paste(onText: (String) -> Unit) {
        val clip = manager.primaryClip ?: return
        if (clip.itemCount == 0) return
        onText(clip.getItemAt(0).coerceToText(context).toString())
    }
}
