package su.afk.yummy.schedule

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import su.afk.yummy.schedule.data.repository.ScheduleCacheRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.hours

class ScheduleCacheRepositoryTest {
    @Test
    fun preservesStaleRowsButPropagatesCancellation() = runTest {
        val repository = ScheduleCacheRepository()
        suspend fun load(fetch: suspend () -> String) = repository.load(
            read = { "cached" },
            age = { 2.hours },
            fetch = fetch,
            store = {},
            decode = { it },
        )
        assertEquals("cached", load { error("offline") })
        assertFailsWith<CancellationException> { load { throw CancellationException() } }
        assertEquals("updated", load { "updated" })
    }
}
