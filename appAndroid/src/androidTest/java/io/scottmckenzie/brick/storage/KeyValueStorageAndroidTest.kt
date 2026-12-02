package io.scottmckenzie.brick.storage

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val KEY = "keyValueStorage-test"

@RunWith(AndroidJUnit4::class)
class KeyValueStorageAndroidTest {

    private val keyValueStorage get() = KeyValueStorageAndroid(InstrumentationRegistry.getInstrumentation().targetContext)

    @Before
    @After
    fun cleanUp() = runBlocking {
        keyValueStorage.remove(KEY)
        Unit
    }

    @Test
    fun get_missingKey_reportsMissing() = runBlocking {
        assertEquals(StoreGetResultType.Missing, keyValueStorage.get(KEY))
    }

    @Test
    fun set_thenGet_returnsValue() = runBlocking {
        assertEquals(StoreWriteResultType.Success, keyValueStorage.set(KEY, "a"))
        assertEquals(StoreGetResultType.Found("a"), keyValueStorage.get(KEY))
    }

    @Test
    fun set_existingKey_replacesValue() = runBlocking {
        keyValueStorage.set(KEY, "old")
        keyValueStorage.set(KEY, "new")
        assertEquals(StoreGetResultType.Found("new"), keyValueStorage.get(KEY))
    }

    @Test
    fun remove_thenGet_reportsMissing() = runBlocking {
        keyValueStorage.set(KEY, "a")
        assertEquals(StoreWriteResultType.Success, keyValueStorage.remove(KEY))
        assertEquals(StoreGetResultType.Missing, keyValueStorage.get(KEY))
    }

    @Test
    fun remove_missingKey_succeeds() = runBlocking {
        assertEquals(StoreWriteResultType.Success, keyValueStorage.remove(KEY))
    }

    @Test
    fun value_survivesNewInstance() = runBlocking {
        keyValueStorage.set(KEY, "a")
        val fresh = KeyValueStorageAndroid(InstrumentationRegistry.getInstrumentation().targetContext)
        assertEquals(StoreGetResultType.Found("a"), fresh.get(KEY))
    }
}
