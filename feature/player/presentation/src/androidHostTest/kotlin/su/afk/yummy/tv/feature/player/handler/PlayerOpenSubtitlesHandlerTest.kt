package su.afk.yummy.tv.feature.player.handler

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.jetbrains.compose.resources.StringResource
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.anime.AnimeSubtitleTarget
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.domain.anime.repository.AnimeDetailsRepository
import su.afk.yummy.tv.domain.anime.repository.AnimeEpisodeMetadataRepository
import su.afk.yummy.tv.domain.player.model.opensubtitles.ExternalSubtitleTrack
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesItem
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesMediaType
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchQuery
import su.afk.yummy.tv.domain.player.model.opensubtitles.OpenSubtitlesSearchResult
import su.afk.yummy.tv.domain.player.usecase.DownloadOpenSubtitlesTrackUseCase
import su.afk.yummy.tv.domain.player.usecase.SearchOpenSubtitlesUseCase
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.host.PlayerStateHost

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerOpenSubtitlesHandlerTest {

    private val searchUseCase: SearchOpenSubtitlesUseCase = mockk()
    private val downloadUseCase: DownloadOpenSubtitlesTrackUseCase = mockk()
    private val episodeMetadataRepo: AnimeEpisodeMetadataRepository = mockk()
    private val detailsRepo: AnimeDetailsRepository = mockk()
    private val settingsStore: PlayerSettingsStore = mockk(relaxed = true)
    private val strings: StringProvider = mockk { every { getString(any<StringResource>()) } returns "error" }

    private fun createHandler() = PlayerOpenSubtitlesHandler(
        searchOpenSubtitles = searchUseCase,
        downloadOpenSubtitles = downloadUseCase,
        episodeMetadataRepository = episodeMetadataRepo,
        detailsRepository = detailsRepo,
        settingsStore = settingsStore,
        strings = strings,
    )

    private class FakeHost(
        override val scope: CoroutineScope,
        initial: PlayerState.State,
    ) : PlayerStateHost {
        override var state: PlayerState.State = initial
            private set

        override fun update(reducer: PlayerState.State.() -> PlayerState.State) {
            state = state.reducer()
        }
    }

    @Test
    fun `auto search uses imdbId, season, and episodeOffset from metadata`() = runTest {
        coEvery { episodeMetadataRepo.getAnimeSubtitleTarget(10) } returns AnimeSubtitleTarget(
            imdbId = "tt2560140",
            seasonNumber = 2,
            episodeOffset = 12,
        )
        coEvery { detailsRepo.getAnimeDetails(10) } throws NoSuchElementException("not cached")
        val captured = mutableListOf<OpenSubtitlesSearchQuery>()
        coEvery { searchUseCase(capture(captured)) } returns OpenSubtitlesSearchResult(
            items = listOf(OpenSubtitlesItem("1", "https://subs/1.srt", "rus", "[RU] Ep")),
            totalAvailableCount = 1,
            usedImdbId = "tt2560140",
            mediaType = OpenSubtitlesMediaType.SERIES,
            season = 2,
            episode = 15,
        )

        val host = FakeHost(
            scope = this,
            initial = PlayerState.State(animeId = 10, animeTitle = "Attack on Titan"),
        )
        val handler = createHandler()

        handler.onSheetOpened(host)
        advanceUntilIdle()

        assertEquals("tt2560140", captured.single().imdbId)
        assertEquals(2, captured.single().season)
        assertEquals(13, captured.single().episode) // parsed default 1 + offset 12
        assertEquals("ru", captured.single().language)
        assertEquals(1, host.state.openSubtitles.items.size)
    }

    @Test
    fun `selecting track downloads srt, clears Alloha subtitle, and saves position`() = runTest {
        val item = OpenSubtitlesItem("7", "https://subs/7.srt", "rus", "[RU] Track")
        val track = ExternalSubtitleTrack("7", "[RU] Track", "file:///cache/os_7.srt", "rus")
        coEvery { downloadUseCase(item) } returns track

        val host = FakeHost(
            scope = this,
            initial = PlayerState.State(
                selectedAllohaSubtitleIndex = 1,
                subtitleSyncOffsetMs = 1500L,
            ),
        )
        val handler = createHandler()

        handler.onTrackSelected(host, item, positionMs = 45_000L)
        advanceUntilIdle()

        assertEquals(track, host.state.activeExternalSubtitle)
        assertNull(host.state.selectedAllohaSubtitleIndex)
        assertEquals(0L, host.state.subtitleSyncOffsetMs)
        assertEquals(45_000L, host.state.playbackPositionMs)
    }

    @Test
    fun `language change persists preference and clamps sync offset`() = runTest {
        val host = FakeHost(scope = this, initial = PlayerState.State())
        val handler = createHandler()

        handler.onLanguageChanged(host, "EN")
        handler.onSubtitleSyncOffsetChanged(host, 999_000L)
        advanceUntilIdle()

        assertEquals("en", host.state.openSubtitles.language)
        coVerify { settingsStore.setOpenSubtitlesLanguage("en") }
        assertEquals(PlayerOpenSubtitlesHandler.MAX_SYNC_OFFSET_MS, host.state.subtitleSyncOffsetMs)
    }
}
