package su.afk.yummy.tv.core.error.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InMemoryRetryStorageTest {
    @Test
    fun consumeUsesLastActionOnceAndRemoveDiscardsIt() {
        val storage = InMemoryRetryStorage()
        var value = 0
        storage.put("key") { value = 1 }
        storage.put("key") { value = 2 }
        storage.put("other") { value = 3 }
        storage.remove("other")
        assertNull(storage.consume("other"))
        storage.consume("key")?.invoke()
        assertEquals(2, value)
        assertNull(storage.consume("key"))
    }
}
