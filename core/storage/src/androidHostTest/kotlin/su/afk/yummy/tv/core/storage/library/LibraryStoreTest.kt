package su.afk.yummy.tv.core.storage.library

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Test
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.testing.BaseUnitTest

class LibraryStoreTest : BaseUnitTest() {

    private val dao = mockk<LibraryDao>(relaxed = true)
    private val owner = MutableStateFlow(1)
    private val store = LibraryStore(dao, owner)

    @Test
    fun `observeAll switches dao query when active owner changes`() = runTest {
        val first = listOf(LibraryEntry(animeId = 10, title = "A", ownerId = 1))
        val second = listOf(LibraryEntry(animeId = 20, title = "B", ownerId = 2))
        every { dao.observeAll(1) } returns flowOf(first)
        every { dao.observeAll(2) } returns flowOf(second)

        assertEquals(first, store.observeAll().first())
        owner.value = 2
        assertEquals(second, store.observeAll().first())
    }

    @Test
    fun `add and getAll honor AccountDataOwner context over active flow`() = runTest {
        val entry = LibraryEntry(animeId = 42, title = "Anime", ownerId = 0)
        coEvery { dao.getAll(7) } returns listOf(entry.copy(ownerId = 7))

        withContext(AccountDataOwner(7)) {
            store.add(entry)
            val result = store.getAll()
            assertEquals(listOf(entry.copy(ownerId = 7)), result)
        }

        coVerify(exactly = 1) { dao.add(entry.copy(ownerId = 7)) }
        coVerify(exactly = 1) { dao.getAll(7) }
    }
}
