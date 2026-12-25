package su.afk.yummy.tv.data.catalog.repository

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogPageRepositoryTest {
    @Test
    fun mirrorHasShortTtlAndCannotReplaceSavedPage() = runTest {
        val now = 100_000_000L
        val repository = CatalogPageRepository<Int, List<Int>, List<Int>> { now }
        var saved: List<Int>? = null
        suspend fun load() = repository.load(
            forceRefresh = true,
            read = { saved },
            isFresh = { _, _ -> false },
            toDomain = { it },
            fetch = { listOf(1) to true },
            checkMirror = { check(saved == null) },
            save = { rows, timestamp, prune ->
                assertEquals(now - 55 * 60_000L, timestamp)
                assertEquals(0L, prune)
                rows.also { saved = it }
            },
        )
        assertEquals(listOf(1), load())
        saved = listOf(2)
        assertEquals(listOf(2), load())
    }
}
