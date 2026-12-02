package io.scottmckenzie.brick.userfiles

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject

// The iOS save picker needs the file's contents before it opens, so the save
// picker's [onPick] runs straight away and the picker opens when writing.
object UserFilesIos : UserFiles {
    @Composable
    override fun rememberOpenPicker(onPick: (PickedFile) -> Unit): () -> Unit {
        val presenter = LocalUIViewController.current
        val currentOnPick by rememberUpdatedState(onPick)
        // Kept here because the picker does not keep its own delegate.
        val delegate = remember {
            PickerDelegate(
                onPicked = { url -> currentOnPick(PickedFileIos(url)) },
                onCancelled = {},
            )
        }
        return remember(presenter) {
            {
                val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true)
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        }
    }

    @Composable
    override fun rememberSavePicker(onPick: (PickedSaveLocation) -> Unit): (String) -> Unit {
        val presenter = LocalUIViewController.current
        val currentOnPick by rememberUpdatedState(onPick)
        return remember(presenter) { { name -> currentOnPick(PickedSaveLocationIos(presenter, name)) } }
    }
}

// [onPicked] gets the first picked file.
private class PickerDelegate(
    private val onPicked: (NSURL) -> Unit,
    private val onCancelled: () -> Unit,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        if (url != null) onPicked(url) else onCancelled()
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onCancelled()
    }
}

@OptIn(ExperimentalForeignApi::class)
private class PickedFileIos(private val url: NSURL) : PickedFile {
    override suspend fun read(maxBytes: Int): FileReadResultType {
        val path = url.path ?: return FileReadResultType.Failed(DisplayText.Resource(Strings.user_files_read_failed))
        val size = (NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null)?.get(NSFileSize) as? NSNumber)
            ?.longLongValue
            ?: return FileReadResultType.Failed(DisplayText.Resource(Strings.user_files_read_failed))
        if (size > maxBytes) return FileReadResultType.TooLarge(maxBytes)
        val text = NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
            ?: return FileReadResultType.Failed(DisplayText.Resource(Strings.user_files_read_failed))
        return FileReadResultType.Read(PickedText(url.lastPathComponent, text))
    }
}

// Writes the text to a temporary file named [name], then lets the user pick
// where it goes.
@OptIn(ExperimentalForeignApi::class)
private class PickedSaveLocationIos(
    private val presenter: UIViewController,
    private val name: String,
) : PickedSaveLocation {
    // Held while the picker is open because the picker does not keep its own
    // delegate.
    private var delegate: PickerDelegate? = null

    @Suppress("CAST_NEVER_SUCCEEDS")
    override suspend fun write(text: String): FileWriteResultType = withContext(Dispatchers.Main) {
        if (name.isEmpty() || name.contains('/')) return@withContext FileWriteResultType.Failed(DisplayText.Resource(Strings.user_files_not_plain_name, listOf(name)))
        val path = NSTemporaryDirectory() + name
        val written = (text as NSString).writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
        if (!written) return@withContext FileWriteResultType.Failed(DisplayText.Resource(Strings.user_files_write_failed))
        try {
            suspendCancellableCoroutine<FileWriteResultType> { continuation ->
                val delegate = PickerDelegate(
                    onPicked = { continuation.resume(FileWriteResultType.Written) },
                    onCancelled = { continuation.resume(FileWriteResultType.Cancelled) },
                )
                this@PickedSaveLocationIos.delegate = delegate
                val picker = UIDocumentPickerViewController(
                    forExportingURLs = listOf(NSURL.fileURLWithPath(path)),
                    asCopy = true,
                )
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }
        } finally {
            delegate = null
            NSFileManager.defaultManager.removeItemAtPath(path, error = null)
        }
    }
}
