package su.afk.yummy.tv.domain.library.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.preferences.api.AccountDataOwner
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.model.UserAnimeList
import su.afk.yummy.tv.domain.account.repository.AnimeExtrasRepository
import su.afk.yummy.tv.domain.account.repository.UserListsRepository
import su.afk.yummy.tv.domain.library.model.FAVORITE_ONLY_LIBRARY_LIST_ID
import su.afk.yummy.tv.domain.library.model.LibraryItem
import su.afk.yummy.tv.domain.library.model.RemoteLibrarySyncResult
import su.afk.yummy.tv.domain.library.repository.GuestDataTransferRepository
import su.afk.yummy.tv.domain.library.repository.LibraryRepository
import java.io.IOException

class TransferGuestLibraryToAccountUseCaseTest : BaseUnitTest() {

    private val libraryRepository: LibraryRepository = mockk(relaxed = true)
    private val guestDataTransferRepository: GuestDataTransferRepository = mockk(relaxed = true)
    private val loadRemoteSnapshot: LoadRemoteLibrarySnapshotUseCase = mockk()
    private val userListsRepository: UserListsRepository = mockk(relaxed = true)
    private val animeExtrasRepository: AnimeExtrasRepository = mockk(relaxed = true)
    private val syncRemoteLibrary: SyncRemoteLibraryUseCase = mockk()

    @Before
    fun setUp() {
        coEvery { guestDataTransferRepository.copyMissingWatchProgressFromGuest(USER_ID) } returns 0
        coEvery { guestDataTransferRepository.copyMissingWatchLaterFromGuest(USER_ID) } returns 0
        coEvery { loadRemoteSnapshot(USER_ID, true) } returns snapshot()
        coEvery { syncRemoteLibrary(USER_ID, true) } returns RemoteLibrarySyncResult.Success()
    }

    @Test
    fun `transfers guest library items, favorites, ratings, progress and watch later without clearing guest db`() =
        runTest {
            val observedOwnerIds = mutableListOf<Int?>()
            coEvery { libraryRepository.getAll() } coAnswers {
                val ownerId = currentCoroutineContext()[AccountDataOwner]?.userId
                observedOwnerIds += ownerId
                if (ownerId == 0) {
                    listOf(
                        LibraryItem(
                            animeId = 10,
                            title = "Anime 10",
                            listId = UserAnimeList.WATCHING.id,
                            isFavorite = true,
                            userRating = 9,
                        ),
                        LibraryItem(
                            animeId = 20,
                            title = "Anime 20",
                            listId = FAVORITE_ONLY_LIBRARY_LIST_ID,
                            isFavorite = true,
                        ),
                    )
                } else {
                    emptyList()
                }
            }
            coEvery { guestDataTransferRepository.copyMissingWatchProgressFromGuest(USER_ID) } returns 4
            coEvery { guestDataTransferRepository.copyMissingWatchLaterFromGuest(USER_ID) } returns 2
            val progressEvents = mutableListOf<Pair<Int, Int>>()

            val result = createUseCase()(USER_ID) { processed, total ->
                progressEvents += processed to total
            }

            assertEquals(listOf(0, USER_ID), observedOwnerIds)
            assertEquals(listOf(0 to 2, 1 to 2, 2 to 2), progressEvents)
            assertEquals(2, result.transferredLibraryCount)
            assertEquals(0, result.skippedLibraryCount)
            assertEquals(0, result.failedLibraryCount)
            assertEquals(4, result.transferredWatchProgressCount)
            assertEquals(2, result.transferredWatchLaterCount)
            assertFalse(result.hasFailures)

            coVerify(exactly = 1) { userListsRepository.setAnimeList(10, UserAnimeList.WATCHING) }
            coVerify(exactly = 1) { userListsRepository.setFavorite(10, true) }
            coVerify(exactly = 1) { animeExtrasRepository.setRating(10, 9) }
            coVerify(exactly = 1) { userListsRepository.setFavorite(20, true) }
            coVerify(exactly = 0) { userListsRepository.setAnimeList(20, any()) }
            coVerify(exactly = 2) { libraryRepository.add(any()) }
            coVerify(exactly = 1) { syncRemoteLibrary(USER_ID, true) }
            coVerify(exactly = 0) { libraryRepository.delete(any()) }
            coVerify(exactly = 0) { libraryRepository.remove(any()) }
        }

    @Test
    fun `supplements account without overwriting existing list or rating and merges favorite`() = runTest {
        coEvery { libraryRepository.getAll() } coAnswers {
            if (currentCoroutineContext()[AccountDataOwner]?.userId == 0) {
                listOf(
                    LibraryItem(
                        animeId = 10,
                        title = "Existing",
                        listId = UserAnimeList.PLANNED.id,
                        isFavorite = true,
                        userRating = 7,
                    ),
                    LibraryItem(
                        animeId = 11,
                        title = "Already Complete",
                        listId = UserAnimeList.DROPPED.id,
                        isFavorite = false,
                        userRating = 4,
                    ),
                )
            } else {
                emptyList()
            }
        }
        coEvery { loadRemoteSnapshot(USER_ID, true) } returns snapshot(
            lists = mapOf(
                UserAnimeList.WATCHING to listOf(
                    remoteItem(animeId = 10, list = UserAnimeList.WATCHING, favorite = false).copy(userRating = 10),
                    remoteItem(animeId = 11, list = UserAnimeList.COMPLETED, favorite = true).copy(userRating = 8),
                ),
            ),
        )

        val result = createUseCase()(USER_ID)

        assertEquals(1, result.transferredLibraryCount)
        assertEquals(1, result.skippedLibraryCount)
        assertEquals(0, result.failedLibraryCount)

        coVerify(exactly = 0) { userListsRepository.setAnimeList(10, any()) }
        coVerify(exactly = 0) { animeExtrasRepository.setRating(10, any()) }
        coVerify(exactly = 1) { userListsRepository.setFavorite(10, true) }
        coVerify(exactly = 0) { userListsRepository.setAnimeList(11, any()) }
        coVerify(exactly = 0) { userListsRepository.setFavorite(11, any()) }
        coVerify(exactly = 0) { animeExtrasRepository.setRating(11, any()) }
    }

    @Test
    fun `retries transient failure and succeeds`() = runTest {
        coEvery { libraryRepository.getAll() } coAnswers {
            if (currentCoroutineContext()[AccountDataOwner]?.userId == 0) {
                listOf(LibraryItem(animeId = 1, title = "Flaky", listId = UserAnimeList.WATCHING.id))
            } else {
                emptyList()
            }
        }
        var attempts = 0
        coEvery { userListsRepository.setAnimeList(1, UserAnimeList.WATCHING) } coAnswers {
            attempts++
            if (attempts == 1) throw IOException("transient")
        }

        val result = createUseCase()(USER_ID)

        assertEquals(2, attempts)
        assertEquals(1, result.transferredLibraryCount)
        assertEquals(0, result.failedLibraryCount)
    }

    @Test
    fun `partial failure reports failed count and still transfers remaining items`() = runTest {
        coEvery { libraryRepository.getAll() } coAnswers {
            if (currentCoroutineContext()[AccountDataOwner]?.userId == 0) {
                listOf(
                    LibraryItem(animeId = 1, title = "Fail", listId = UserAnimeList.WATCHING.id),
                    LibraryItem(animeId = 2, title = "Ok", listId = UserAnimeList.PLANNED.id),
                )
            } else {
                emptyList()
            }
        }
        coEvery { userListsRepository.setAnimeList(1, UserAnimeList.WATCHING) } throws IllegalStateException("400")

        val result = createUseCase()(USER_ID)

        assertEquals(1, result.transferredLibraryCount)
        assertEquals(1, result.failedLibraryCount)
        assertTrue(result.hasFailures)
        coVerify(exactly = 1) { userListsRepository.setAnimeList(2, UserAnimeList.PLANNED) }
        coVerify(exactly = 1) { syncRemoteLibrary(USER_ID, true) }
    }

    @Test
    fun `copies only progress and watch later when guest library is empty`() = runTest {
        coEvery { libraryRepository.getAll() } returns emptyList()
        coEvery { guestDataTransferRepository.copyMissingWatchProgressFromGuest(USER_ID) } returns 3
        coEvery { guestDataTransferRepository.copyMissingWatchLaterFromGuest(USER_ID) } returns 1

        val result = createUseCase()(USER_ID)

        assertEquals(0, result.transferredLibraryCount)
        assertEquals(3, result.transferredWatchProgressCount)
        assertEquals(1, result.transferredWatchLaterCount)
        coVerify(exactly = 0) { loadRemoteSnapshot(any(), any()) }
        coVerify(exactly = 0) { syncRemoteLibrary(any(), any()) }
    }

    private fun createUseCase() = TransferGuestLibraryToAccountUseCase(
        libraryRepository = libraryRepository,
        guestDataTransferRepository = guestDataTransferRepository,
        loadRemoteSnapshot = loadRemoteSnapshot,
        userListsRepository = userListsRepository,
        animeExtrasRepository = animeExtrasRepository,
        syncRemoteLibrary = syncRemoteLibrary,
        requestDelayMs = 0L,
    )

    private companion object {
        const val USER_ID = 42
    }
}
