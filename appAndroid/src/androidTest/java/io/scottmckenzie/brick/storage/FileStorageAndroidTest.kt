package io.scottmckenzie.brick.storage

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

private const val NAME = "storage-test.txt"
private const val OTHER_NAME = "storage-test-other.txt"

@RunWith(AndroidJUnit4::class)
class FileStorageAndroidTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val filesDir: File get() = context.getDir("storage-files", Context.MODE_PRIVATE)
    private val fileStorage get() = FileStorageAndroid(context)

    @Before
    @After
    fun cleanUp() {
        for (name in listOf(NAME, OTHER_NAME)) File(filesDir, name).deleteRecursively()
    }

    @Test
    fun read_missingFile_reportsMissing() = runBlocking {
        assertEquals(FileReadResultType.Missing, fileStorage.read(NAME))
    }

    @Test
    fun write_thenRead_returnsContents() = runBlocking {
        assertEquals(FileWriteResultType.Success, fileStorage.write(NAME, "a = 1\n"))
        assertEquals(FileReadResultType.Found("a = 1\n"), fileStorage.read(NAME))
    }

    @Test
    fun write_existingFile_replacesContents() = runBlocking {
        fileStorage.write(NAME, "old")
        fileStorage.write(NAME, "new")
        assertEquals(FileReadResultType.Found("new"), fileStorage.read(NAME))
    }

    @Test
    fun write_nonAsciiContents_roundTrips() = runBlocking {
        val contents = "é\u4E2D😀"
        fileStorage.write(NAME, contents)
        assertEquals(FileReadResultType.Found(contents), fileStorage.read(NAME))
    }

    @Test
    fun write_failedReplace_reportsFailedAndLeavesNoTempFile() = runBlocking {
        File(filesDir, NAME).mkdir()
        File(filesDir, "$NAME/child").writeText("x")
        assertTrue(fileStorage.write(NAME, "a") is FileWriteResultType.Failed)
        val tempDir = context.getDir("storage-temp", Context.MODE_PRIVATE)
        assertEquals(emptyList<String>(), tempDir.list()?.toList())
    }

    @Test
    fun read_directory_reportsFailed() = runBlocking {
        File(filesDir, NAME).mkdir()
        assertTrue(fileStorage.read(NAME) is FileReadResultType.Failed)
    }

    @Test
    fun list_includesFilesAndExcludesDirectories() = runBlocking {
        fileStorage.write(NAME, "a")
        File(filesDir, OTHER_NAME).mkdir()
        val list = fileStorage.list() as FileListResultType.Found
        assertTrue(NAME in list.names)
        assertFalse(OTHER_NAME in list.names)
    }

    @Test
    fun delete_existingFile_reportsDeletedThenMissing() = runBlocking {
        fileStorage.write(NAME, "a")
        assertEquals(FileDeleteResultType.Deleted, fileStorage.delete(NAME))
        assertEquals(FileReadResultType.Missing, fileStorage.read(NAME))
        assertEquals(FileDeleteResultType.Missing, fileStorage.delete(NAME))
    }

    @Test
    fun info_reportsSizeInBytesAndLastModified() = runBlocking {
        fileStorage.write(NAME, "é")
        val info = (fileStorage.info(NAME) as FileInfoResultType.Found).info
        assertEquals(2L, info.sizeBytes)
        assertTrue(info.lastModifiedMillis > 0)
    }

    @Test
    fun info_missingFile_reportsMissing() = runBlocking {
        assertEquals(FileInfoResultType.Missing, fileStorage.info(NAME))
    }

    @Test
    fun nonPlainNames_reportFailed() = runBlocking {
        for (name in listOf("", ".", "..", "a/b", "../a", "a\\b")) {
            assertTrue(name, fileStorage.read(name) is FileReadResultType.Failed)
            assertTrue(name, fileStorage.write(name, "a") is FileWriteResultType.Failed)
            assertTrue(name, fileStorage.delete(name) is FileDeleteResultType.Failed)
            assertTrue(name, fileStorage.info(name) is FileInfoResultType.Failed)
        }
    }
}
