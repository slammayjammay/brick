package io.scottmckenzie.brick.storage

interface FileStorage {
    suspend fun read(name: String): FileReadResultType
    suspend fun write(name: String, contents: String): FileWriteResultType
    suspend fun delete(name: String): FileDeleteResultType
    suspend fun list(): FileListResultType
    suspend fun info(name: String): FileInfoResultType
}
