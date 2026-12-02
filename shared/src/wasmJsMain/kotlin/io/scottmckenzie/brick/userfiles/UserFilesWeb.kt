@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.userfiles

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlin.coroutines.resume
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.coroutines.suspendCancellableCoroutine

// Saving downloads the file to the browser's download folder; the user does
// not pick where.
object UserFilesWeb : UserFiles {
    @Composable
    override fun rememberOpenPicker(onPick: (PickedFile) -> Unit): () -> Unit {
        val currentOnPick by rememberUpdatedState(onPick)
        return remember { { jsOpenFilePicker { file -> currentOnPick(PickedFileWeb(file)) } } }
    }

    @Composable
    override fun rememberSavePicker(onPick: (PickedSaveLocation) -> Unit): (String) -> Unit {
        val currentOnPick by rememberUpdatedState(onPick)
        return remember { { name -> currentOnPick(PickedSaveLocationWeb(name)) } }
    }
}

private class PickedFileWeb(private val file: JsAny) : PickedFile {
    override suspend fun read(maxBytes: Int): FileReadResultType {
        if (jsFileSize(file) > maxBytes) return FileReadResultType.TooLarge(maxBytes)
        val text = suspendCancellableCoroutine<String?> { continuation ->
            jsReadFileText(
                file,
                onText = { continuation.resume(it) },
                onError = { continuation.resume(null) },
            )
        } ?: return FileReadResultType.Failed(DisplayText.Resource(Strings.user_files_read_failed))
        return FileReadResultType.Read(PickedText(jsFileName(file), text))
    }
}

private class PickedSaveLocationWeb(private val name: String) : PickedSaveLocation {
    override suspend fun write(text: String): FileWriteResultType = try {
        jsDownload(name, text)
        FileWriteResultType.Written
    } catch (e: Throwable) {
        FileWriteResultType.Failed(
            DisplayText.Resource(Strings.user_files_write_error, listOf(DisplayText.Plain(e.message ?: e.toString()))),
        )
    }
}

@JsFun(
    """ (onFile) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.onchange = () => { if (input.files.length > 0) onFile(input.files[0]); };
        input.click();
    } """,
)
private external fun jsOpenFilePicker(onFile: (JsAny) -> Unit)

@JsFun(""" (file) => file.size """)
private external fun jsFileSize(file: JsAny): Double

@JsFun(""" (file) => file.name """)
private external fun jsFileName(file: JsAny): String

@JsFun(""" (file, onText, onError) => { file.text().then(onText).catch(() => onError()); } """)
private external fun jsReadFileText(file: JsAny, onText: (String) -> Unit, onError: () -> Unit)

@JsFun(
    """ (name, text) => {
        const url = URL.createObjectURL(new Blob([text], { type: 'application/octet-stream' }));
        const link = document.createElement('a');
        link.href = url;
        link.download = name;
        link.click();
        setTimeout(() => URL.revokeObjectURL(url));
    } """,
)
private external fun jsDownload(name: String, text: String)
