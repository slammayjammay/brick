package io.scottmckenzie.brick.userfiles

interface PickedFile {
    suspend fun read(maxBytes: Int): FileReadResultType
}
