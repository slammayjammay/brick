package io.scottmckenzie.brick.storage

import io.scottmckenzie.brick.localization.DisplayText

internal class FileStorageFake : FileStorage {
    val files = mutableMapOf<String, String>()
    var failAll = false
    var failWrites = false
    var failDeletes = false

    // Stands in for last-modified time; bumped on every write.
    private val writeCounts = mutableMapOf<String, Long>()

    override suspend fun read(name: String): FileReadResultType = when {
        failAll -> FileReadResultType.Failed(DisplayText.Plain("fake failure"))
        else -> files[name]?.let { FileReadResultType.Found(it) } ?: FileReadResultType.Missing
    }

    override suspend fun write(name: String, contents: String): FileWriteResultType {
        if (failAll || failWrites) return FileWriteResultType.Failed(DisplayText.Plain("fake failure"))
        files[name] = contents
        writeCounts[name] = (writeCounts[name] ?: 0L) + 1
        return FileWriteResultType.Success
    }

    override suspend fun delete(name: String): FileDeleteResultType = when {
        failAll || failDeletes -> FileDeleteResultType.Failed(DisplayText.Plain("fake failure"))
        files.remove(name) != null -> FileDeleteResultType.Deleted
        else -> FileDeleteResultType.Missing
    }

    override suspend fun list(): FileListResultType = when {
        failAll -> FileListResultType.Failed(DisplayText.Plain("fake failure"))
        else -> FileListResultType.Found(files.keys.sorted())
    }

    override suspend fun info(name: String): FileInfoResultType {
        if (failAll) return FileInfoResultType.Failed(DisplayText.Plain("fake failure"))
        val contents = files[name] ?: return FileInfoResultType.Missing
        return FileInfoResultType.Found(
            FileInfoType(contents.encodeToByteArray().size.toLong(), writeCounts[name] ?: 0L),
        )
    }
}
