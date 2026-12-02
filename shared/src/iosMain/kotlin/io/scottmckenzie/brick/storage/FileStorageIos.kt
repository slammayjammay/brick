package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import io.scottmckenzie.brick.storage.impl.isPlainFileName
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileModificationDate
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile

// Files live in the App Group, so the app and the keyboard see the same ones.
// Every call fails when the App Group's folder does not open.
@OptIn(ExperimentalForeignApi::class)
class FileStorageIos : FileStorage {
    private val fileManager = NSFileManager.defaultManager

    // The folder the files live in, made when it does not exist yet.
    private val dir: String? by lazy {
        AppGroupIos.containerPath?.let { "$it/storage-files" }?.also {
            fileManager.createDirectoryAtPath(it, withIntermediateDirectories = true, attributes = null, error = null)
        }
    }

    override suspend fun read(name: String): FileReadResultType {
        if (!isPlainFileName(name)) return FileReadResultType.Failed(notPlain(name))
        val dir = dir ?: return FileReadResultType.Failed(AppGroupIos.UNAVAILABLE)
        val path = "$dir/$name"
        if (!fileManager.fileExistsAtPath(path)) return FileReadResultType.Missing
        val text = NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
            ?: return FileReadResultType.Failed(DisplayText.Resource(Strings.storage_read_failed, listOf(name)))
        return FileReadResultType.Found(text)
    }

    // Writing atomically puts the new contents in place in one step, so the
    // file is always either the old contents or the new, never a partial write.
    @Suppress("CAST_NEVER_SUCCEEDS")
    override suspend fun write(name: String, contents: String): FileWriteResultType {
        if (!isPlainFileName(name)) return FileWriteResultType.Failed(notPlain(name))
        val dir = dir ?: return FileWriteResultType.Failed(AppGroupIos.UNAVAILABLE)
        val written = (contents as NSString)
            .writeToFile("$dir/$name", atomically = true, encoding = NSUTF8StringEncoding, error = null)
        return if (written) FileWriteResultType.Success else FileWriteResultType.Failed(DisplayText.Resource(Strings.storage_write_failed, listOf(name)))
    }

    override suspend fun delete(name: String): FileDeleteResultType {
        if (!isPlainFileName(name)) return FileDeleteResultType.Failed(notPlain(name))
        val dir = dir ?: return FileDeleteResultType.Failed(AppGroupIos.UNAVAILABLE)
        val path = "$dir/$name"
        if (!fileManager.fileExistsAtPath(path)) return FileDeleteResultType.Missing
        return if (fileManager.removeItemAtPath(path, error = null)) {
            FileDeleteResultType.Deleted
        } else {
            FileDeleteResultType.Failed(DisplayText.Resource(Strings.storage_delete_failed, listOf(name)))
        }
    }

    override suspend fun list(): FileListResultType {
        val dir = dir ?: return FileListResultType.Failed(AppGroupIos.UNAVAILABLE)
        val names = fileManager.contentsOfDirectoryAtPath(dir, error = null)
            ?: return FileListResultType.Failed(DisplayText.Resource(Strings.storage_list_failed))
        return FileListResultType.Found(names.filterIsInstance<String>().filter(::isPlainFileName).sorted())
    }

    override suspend fun info(name: String): FileInfoResultType {
        if (!isPlainFileName(name)) return FileInfoResultType.Failed(notPlain(name))
        val dir = dir ?: return FileInfoResultType.Failed(AppGroupIos.UNAVAILABLE)
        val path = "$dir/$name"
        if (!fileManager.fileExistsAtPath(path)) return FileInfoResultType.Missing
        val attributes = fileManager.attributesOfItemAtPath(path, error = null)
            ?: return FileInfoResultType.Failed(DisplayText.Resource(Strings.storage_read_failed, listOf(name)))
        val size = (attributes[NSFileSize] as? NSNumber)?.longLongValue
        val modified = (attributes[NSFileModificationDate] as? NSDate)?.timeIntervalSince1970
        if (size == null || modified == null) return FileInfoResultType.Failed(DisplayText.Resource(Strings.storage_read_failed, listOf(name)))
        return FileInfoResultType.Found(FileInfoType(size, (modified * 1000).toLong()))
    }

    private fun notPlain(name: String) = DisplayText.Resource(Strings.storage_not_plain_name, listOf(name))
}
