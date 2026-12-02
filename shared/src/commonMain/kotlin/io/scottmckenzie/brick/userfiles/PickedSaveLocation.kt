package io.scottmckenzie.brick.userfiles

interface PickedSaveLocation {
    suspend fun write(text: String): FileWriteResultType
}
