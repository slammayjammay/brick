@file:OptIn(ExperimentalWasmJsInterop::class)

package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.storage.impl.isPlainFileName
import kotlinx.browser.localStorage
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.time.Clock

// Each file is one browser storage entry: this prefix plus the file name.
private const val PREFIX = "storage-file-"

@Serializable
private class StoredFile(val contents: String, val lastModifiedMillis: Long)

class FileStorageWeb : FileStorage {

    override suspend fun read(name: String): FileReadResultType {
        if (!isPlainFileName(name)) return FileReadResultType.Failed(notPlain(name))
        return guarded(FileReadResultType::Failed) {
            readEntry(name)?.let { FileReadResultType.Found(it.contents) } ?: FileReadResultType.Missing
        }
    }

    override suspend fun write(name: String, contents: String): FileWriteResultType {
        if (!isPlainFileName(name)) return FileWriteResultType.Failed(notPlain(name))
        val entry = StoredFile(contents, Clock.System.now().toEpochMilliseconds())
        return guarded(FileWriteResultType::Failed) {
            localStorage.setItem(PREFIX + name, Json.encodeToString(entry))
            FileWriteResultType.Success
        }
    }

    override suspend fun delete(name: String): FileDeleteResultType {
        if (!isPlainFileName(name)) return FileDeleteResultType.Failed(notPlain(name))
        return guarded(FileDeleteResultType::Failed) {
            if (localStorage.getItem(PREFIX + name) == null) {
                FileDeleteResultType.Missing
            } else {
                localStorage.removeItem(PREFIX + name)
                FileDeleteResultType.Deleted
            }
        }
    }

    override suspend fun list(): FileListResultType = guarded(FileListResultType::Failed) {
        val names = (0 until localStorage.length)
            .mapNotNull { localStorage.key(it) }
            .filter { it.startsWith(PREFIX) }
            .map { it.removePrefix(PREFIX) }
        FileListResultType.Found(names.sorted())
    }

    override suspend fun info(name: String): FileInfoResultType {
        if (!isPlainFileName(name)) return FileInfoResultType.Failed(notPlain(name))
        return guarded(FileInfoResultType::Failed) {
            val entry = readEntry(name) ?: return@guarded FileInfoResultType.Missing
            FileInfoResultType.Found(
                FileInfoType(
                    sizeBytes = entry.contents.encodeToByteArray().size.toLong(),
                    lastModifiedMillis = entry.lastModifiedMillis,
                ),
            )
        }
    }

    // Null when there is no such file.
    private fun readEntry(name: String): StoredFile? =
        localStorage.getItem(PREFIX + name)?.let { Json.decodeFromString<StoredFile>(it) }

    private fun notPlain(name: String) = DisplayText.Resource(Strings.storage_not_plain_name, listOf(name))
}

// Browser storage throws when it is blocked or full; a stored entry that is
// not a StoredFile fails to decode.
private inline fun <T> guarded(fail: (DisplayText) -> T, block: () -> T): T = try {
    block()
} catch (e: JsException) {
    fail(storageError(e))
} catch (e: IllegalArgumentException) {
    fail(storageError(e))
}

private fun storageError(e: Throwable) =
    DisplayText.Resource(Strings.storage_error, listOf(DisplayText.Plain(e.toString())))
