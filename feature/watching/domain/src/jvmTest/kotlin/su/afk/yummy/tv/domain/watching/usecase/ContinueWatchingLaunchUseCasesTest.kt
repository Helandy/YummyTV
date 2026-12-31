package su.afk.yummy.tv.domain.watching.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.model.anime.AnimeVideo
import su.afk.yummy.tv.core.model.watching.ContinueWatchingRemoteProgressSwitch
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.anime.usecase.FetchAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeDetailsUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.GetCachedAnimeVideosUseCase
import su.afk.yummy.tv.domain.anime.usecase.RefreshAnimeVideosUseCase
import su.afk.yummy.tv.domain.home.model.ContinueWatchingSource
import su.afk.yummy.tv.domain.home.model.HomeContinueWatchingItem
import su.afk.yummy.tv.domain.home.usecase.MigrateContinueWatchingProgressUseCase
import su.afk.yummy.tv.domain.home.usecase.RemoveCachedContinueWatchingUseCase
import su.afk.yummy.tv.domain.videodownload.model.DownloadedEpisode
import su.afk.yummy.tv.domain.videodownload.usecase.FindDownloadedEpisodeUseCase

class ContinueWatchingLaunchUseCasesTest : BaseUnitTest() {

    private val getAnimeVideos: GetAnimeVideosUseCase = mockk()
    private val refreshAnimeVideos: RefreshAnimeVideosUseCase = mockk()
    private val migrateProgress: MigrateContinueWatchingProgressUseCase = mockk(relaxed = true)
    private val removeCachedContinueWatching: RemoveCachedContinueWatchingUseCase = mockk(relaxed = true)
    private val findDownloadedEpisode: FindDownloadedEpisodeUseCase = mockk()

    @Before
    fun setUp() {
        coEvery { findDownloadedEpisode(any(), any(), any()) } returns null
    }

    private val ep2 = video(id = 2, episode = "2")
    private val ep3 = video(id = 3, episode = "3")

    // ---------------- loading ----------------

    @Test
    fun `refresh falls back to the cache, a missing cache to nothing`() = runTest {
        val load = LoadContinueWatchingVideosUseCase(getAnimeVideos, refreshAnimeVideos)
        coEvery { refreshAnimeVideos(ANIME_ID) } throws IllegalStateException("network")
        coEvery { getAnimeVideos(ANIME_ID) } returns listOf(ep2)

        assertEquals(listOf(ep2), load(ANIME_ID, refresh = true))

        coEvery { getAnimeVideos(ANIME_ID) } throws IllegalStateException("db")
        assertTrue(load(ANIME_ID, refresh = false).isEmpty())
        assertTrue(load(0, refresh = true).isEmpty())
    }

    // ---------------- resolving ----------------

    @Test
    fun `downloaded copy of the episode is launched from the local cache`() = runTest {
        coEvery { getAnimeVideos(ANIME_ID) } returns listOf(ep2, ep3)
        coEvery { findDownloadedEpisode(ANIME_ID, "2", any()) } returns DownloadedEpisode(ANIME_ID, "2", "", id = 17L)

        val launch = resolve(entry(videoId = 2, episode = "2", positionMs = 300_000L), refresh = false)

        assertEquals(17L, launch.downloadId)
        assertEquals(300_000L, launch.resumeFromMs)
    }

    @Test
    fun `downloaded next episode resolves to the local file`() = runTest {
        val fetch: FetchAnimeVideosUseCase = mockk()
        val cached: GetCachedAnimeVideosUseCase = mockk()
        coEvery { fetch(ANIME_ID) } returns listOf(ep3)
        coEvery { findDownloadedEpisode(ANIME_ID, "3", "AniLibria") } returns
            DownloadedEpisode(ANIME_ID, "3", "AniLibria", localUri = "file:///tmp/episode.mp4")
        val resolver = ResolveContinueWatchingLaunchUseCase(
            LoadContinueWatchingVideosUseCase(getAnimeVideos, refreshAnimeVideos),
            migrateProgress,
            ResolveNextEpisodeLaunchUseCase(fetch, cached, removeCachedContinueWatching),
            findDownloadedEpisode,
        )
        val next = entry(videoId = 3, episode = "3", positionMs = 0)
            .copy(source = ContinueWatchingSource.REMOTE_NEXT_EPISODE)
        val launch = resolver(next, refreshProgressOnLaunch = false)!!
        assertEquals("file:///tmp/episode.mp4", launch.video.iframeUrl)
        assertEquals(0L, launch.resumeFromMs)
    }

    @Test
    fun `local progress resumes its own video`() = runTest {
        coEvery { getAnimeVideos(ANIME_ID) } returns listOf(ep2, ep3)

        val launch = resolve(entry(videoId = 2, episode = "2", positionMs = 300_000L), refresh = false)

        assertEquals(2, launch.video.id)
        assertEquals(300_000L, launch.resumeFromMs)
        assertNull(launch.remoteProgressSwitch)
    }

    @Test
    fun `newer progress from another device wins and is announced`() = runTest {
        val watchedOnTv = ep3.copy(watchedEndTimeSeconds = 400, watchedDateSeconds = LOCAL_UPDATED_AT / 1000 + 60)
        coEvery { refreshAnimeVideos(ANIME_ID) } returns listOf(ep2, watchedOnTv)

        val launch = resolve(entry(videoId = 2, episode = "2", positionMs = 300_000L), refresh = true)

        assertEquals(3, launch.video.id)
        assertEquals(400_000L, launch.resumeFromMs)
        assertEquals(ContinueWatchingRemoteProgressSwitch("3", 400_000L), launch.remoteProgressSwitch)
    }

    @Test
    fun `older server progress is ignored`() = runTest {
        val stale = ep3.copy(watchedEndTimeSeconds = 400, watchedDateSeconds = LOCAL_UPDATED_AT / 1000 - 60)
        coEvery { refreshAnimeVideos(ANIME_ID) } returns listOf(ep2, stale)

        val launch = resolve(entry(videoId = 2, episode = "2", positionMs = 300_000L), refresh = true)

        assertEquals(2, launch.video.id)
        assertEquals(300_000L, launch.resumeFromMs)
    }

    private val fourK = video(id = -5, episode = "2").copy(
        player = "4K",
        iframeUrl = "source://anime4k/1/1/2/AniLibria",
    )

    private fun fourKEntry(positionMs: Long) = entry(videoId = 0, episode = "2", positionMs = positionMs)
        .copy(episodeUrl = fourK.iframeUrl, playerName = "4K")

    @Test
    fun `server mirror of a 4K entry keeps 4K`() = runTest {
        val mirror = ep2.copy(watchedEndTimeSeconds = 298, watchedDateSeconds = LOCAL_UPDATED_AT / 1000 + 60)
        coEvery { refreshAnimeVideos(ANIME_ID) } returns listOf(fourK, mirror)

        val launch = resolve(fourKEntry(positionMs = 300_000L), refresh = true)

        assertEquals(fourK.iframeUrl, launch.video.iframeUrl)
        assertEquals(300_000L, launch.resumeFromMs)
        assertNull(launch.remoteProgressSwitch)
    }

    @Test
    fun `4K entry that stores the mirror video id still opens 4K`() = runTest {
        coEvery { getAnimeVideos(ANIME_ID) } returns listOf(ep2, fourK)

        val launch = resolve(fourKEntry(positionMs = 300_000L).copy(videoId = ep2.id), refresh = false)

        assertEquals(fourK.iframeUrl, launch.video.iframeUrl)
    }

    @Test
    fun `server that moved ahead of a 4K entry wins`() = runTest {
        val ahead = ep2.copy(watchedEndTimeSeconds = 900, watchedDateSeconds = LOCAL_UPDATED_AT / 1000 + 60)
        coEvery { refreshAnimeVideos(ANIME_ID) } returns listOf(fourK, ahead)

        val launch = resolve(fourKEntry(positionMs = 300_000L), refresh = true)

        assertEquals(2, launch.video.id)
        assertEquals(900_000L, launch.resumeFromMs)
    }

    @Test
    fun `unavailable 4K falls back to a supported video of the episode`() = runTest {
        coEvery { refreshAnimeVideos(ANIME_ID) } returns listOf(ep2, ep3)

        val launch = resolve(fourKEntry(positionMs = 300_000L), refresh = true)

        assertEquals(2, launch.video.id)
    }

    @Test
    fun `entry with a placeholder episode is migrated to the matched one`() = runTest {
        coEvery { getAnimeVideos(ANIME_ID) } returns listOf(ep2, ep3)

        val launch = resolve(entry(videoId = 3, episode = "", positionMs = 120_000L), refresh = false)

        assertEquals(3, launch.video.id)
        coVerify { migrateProgress(any()) }
    }

    @Test
    fun `requested playback uses TTL cache when refresh is false and refreshes when true`() = runTest {
        val getDetails: GetAnimeDetailsUseCase = mockk()
        coEvery { getDetails(ANIME_ID) } throws IllegalStateException("offline")
        coEvery { getAnimeVideos(ANIME_ID) } returns listOf(ep2, ep3)
        coEvery { refreshAnimeVideos(ANIME_ID) } returns listOf(ep2, ep3)
        val useCase = ResolveRequestedPlaybackUseCase(
            LoadContinueWatchingVideosUseCase(getAnimeVideos, refreshAnimeVideos),
            getDetails,
        )

        val guestLaunch =
            useCase(
                ANIME_ID,
                episode = "2",
                player = "Kodik",
                dubbing = "AniLibria",
                positionMs = 60_000L,
                refresh = false,
            )
        assertEquals(2, guestLaunch?.video?.id)
        coVerify(exactly = 1) { getAnimeVideos(ANIME_ID) }
        coVerify(exactly = 0) { refreshAnimeVideos(ANIME_ID) }

        val authLaunch =
            useCase(
                ANIME_ID,
                episode = "3",
                player = "Kodik",
                dubbing = "AniLibria",
                positionMs = 90_000L,
                refresh = true,
            )
        assertEquals(3, authLaunch?.video?.id)
        coVerify(exactly = 1) { refreshAnimeVideos(ANIME_ID) }
    }

    private suspend fun resolve(
        entry: HomeContinueWatchingItem,
        refresh: Boolean,
    ) = ResolveContinueWatchingLaunchUseCase(
        LoadContinueWatchingVideosUseCase(getAnimeVideos, refreshAnimeVideos),
        migrateProgress,
        ResolveNextEpisodeLaunchUseCase(mockk(), mockk(), removeCachedContinueWatching),
        findDownloadedEpisode,
    )(entry, refreshProgressOnLaunch = refresh)!!

    private fun entry(
        videoId: Int,
        episode: String,
        positionMs: Long,
    ) = HomeContinueWatchingItem(
        animeId = ANIME_ID,
        animeTitle = "Title",
        description = "",
        poster = null,
        videoId = videoId,
        episode = episode,
        episodeUrl = "https://kodik.info/seria/$videoId",
        positionMs = positionMs,
        durationMs = 1_440_000L,
        updatedAt = LOCAL_UPDATED_AT,
        playerName = "Kodik",
        dubbing = "AniLibria",
        screenshotUrl = "",
    )

    private fun video(
        id: Int,
        episode: String,
    ) = AnimeVideo(
        id = id,
        episode = episode,
        dubbing = "AniLibria",
        player = "Kodik",
        playerId = null,
        iframeUrl = "https://kodik.info/seria/$id",
        durationSeconds = 1_440,
    )

    private companion object {
        const val ANIME_ID = 42
        const val LOCAL_UPDATED_AT = 1_700_000_000_000L
    }
}
