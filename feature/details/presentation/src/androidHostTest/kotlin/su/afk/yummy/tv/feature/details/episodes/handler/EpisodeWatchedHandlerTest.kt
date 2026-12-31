package su.afk.yummy.tv.feature.details.episodes.handler

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.mutation.PendingMutation
import su.afk.yummy.tv.core.model.mutation.PendingMutationQueue
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.account.usecase.RemoveWatchedVideosUseCase
import su.afk.yummy.tv.domain.account.usecase.SaveVideoWatchProgressUseCase
import su.afk.yummy.tv.domain.account.usecase.SyncVideoWatchesUseCase
import su.afk.yummy.tv.domain.player.usecase.ClearEpisodeWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.MarkEpisodeWatchedLocallyUseCase
import su.afk.yummy.tv.feature.details.episodes.EpisodesState
import su.afk.yummy.tv.feature.details.episodes.handler.EpisodeMeta
import su.afk.yummy.tv.feature.details.model.DetailsWatchProgressIndex
import java.io.IOException

class EpisodeWatchedHandlerTest : BaseUnitTest() {

    private val markLocally: MarkEpisodeWatchedLocallyUseCase = mockk(relaxed = true)
    private val clearProgress: ClearEpisodeWatchProgressUseCase = mockk(relaxed = true)
    private val saveVideoWatchProgress: SaveVideoWatchProgressUseCase = mockk()
    private val syncVideoWatches: SyncVideoWatchesUseCase = mockk()
    private val removeWatchedVideos: RemoveWatchedVideosUseCase = mockk()
    private val pendingMutationQueue: PendingMutationQueue = mockk()

    private val meta = EpisodeMeta("Title", "poster", "shot")
    private val anilibria = video(id = 11, dubbing = "AniLibria", durationSeconds = null)
    private val dream = video(id = 12, dubbing = "Dream Cast", durationSeconds = 1_380)

    @Test
    fun `mark goes to the video with existing progress and its known duration`() = runTest {
        coEvery { saveVideoWatchProgress(any(), any(), any(), any()) } returns true
        val existing = progress(videoId = 11, durationMs = 1_500_000L)

        val ok = createHandler().markWatched(
            ANIME_ID,
            "3",
            listOf(dream, anilibria),
            "Dream Cast",
            existing,
            meta,
            isSignedIn = true,
        )

        assertTrue(ok)
        coVerify {
            markLocally(
                ANIME_ID, "3", 11, anilibria.iframeUrl, 1_500_000L,
                "Title", "poster", "Kodik", "AniLibria", "shot",
            )
        }
        // На сервер — у конца серии и без «просмотренных секунд».
        coVerify {
            saveVideoWatchProgress(videoId = 11, timeSeconds = 1_490, durationSeconds = 1_500, times = emptyList())
        }
    }

    @Test
    fun `without progress the title's best dubbing and the episode duration are used`() = runTest {
        coEvery { saveVideoWatchProgress(any(), any(), any(), any()) } returns true

        createHandler().markWatched(
            ANIME_ID,
            "3",
            listOf(anilibria, dream),
            "Dream Cast",
            null,
            meta,
            isSignedIn = true,
        )

        coVerify { markLocally(any(), any(), 12, any(), 1_380_000L, any(), any(), any(), "Dream Cast", any()) }
    }

    @Test
    fun `unknown duration falls back to a typical episode`() = runTest {
        createHandler().markWatched(ANIME_ID, "3", listOf(anilibria), "", null, meta, isSignedIn = false)

        coVerify { markLocally(any(), any(), 11, any(), 24 * 60 * 1_000L, any(), any(), any(), any(), any()) }
        coVerify(exactly = 0) { saveVideoWatchProgress(any(), any(), any(), any()) }
    }

    @Test
    fun `episode without videos is a no-op`() = runTest {
        assertTrue(createHandler().markWatched(ANIME_ID, "3", emptyList(), "", null, meta, isSignedIn = true))
        coVerify(exactly = 0) { markLocally(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `offline mark is queued and counts as success, a rejection does not`() = runTest {
        val offline = IOException("offline")
        coEvery { saveVideoWatchProgress(any(), any(), any(), any()) } throws offline
        coEvery { pendingMutationQueue.enqueueOnNetworkFailure(any(), offline) } returns true
        val handler = createHandler()

        assertTrue(handler.markWatched(ANIME_ID, "3", listOf(dream), "", null, meta, isSignedIn = true))
        coVerify {
            pendingMutationQueue.enqueueOnNetworkFailure(PendingMutation.MarkWatched(12, 1_370, 1_380), offline)
        }

        val rejected = IllegalStateException("400")
        coEvery { saveVideoWatchProgress(any(), any(), any(), any()) } throws rejected
        coEvery { pendingMutationQueue.enqueueOnNetworkFailure(any(), rejected) } returns false
        assertFalse(handler.markWatched(ANIME_ID, "3", listOf(dream), "", null, meta, isSignedIn = true))
    }

    @Test
    fun `unmark clears every dubbing of the episode on the server`() = runTest {
        coEvery { removeWatchedVideos(any()) } returns true

        val ok = createHandler().unmarkWatched(
            ANIME_ID,
            "3",
            listOf(anilibria, dream, video(id = 0, dubbing = "X")),
            isSignedIn = true,
        )

        assertTrue(ok)
        coVerify { clearProgress(ANIME_ID, "3") }
        coVerify { removeWatchedVideos(listOf(11, 12)) }
    }

    @Test
    fun `guest unmark stays local`() = runTest {
        assertTrue(createHandler().unmarkWatched(ANIME_ID, "3", listOf(anilibria), isSignedIn = false))

        coVerify { clearProgress(ANIME_ID, "3") }
        coVerify(exactly = 0) { removeWatchedVideos(any()) }
    }

    @Test
    fun `setWatchedThrough marks multiple episodes with a single batch POST instead of per-episode PUT`() = runTest {
        coEvery { syncVideoWatches(any()) } returns true
        val ep1 = video(id = 101, dubbing = "Dream Cast", durationSeconds = 1_400, episode = "1")
        val ep2 = video(id = 102, dubbing = "Dream Cast", durationSeconds = 1_420, episode = "2")
        val ep3 = video(id = 103, dubbing = "Dream Cast", durationSeconds = 1_440, episode = "3")
        val groups = listOf(
            EpisodesState.EpisodeGroup("1", persistentListOf(ep1)),
            EpisodesState.EpisodeGroup("2", persistentListOf(ep2)),
            EpisodesState.EpisodeGroup("3", persistentListOf(ep3)),
        )

        val ok = createHandler().setWatchedThrough(
            animeId = ANIME_ID,
            groups = groups,
            targetEpisode = "2",
            progressProvider = { DetailsWatchProgressIndex.Empty },
            watched = true,
            bestDubbing = "Dream Cast",
            meta = meta,
            isSignedIn = true,
        )

        assertTrue(ok)
        coVerify(exactly = 0) { saveVideoWatchProgress(any(), any(), any(), any()) }
        coVerify(exactly = 1) {
            syncVideoWatches(
                match { items ->
                    items.map { it.videoId to it.timeSeconds } == listOf(101 to 1_390, 102 to 1_410)
                },
            )
        }
    }

    @Test
    fun `setWatchedThrough unmarks multiple episodes with a single DELETE`() = runTest {
        coEvery { removeWatchedVideos(any()) } returns true
        val ep1 = video(id = 101, dubbing = "Dream Cast", durationSeconds = 1_400, episode = "1")
        val ep2 = video(id = 102, dubbing = "Dream Cast", durationSeconds = 1_420, episode = "2")
        val groups = listOf(
            EpisodesState.EpisodeGroup("1", persistentListOf(ep1)),
            EpisodesState.EpisodeGroup("2", persistentListOf(ep2)),
        )
        val index = DetailsWatchProgressIndex.merge(
            animeId = ANIME_ID,
            localEntries = listOf(
                AnimeWatchProgress(ANIME_ID, "1", 101, "", 1_400_000L, 1_400_000L, 1L),
                AnimeWatchProgress(ANIME_ID, "2", 102, "", 1_420_000L, 1_420_000L, 1L),
            ),
            videos = listOf(ep1, ep2),
        )

        val ok = createHandler().setWatchedThrough(
            animeId = ANIME_ID,
            groups = groups,
            targetEpisode = "2",
            progressProvider = { index },
            watched = false,
            bestDubbing = "Dream Cast",
            meta = meta,
            isSignedIn = true,
        )

        assertTrue(ok)
        coVerify(exactly = 1) { removeWatchedVideos(listOf(101, 102)) }
    }

    private fun video(
        id: Int,
        dubbing: String,
        durationSeconds: Int? = null,
        episode: String = "3",
    ) = AnimeVideo(
        id = id,
        episode = episode,
        dubbing = dubbing,
        player = "Kodik",
        playerId = null,
        iframeUrl = "https://kodik.info/$id",
        durationSeconds = durationSeconds,
    )

    private fun progress(
        videoId: Int,
        durationMs: Long,
    ) = AnimeWatchProgress(
        animeId = ANIME_ID,
        episode = "3",
        videoId = videoId,
        episodeUrl = "",
        positionMs = 60_000L,
        durationMs = durationMs,
        updatedAt = 1L,
    )

    private fun createHandler() = createEpisodeWatchedHandler(
        markEpisodeWatchedLocally = markLocally,
        clearEpisodeWatchProgress = clearProgress,
        saveVideoWatchProgress = saveVideoWatchProgress,
        syncVideoWatches = syncVideoWatches,
        removeWatchedVideos = removeWatchedVideos,
        pendingMutationQueue = pendingMutationQueue,
    )

    private companion object {
        const val ANIME_ID = 42
    }
}
