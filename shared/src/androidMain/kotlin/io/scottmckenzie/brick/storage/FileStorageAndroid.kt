package io.scottmckenzie.brick.storage

import android.content.Context
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.storage.impl.isPlainFileName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class FileStorageAndroid(context: Context) : FileStorage {
    private val dir: File = context.getDir("storage-files", Context.MODE_PRIVATE)

    // Kept out of dir so list() never sees in-progress writes.
    private val tempDir: File = context.getDir("storage-temp", Context.MODE_PRIVATE)

    override suspend fun read(name: String): FileReadResultType = withContext(Dispatchers.IO) {
        if (!isPlainFileName(name)) return@withContext FileReadResultType.Failed(notPlain(name))
        val file = File(dir, name)
        if (!file.exists()) return@withContext FileReadResultType.Missing
        try {
            FileReadResultType.Found(file.readText())
        } catch (e: IOException) {
            FileReadResultType.Failed(storageError(e))
        } catch (e: SecurityException) {
            FileReadResultType.Failed(storageError(e))
        }
    }

    // Writes to a temp file then renames it over the target, so the target is
    // always either the old contents or the new, never a partial write.
    override suspend fun write(name: String, contents: String): FileWriteResultType = withContext(Dispatchers.IO) {
        if (!isPlainFileName(name)) return@withContext FileWriteResultType.Failed(notPlain(name))
        var temp: File? = null
        try {
            temp = File.createTempFile("write", ".tmp", tempDir)
            FileOutputStream(temp).use { out ->
                out.write(contents.encodeToByteArray())
                out.fd.sync()
            }
            if (!temp.renameTo(File(dir, name))) {
                return@withContext FileWriteResultType.Failed(DisplayText.Resource(Strings.storage_replace_failed, listOf(name)))
            }
            temp = null
            FileWriteResultType.Success
        } catch (e: IOException) {
            FileWriteResultType.Failed(storageError(e))
        } catch (e: SecurityException) {
            FileWriteResultType.Failed(storageError(e))
        } finally {
            temp?.delete()
        }
    }

    override suspend fun delete(name: String): FileDeleteResultType = withContext(Dispatchers.IO) {
        if (!isPlainFileName(name)) return@withContext FileDeleteResultType.Failed(notPlain(name))
        val file = File(dir, name)
        try {
            when {
                !file.exists() -> FileDeleteResultType.Missing
                !file.isFile -> FileDeleteResultType.Failed(notAFile(name))
                file.delete() -> FileDeleteResultType.Deleted
                else -> FileDeleteResultType.Failed(DisplayText.Resource(Strings.storage_delete_failed, listOf(name)))
            }
        } catch (e: SecurityException) {
            FileDeleteResultType.Failed(storageError(e))
        }
    }

    override suspend fun list(): FileListResultType = withContext(Dispatchers.IO) {
        try {
            val files = dir.listFiles() ?: return@withContext FileListResultType.Failed(DisplayText.Resource(Strings.storage_list_failed))
            FileListResultType.Found(files.filter { it.isFile }.map { it.name }.sorted())
        } catch (e: SecurityException) {
            FileListResultType.Failed(storageError(e))
        }
    }

    override suspend fun info(name: String): FileInfoResultType = withContext(Dispatchers.IO) {
        if (!isPlainFileName(name)) return@withContext FileInfoResultType.Failed(notPlain(name))
        val file = File(dir, name)
        try {
            when {
                !file.exists() -> FileInfoResultType.Missing
                !file.isFile -> FileInfoResultType.Failed(notAFile(name))
                else -> FileInfoResultType.Found(FileInfoType(file.length(), file.lastModified()))
            }
        } catch (e: SecurityException) {
            FileInfoResultType.Failed(storageError(e))
        }
    }

    private fun notPlain(name: String) = DisplayText.Resource(Strings.storage_not_plain_name, listOf(name))

    private fun notAFile(name: String) = DisplayText.Resource(Strings.storage_not_a_file, listOf(name))

    private fun storageError(e: Exception) =
        DisplayText.Resource(Strings.storage_error, listOf(DisplayText.Plain(e.toString())))
}
