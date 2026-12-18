package su.afk.yummy.tv.android.outbox

import io.ktor.client.plugins.ResponseException
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.preferences.api.YaniAccountSettingsStore
import su.afk.yummy.tv.core.storage.outbox.MarkWatchedPayload
import su.afk.yummy.tv.core.storage.outbox.PendingMutationEntry
import su.afk.yummy.tv.core.storage.outbox.PendingMutationOutbox
import su.afk.yummy.tv.core.storage.outbox.PendingMutationTypes
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.data.main.outbox.PendingMutationFlushRunner
import su.afk.yummy.tv.domain.account.usecase.DeleteAnimeRatingUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.RemoveWatchedVideosUseCase
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeFavoriteUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeListUseCase
import su.afk.yummy.tv.domain.account.usecase.SetAnimeRatingUseCase
import su.afk.yummy.tv.domain.reviews.usecase.VoteReviewUseCase
import java.io.IOException

class PendingMutationFlushRunnerTest : BaseUnitTest() {

    private val activeUserId = MutableStateFlow(42)
    private val outbox: PendingMutationOutbox = mockk(relaxed = true)
    private val saveVideoWatchProgress: SaveVideoWatchProgressUseCase = mockk()
    private val removeAnimeList: RemoveAnimeListUseCase = mockk()

    private fun runner() = PendingMutationFlushRunner(
        outbox = outbox,
        settings = mockk<YaniAccountSettingsStore> { every { yaniUserId } returns activeUserId },
        saveVideoWatchProgress = saveVideoWatchProgress,
        removeWatchedVideos = mockk<RemoveWatchedVideosUseCase>(),
        setAnimeList = mockk<SetAnimeListUseCase>(),
        removeAnimeList = removeAnimeList,
        setAnimeFavorite = mockk<SetAnimeFavoriteUseCase>(),
        setAnimeRating = mockk<SetAnimeRatingUseCase>(),
        deleteAnimeRating = mockk<DeleteAnimeRatingUseCase>(),
        voteReview = mockk<VoteReviewUseCase>(),
    )

    private fun removeList(id: Long, attempts: Int = 0) =
        PendingMutationEntry(id, PendingMutationTypes.REMOVE_LIST, "1", attemptCount = attempts, ownerId = 42)

    private fun responseError(code: Int): ResponseException {
        val response = mockk<HttpResponse> { every { status } returns HttpStatusCode.fromValue(code) }
        return ResponseException(response, "body")
    }

    @Test
    fun `очередь другого аккаунта не отправляется и не удаляется`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1).copy(ownerId = 99))

        assertTrue(runner().flush())

        coVerify(exactly = 0) { removeAnimeList(any()) }
        coVerify(exactly = 0) { outbox.remove(any()) }
    }

    @Test
    fun `смена аккаунта между запросами оставляет остальные записи прежнему владельцу`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1), removeList(2))
        coEvery { removeAnimeList(1) } returns Unit
        coEvery { outbox.remove(1) } answers { activeUserId.value = 99 }

        assertTrue(runner().flush())

        coVerify(exactly = 1) { removeAnimeList(1) }
        coVerify(exactly = 0) { outbox.remove(2) }
    }

    @Test
    fun `доставленная запись удаляется, очередь пуста`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1))
        coEvery { removeAnimeList(1) } returns Unit

        assertTrue(runner().flush())

        coVerify { outbox.remove(1) }
    }

    @Test
    fun `401 не стирает запись, а считается попыткой`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1))
        coEvery { removeAnimeList(1) } throws responseError(401)

        assertFalse(runner().flush())

        coVerify(exactly = 0) { outbox.remove(any()) }
        coVerify { outbox.recordAttemptFailure(1) }
    }

    @Test
    fun `постоянный отказ 404 удаляет запись и не останавливает очередь`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1), removeList(2))
        coEvery { removeAnimeList(1) } throws responseError(404) andThen Unit

        assertTrue(runner().flush())

        coVerify { outbox.remove(1) }
        coVerify { outbox.remove(2) }
    }

    @Test
    fun `без сети попытки не тратятся и порядок сохраняется`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1), removeList(2))
        coEvery { removeAnimeList(any()) } throws IOException("offline")

        assertFalse(runner().flush())

        coVerify(exactly = 0) { outbox.recordAttemptFailure(any()) }
        coVerify(exactly = 0) { outbox.remove(any()) }
        coVerify(exactly = 1) { removeAnimeList(any()) }
    }

    @Test
    fun `5xx после лимита попыток убирает запись`() = runTest {
        coEvery { outbox.pending() } returns listOf(removeList(1, attempts = 7))
        coEvery { removeAnimeList(1) } throws responseError(503)

        assertTrue(runner().flush())

        coVerify { outbox.remove(1) }
    }

    @Test
    fun `false от сервера сохраняет прогресс в очереди`() = runTest {
        val payload = MarkWatchedPayload(videoId = 9, timeSeconds = 120, durationSeconds = 1400, times = listOf(1, 2))
        coEvery { outbox.pending() } returns listOf(
            PendingMutationEntry(1, PendingMutationTypes.MARK_WATCHED, payload.encode(), ownerId = 42),
        )
        coEvery { saveVideoWatchProgress(any(), any(), any(), any()) } returns false
        assertFalse(runner().flush())
        coVerify(exactly = 0) { outbox.remove(any()) }
        coVerify(exactly = 0) { outbox.recordAttemptFailure(any()) }
    }

    @Test
    fun `секунды просмотра уходят вместе с позицией`() = runTest {
        val payload = MarkWatchedPayload(videoId = 9, timeSeconds = 120, durationSeconds = 1_400, times = listOf(1, 2, 3, 50))
        coEvery { outbox.pending() } returns listOf(
            PendingMutationEntry(1, PendingMutationTypes.MARK_WATCHED, payload.encode(), ownerId = 42),
        )
        coEvery { saveVideoWatchProgress(any(), any(), any(), any()) } returns true

        assertTrue(runner().flush())

        coVerify { saveVideoWatchProgress(9, 120, 1_400, listOf(1, 2, 3, 50)) }
    }
}
