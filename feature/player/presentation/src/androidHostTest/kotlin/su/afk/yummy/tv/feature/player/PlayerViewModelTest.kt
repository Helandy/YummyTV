package su.afk.yummy.tv.feature.player

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.StringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.error.api.ErrorHandler
import su.afk.yummy.tv.core.error.api.RetryStorage
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.settings.PlayerResizeMode
import su.afk.yummy.tv.core.model.settings.PlayerSubtitleStyleSettings
import su.afk.yummy.tv.core.navigation.manager.INavigationManager
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.core.testing.collectEmissions
import su.afk.yummy.tv.domain.videodownload.model.VideoDownloadItem
import su.afk.yummy.tv.feature.player.behavior.AllohaSourceBehavior
import su.afk.yummy.tv.feature.player.behavior.DefaultSourceBehavior
import su.afk.yummy.tv.feature.player.delegate.PlayerNavigationDelegate
import su.afk.yummy.tv.feature.player.delegate.PlayerOfflineSourceLoader
import su.afk.yummy.tv.feature.player.delegate.PlayerPreferencesBinder
import su.afk.yummy.tv.feature.player.handler.PlayerArtworkHandler
import su.afk.yummy.tv.feature.player.handler.PlayerDisplaySettingsHandler
import su.afk.yummy.tv.feature.player.handler.PlayerFinalEpisodeActionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerLibraryAutoListHandler
import su.afk.yummy.tv.feature.player.handler.PlayerPlaybackProgressHandler
import su.afk.yummy.tv.feature.player.handler.PlayerProgressSaveRequest
import su.afk.yummy.tv.feature.player.handler.PlayerSourceGraphLoadResult
import su.afk.yummy.tv.feature.player.handler.PlayerSourceSelectionHandler
import su.afk.yummy.tv.feature.player.handler.PlayerSourceStreamHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamLoadResult
import su.afk.yummy.tv.feature.player.host.PlayerHostNavigation
import su.afk.yummy.tv.feature.player.mapper.PlayerDestinationStateMapper
import su.afk.yummy.tv.feature.player.model.PlayerFinalEpisodeAction
import su.afk.yummy.tv.feature.player.model.PlayerNextEpisodeSource
import su.afk.yummy.tv.feature.player.model.PlayerProgressSnapshot
import su.afk.yummy.tv.feature.player.model.PlayerServers
import su.afk.yummy.tv.feature.player.model.PlayerSkipType
import su.afk.yummy.tv.feature.player.navigator.PlayerDestination
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_download_corrupted
import su.afk.yummy.tv.feature.player.resources.player_local_file_access_denied
import su.afk.yummy.tv.feature.player.resources.player_toast_decoder_may_struggle

class PlayerViewModelTest : BaseUnitTest() {

    private val errorHandler: ErrorHandler = mockk(relaxed = true)
    private val retryStorage: RetryStorage = mockk(relaxed = true)
    private val nav: INavigationManager = mockk(relaxed = true)
    private val sourceStreamHandler: PlayerSourceStreamHandler = mockk()
    private val playbackProgressHandler: PlayerPlaybackProgressHandler = mockk(relaxed = true)
    private val preferences: PlayerPreferencesBinder = mockk(relaxed = true)
    private val displaySettings: PlayerDisplaySettingsHandler = mockk(relaxed = true)
    private val finalEpisodeActionHandler: PlayerFinalEpisodeActionHandler = mockk()
    private val artworkHandler: PlayerArtworkHandler = mockk()
    private val offlineSources: PlayerOfflineSourceLoader = mockk()
    private val navigation: PlayerNavigationDelegate = mockk(relaxed = true)
    private val strings: StringProvider = mockk()
    private val analytics: PlayerAnalytics = mockk(relaxed = true)
    private val libraryAutoListHandler: PlayerLibraryAutoListHandler = mockk(relaxed = true)
    private val allohaSource: AllohaSourceBehavior = mockk(relaxed = true)
    private val defaultSource: DefaultSourceBehavior = mockk(relaxed = true)
    private val offline = MutableStateFlow(false)
    private val connectivity: NetworkConnectivityMonitor = mockk { every { isOffline } returns offline }

    private val streamState = PlayerState.State(
        streamUrl = STREAM_URL,
        selectedQuality = "720p",
        streamQualityMap = linkedMapOf("480p" to "url480", "720p" to STREAM_URL),
    )
    private val finalAction = PlayerFinalEpisodeAction.Loading

    @Before
    fun setUp() {
        every { strings.getString(any<StringResource>()) } returns "stream error"
        every { strings.getString(any<StringResource>(), *anyVararg()) } returns "fallback toast"
        coEvery { finalEpisodeActionHandler.resolve(any()) } returns finalAction
        coEvery { artworkHandler.resolve(any()) } returns null
        coEvery { sourceStreamHandler.loadSourceGraph(any(), any(), any(), any(), any(), any()) } returns
            PlayerSourceGraphLoadResult.Ignore
        every { sourceStreamHandler.preparingStreamLoad(any(), any()) } answers { firstArg() }
        every { sourceStreamHandler.preparingStreamResolve(any(), any()) } answers { firstArg() }
        every { sourceStreamHandler.playbackErrorMessage(any(), any()) } returns "friendly error"
        every { sourceStreamHandler.releaseStreamSessions() } returns Unit
        coEvery {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        } returns PlayerStreamLoadResult.State(state = streamState, consumedDestinationResume = false)
    }

    /** Поток с одним качеством: при ошибке снижать нечего, сразу показывается экран ошибки. */
    private fun useSingleQualityStream() {
        coEvery {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        } returns PlayerStreamLoadResult.State(
            state = streamState.copy(selectedQuality = "480p", streamQualityMap = linkedMapOf("480p" to STREAM_URL)),
            consumedDestinationResume = false,
        )
    }

    private fun useDreamerscastStream(selected: String) {
        val qualities = linkedMapOf(
            "480p" to "https://cdn.test/v/480.m3u8",
            "720p" to "https://cdn.test/v/720.m3u8",
            "1080p" to "https://cdn.test/v/1080.m3u8",
        )
        coEvery {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        } returns PlayerStreamLoadResult.State(
            state = streamState.copy(
                streamUrl = "https://play.dreamerscast.com/hls/test/master.m3u8",
                selectedQuality = selected,
                streamQualityMap = qualities,
            ),
            consumedDestinationResume = false,
        )
    }

    @Test
    fun `server timeout preserves subtitles quality and position and only playing confirms the server`() {
        val streams = linkedMapOf(
            "A" to linkedMapOf("720p" to STREAM_URL),
            "B" to linkedMapOf("360p" to "b360"),
            "C" to linkedMapOf("720p" to "c720"),
        )
        coEvery { sourceStreamHandler.rememberServer(any()) } returns Unit
        coEvery {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        } returns PlayerStreamLoadResult.State(
            state = streamState.copy(
                servers = PlayerServers(streams, "A"),
                streamQualityMap = streams.getValue("A"),
                selectedAllohaSubtitleIndex = 2,
            ),
            consumedDestinationResume = false,
        )
        val vm = createViewModel()
        vm.setEvent(
            PlayerState.Event.PlaybackError("timeout", "ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT", positionMs = 4567L),
        )
        assertEquals("C", vm.currentState.servers?.selected)
        assertEquals("720p", vm.currentState.selectedQuality)
        assertEquals("c720", vm.currentState.streamUrl)
        assertEquals(4567L, vm.currentState.resumeFromMs)
        assertEquals(2, vm.currentState.selectedAllohaSubtitleIndex)
        vm.setEvent(PlayerState.Event.PlaybackReady)
        coVerify(exactly = 0) { sourceStreamHandler.rememberServer(any()) }
        repeat(2) {
            vm.setEvent(
                PlayerState.Event.PlaybackPositionChanged(positionMs = 6000L, durationMs = 60000L, isPlayed = true),
            )
        }
        coVerify(exactly = 1) { sourceStreamHandler.rememberServer("C") }
        vm.setEvent(PlayerState.Event.ServerSelected("B", 6400L))
        assertEquals("360p", vm.currentState.selectedQuality)
        assertEquals(6400L, vm.currentState.resumeFromMs)
        assertEquals("B", vm.currentState.servers?.selected)
    }

    private fun createViewModel(dest: PlayerDestination = dest()) = PlayerViewModel(
        dest = dest,
        errorHandler = errorHandler,
        retryStorage = retryStorage,
        nav = PlayerHostNavigation(nav),
        sourceStreamHandler = sourceStreamHandler,
        playbackProgressHandler = playbackProgressHandler,
        preferences = preferences,
        displaySettings = displaySettings,
        finalEpisodeActionHandler = finalEpisodeActionHandler,
        libraryAutoListHandler = libraryAutoListHandler,
        artworkHandler = artworkHandler,
        destinationStateMapper = PlayerDestinationStateMapper(),
        sourceSelectionHandler = PlayerSourceSelectionHandler(),
        episodeProgressHandler = mockk(relaxed = true),
        episodeFlagsHandler = mockk(relaxed = true),
        offlineSources = offlineSources,
        navigation = navigation,
        strings = strings,
        analytics = analytics,
        allohaSource = allohaSource,
        defaultSource = defaultSource,
        openSubtitlesHandler = mockk(relaxed = true),
        connectivity = connectivity,
    )

    private fun dest(
        downloadId: Long = 0L,
        localFileUri: String = "",
    ) = PlayerDestination(
        iframeUrl = "https://kodik.example/seria/1",
        animeTitle = "Anime",
        episode = "1",
        playerName = "Kodik",
        animeId = ANIME_ID,
        downloadId = downloadId,
        localFileUri = localFileUri,
    )

    @Test
    fun `starts from the destination and resolves the stream`() {
        val state = createViewModel().currentState

        assertEquals("Anime", state.animeTitle)
        assertEquals(ANIME_ID, state.animeId)
        assertEquals(STREAM_URL, state.streamUrl)
        assertEquals("720p", state.selectedQuality)
        assertFalse(state.showChangePlayerHint)
        verify(exactly = 1) { analytics.eventScreenOpened(ANIME_ID, "Anime") }
        verify(exactly = 1) { allohaSource.attach(any()) }
        verify(exactly = 1) { defaultSource.attach(any()) }
        verify(exactly = 1) { preferences.bind(any()) }
    }

    @Test
    fun `final episode action is resolved for the title`() {
        val state = createViewModel().currentState

        assertEquals(finalAction, state.finalEpisodeAction)
        coVerify(exactly = 1) { finalEpisodeActionHandler.resolve(ANIME_ID) }
    }

    @Test
    fun `failed stream shows the player error and no stream`() {
        coEvery {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        } returns PlayerStreamLoadResult.State(
            state = PlayerState.State(playerError = "no stream"),
            consumedDestinationResume = false,
        )

        val state = createViewModel().currentState

        assertNull(state.streamUrl)
        assertEquals("no stream", state.playerError)
    }

    @Test
    fun `downloaded destination loads the offline item`() {
        val item: VideoDownloadItem = mockk(relaxed = true)
        coEvery { offlineSources.findDownloaded(7L) } returns item
        coEvery { offlineSources.findSiblings(item) } returns listOf(item)
        coEvery { offlineSources.resumePositionMs(item) } returns null
        every { offlineSources.downloaded(any(), item, any(), any()) } answers
            { firstArg<PlayerState.State>().copy(isOfflinePlayback = true) }

        val state = createViewModel(dest(downloadId = 7L)).currentState

        assertTrue(state.isOfflinePlayback)
        coVerify(exactly = 0) {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        }
    }

    @Test
    fun `downloaded episode resumes from the saved watch progress`() {
        val item: VideoDownloadItem = mockk(relaxed = true)
        coEvery { offlineSources.findDownloaded(7L) } returns item
        coEvery { offlineSources.findSiblings(item) } returns listOf(item)
        coEvery { offlineSources.resumePositionMs(item) } returns 900_000L
        every { offlineSources.downloaded(any(), item, any(), 900_000L) } answers {
            firstArg<PlayerState.State>().copy(isOfflinePlayback = true, resumeFromMs = 900_000L)
        }

        val state = createViewModel(dest(downloadId = 7L)).currentState

        assertEquals(900_000L, state.resumeFromMs)
    }

    @Test
    fun `next episode of a downloaded series opens the next download`() {
        val first: VideoDownloadItem = mockk(relaxed = true)
        val second: VideoDownloadItem = mockk(relaxed = true)
        val graph = PlayerSourceGraph(
            balancers = listOf(
                PlayerSourceBalancer(
                    name = "Kodik",
                    dubbings = listOf(
                        PlayerSourceDubbing(
                            name = "Dub",
                            episodes = listOf(
                                PlayerSourceEpisode(number = "1", iframeUrl = "a", downloadId = 7L),
                                PlayerSourceEpisode(number = "2", iframeUrl = "b", downloadId = 8L),
                            ),
                        ),
                    ),
                ),
            ),
        )
        coEvery { offlineSources.findDownloaded(7L) } returns first
        coEvery { offlineSources.findDownloaded(8L) } returns second
        coEvery { offlineSources.findSiblings(any()) } returns listOf(first, second)
        coEvery { offlineSources.resumePositionMs(any()) } returns null
        every { offlineSources.downloaded(any(), any(), any(), any()) } answers {
            val item = secondArg<VideoDownloadItem>()
            firstArg<PlayerState.State>().copy(
                isOfflinePlayback = true,
                sourceGraph = graph,
                sourceSelection = PlayerSourceSelection(episodeIndex = if (item === first) 0 else 1),
            )
        }
        val vm = createViewModel(dest(downloadId = 7L))

        vm.setEvent(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls))

        coVerify(exactly = 1) { offlineSources.findDownloaded(8L) }
        assertEquals(1, vm.currentState.sourceSelection.episodeIndex)
    }

    @Test
    fun `missing download is reported by the offline loader`() {
        coEvery { offlineSources.findDownloaded(7L) } returns null
        every { offlineSources.missingDownload(any()) } answers
            { firstArg<PlayerState.State>().copy(playerError = "missing") }

        assertEquals("missing", createViewModel(dest(downloadId = 7L)).currentState.playerError)
    }

    @Test
    fun `local file destination is played offline`() {
        every { offlineSources.localFile(any(), "content://video", "Anime") } answers {
            firstArg<PlayerState.State>().copy(isLocalFile = true, isOfflinePlayback = true)
        }

        val state = createViewModel(dest(localFileUri = "content://video")).currentState

        assertTrue(state.isLocalFile)
    }

    @Test
    fun `playback error steps down to the next lower quality once before showing the error`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom", positionMs = 5_000L))

        assertNull(vm.currentState.playerError)
        assertEquals(1, vm.currentState.retryKey)
        assertEquals("fallback toast", (effects.single() as PlayerState.Effect.ShowToast).message)
        verify(exactly = 1) { analytics.eventQualityAutoFallback(any(), "720p", "480p", "Anime") }
        verify(exactly = 0) { analytics.eventDecoderQualityChanged(any(), any(), any(), any()) }

        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom", positionMs = 5_000L))

        assertEquals("friendly error", vm.currentState.playerError)
    }

    @Test
    fun `playback error while offline does not step down the quality`() {
        val vm = createViewModel()
        offline.value = true

        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom"))

        assertEquals("friendly error", vm.currentState.playerError)
        assertEquals(0, vm.currentState.retryKey)
    }

    @Test
    fun `unhandled playback error stops the stream and shows the message`() {
        useSingleQualityStream()
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom", positionMs = 5_000L))

        assertNull(vm.currentState.streamUrl)
        assertEquals("friendly error", vm.currentState.playerError)
        assertFalse(vm.currentState.isPlaybackRecovering)
        verify(exactly = 1) { defaultSource.reset() }
    }

    @Test
    fun `playback error of a downloaded episode says the download is damaged`() {
        every { strings.getString(Res.string.player_download_corrupted) } returns "damaged"
        every { offlineSources.downloaded(any(), any(), any(), any()) } answers
            { firstArg<PlayerState.State>().copy(isOfflinePlayback = true) }
        coEvery { offlineSources.findDownloaded(7L) } returns mockk(relaxed = true)
        coEvery { offlineSources.findSiblings(any()) } returns emptyList()
        coEvery { offlineSources.resumePositionMs(any()) } returns null
        val vm = createViewModel(dest(downloadId = 7L))

        vm.setEvent(PlayerState.Event.PlaybackError(message = "Source error"))

        assertEquals("damaged", vm.currentState.playerError)
    }

    @Test
    fun `decoder playback error marks the error for the quality hint`() {
        val vm = createViewModel()

        vm.setEvent(
            PlayerState.Event.PlaybackError(
                message = "Decoder failed",
                errorCode = "ERROR_CODE_DECODING_FORMAT_UNSUPPORTED",
            ),
        )

        assertEquals(vm.currentState.playerError, vm.currentState.decoderErrorMessage)
    }

    @Test
    fun `playback error of a local file with SecurityException says access was denied`() {
        every { strings.getString(Res.string.player_local_file_access_denied) } returns "no access"
        every { offlineSources.localFile(any(), "content://video", "Anime") } answers {
            firstArg<PlayerState.State>().copy(isLocalFile = true, isOfflinePlayback = true)
        }
        val vm = createViewModel(dest(localFileUri = "content://video"))

        vm.setEvent(
            PlayerState.Event.PlaybackError(
                message = "Source error",
                errorCode = "ERROR_CODE_IO_UNSPECIFIED",
                errorType = "SecurityException",
            ),
        )

        assertEquals("no access", vm.currentState.playerError)
    }

    @Test
    fun `playback error forwards original throwable to analytics`() {
        val original = IllegalStateException("media3 failure")
        val vm = createViewModel()

        vm.setEvent(
            PlayerState.Event.PlaybackError(
                message = "Source error",
                errorCode = "ERROR_CODE_IO_UNSPECIFIED",
                throwable = original,
            ),
        )

        verify(exactly = 1) {
            analytics.eventPlaybackError(
                state = any(),
                message = "Source error",
                errorCode = "ERROR_CODE_IO_UNSPECIFIED",
                errorType = any(),
                positionMs = any(),
                retryAttempts = any(),
                errorCause = any(),
                sourceRefreshes = any(),
                iframeChanged = any(),
                hostFailovers = any(),
                throwable = original,
            )
        }
    }

    @Test
    fun `decoder playback error is tracked as a plain event, not as an error report`() {
        val vm = createViewModel()

        vm.setEvent(
            PlayerState.Event.PlaybackError(message = "boom", errorCode = "ERROR_CODE_DECODING_FAILED"),
        )

        verify(exactly = 1) { analytics.eventDecoderError(any(), any(), any(), any(), any(), any()) }
        verify(exactly = 0) {
            analytics.eventPlaybackError(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        }
    }

    @Test
    fun `audio output error is tracked as a plain event and skips quality auto-fallback`() {
        val vm = createViewModel()

        vm.setEvent(
            PlayerState.Event.PlaybackError(
                message = "AudioTrack init failed",
                errorCode = "ERROR_CODE_AUDIO_TRACK_INIT_FAILED",
            ),
        )

        verify(exactly = 1) { analytics.eventAudioOutputError(any(), any(), any(), any(), any(), any()) }
        verify(exactly = 0) {
            analytics.eventPlaybackError(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        }
        verify(exactly = 0) { analytics.eventQualityAutoFallback(any(), any(), any(), any()) }
    }

    @Test
    fun `non decoder playback error is not marked as decoder error`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom", errorCode = "ERROR_CODE_IO_UNSPECIFIED"))

        assertNull(vm.currentState.decoderErrorMessage)
    }

    @Test
    fun `change quality after error applies the quality and reloads the stream`() {
        val vm = createViewModel()
        // Настоящий резолвер возвращает поток выбранного качества, а не дефолтного из setUp.
        coEvery {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        } returns PlayerStreamLoadResult.State(
            state = streamState.copy(selectedQuality = "480p", resumeFromMs = 7_000L),
            consumedDestinationResume = false,
        )

        vm.setEvent(PlayerState.Event.ChangeQualityAfterError("480p", 7_000L))

        assertEquals("480p", vm.currentState.selectedQuality)
        assertEquals(7_000L, vm.currentState.resumeFromMs)
        assertEquals(1, vm.currentState.retryKey)
        coVerify(exactly = 2) {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        }
        // Резолвер сам качество из состояния не читает: без override вернулось бы предпочитаемое (4K).
        coVerify(exactly = 1) {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(),
                selectedQualityOverride = "480p",
                forceRefresh = true,
                retryAttempts = any(), onStatus = any(), onDetail = any(), positionMs = any(), durationMs = any(),
            )
        }
    }

    @Test
    fun `playback error handled by the source behavior keeps the stream`() {
        every { defaultSource.handles(any()) } returns true
        every { defaultSource.onPlaybackError(any()) } returns true
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom"))

        assertEquals(STREAM_URL, vm.currentState.streamUrl)
        assertNull(vm.currentState.playerError)
    }

    @Test
    fun `playback ready is forwarded to the behaviors`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackReady)

        verify(exactly = 1) { allohaSource.onPlaybackReady() }
        verify(exactly = 1) { defaultSource.onPlaybackReady() }
    }

    @Test
    fun `retry resolves the stream again and bumps the retry key`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.RetryStream)

        assertEquals(1, vm.currentState.retryKey)
        coVerify(exactly = 2) {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        }
        verify(exactly = 1) { analytics.eventRetryStream(ANIME_ID, "Anime") }
    }

    @Test
    fun `network returning after a playback error retries the stream once`() {
        useSingleQualityStream()
        val vm = createViewModel()
        offline.value = true
        vm.setEvent(PlayerState.Event.PlaybackError(message = "boom"))
        assertEquals("friendly error", vm.currentState.playerError)

        offline.value = false

        assertEquals(1, vm.currentState.retryKey)
        verify(exactly = 1) { analytics.eventRetryStream(ANIME_ID, "Anime") }
    }

    @Test
    fun `network flap without an error does not retry`() {
        val vm = createViewModel()

        offline.value = true
        offline.value = false

        assertEquals(0, vm.currentState.retryKey)
        verify(exactly = 0) { analytics.eventRetryStream(any(), any()) }
    }

    @Test
    fun `retry of a local file reloads it without touching the network`() {
        every { offlineSources.localFile(any(), any(), any()) } answers {
            firstArg<PlayerState.State>().copy(isLocalFile = true, isOfflinePlayback = true)
        }
        val vm = createViewModel(dest(localFileUri = "content://video"))

        vm.setEvent(PlayerState.Event.RetryStream)

        assertEquals(1, vm.currentState.retryKey)
        verify(exactly = 2) { offlineSources.localFile(any(), "content://video", "Anime") }
    }

    @Test
    fun `speed is clamped and the same speed is ignored`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.SpeedSelected(1.5f))
        vm.setEvent(PlayerState.Event.SpeedSelected(1.5f))
        assertEquals(1.5f, vm.currentState.selectedSpeed)
        verify(exactly = 1) { analytics.eventSpeedSelected(ANIME_ID, 1.5f, "Anime") }
        verify(exactly = 1) { preferences.savePlaybackSpeed(any(), 1.5f) }

        vm.setEvent(PlayerState.Event.SpeedSelected(0f))
        assertEquals(0.1f, vm.currentState.selectedSpeed)
    }

    @Test
    fun `side panel subtitle style and stabilization are saved through preferences`() {
        val vm = createViewModel()
        val style = PlayerSubtitleStyleSettings(textSize = 140, offset = 10)

        vm.setEvent(PlayerState.Event.SubtitleStyleChanged(style))
        vm.setEvent(PlayerState.Event.VolumeStabilizationToggled(true))

        verify(exactly = 1) { preferences.saveSubtitleStyle(any(), style) }
        verify(exactly = 1) { preferences.setVolumeStabilization(any(), true) }
    }

    @Test
    fun `quality selection stores the quality and the resume position`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.QualitySelected("1080p", currentPosMs = 12_000L))

        assertEquals("1080p", vm.currentState.selectedQuality)
        assertEquals(12_000L, vm.currentState.resumeFromMs)
        verify(exactly = 1) { allohaSource.onQualitySelected("1080p") }
    }

    @Test
    fun `raising the adaptive limit lifts the master ceiling at once`() {
        useDreamerscastStream(selected = "480p")
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.AdaptiveQualityLimitBestSelected)

        assertEquals("1080p", vm.currentState.selectedQuality)
    }

    @Test
    fun `raising the limit to a middle step lifts the ceiling only that far`() {
        useDreamerscastStream(selected = "480p")
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.AdaptiveQualityLimitSelected("720p", currentPosMs = 5_000L))

        assertEquals("720p", vm.currentState.selectedQuality)
    }

    @Test
    fun `raising the limit does nothing after a manual quality choice`() {
        useDreamerscastStream(selected = "720p")
        val vm = createViewModel()
        vm.setEvent(PlayerState.Event.QualitySelected("480p", currentPosMs = 1_000L, auto = false))

        vm.setEvent(PlayerState.Event.AdaptiveQualityLimitBestSelected)

        assertEquals("480p", vm.currentState.selectedQuality)
    }

    @Test
    fun `raising the limit does not touch a source without a master`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.AdaptiveQualityLimitBestSelected)

        assertEquals("720p", vm.currentState.selectedQuality)
    }

    @Test
    fun `current quality selection changes nothing`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.QualitySelected("720p", currentPosMs = 12_000L))

        verify(exactly = 0) { allohaSource.onQualitySelected(any()) }
    }

    @Test
    fun `resize mode is applied through the display settings`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.ResizeModeSelected(PlayerResizeMode.ZOOM))

        verify(exactly = 1) { displaySettings.selectResizeMode(any(), PlayerResizeMode.ZOOM) }
    }

    @Test
    fun `position ticks do not emit state until another event commits them`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackPositionChanged(positionMs = 5_000L, durationMs = 60_000L))
        assertEquals(0L, vm.currentState.playbackPositionMs)

        vm.setEvent(PlayerState.Event.ResizeModeSelected(PlayerResizeMode.ZOOM))
        assertEquals(5_000L, vm.currentState.playbackPositionMs)
        assertEquals(5_000L, vm.currentState.resumeFromMs)
        assertEquals(60_000L, vm.currentState.playbackDurationMs)
    }

    @Test
    fun `position updates are stored and only played ones are counted as watched`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackPositionChanged(positionMs = 5_000L, durationMs = 60_000L))
        verify(exactly = 0) { playbackProgressHandler.recordWatchedTick(any(), any(), any()) }

        vm.setEvent(
            PlayerState.Event.PlaybackPositionChanged(positionMs = 6_000L, durationMs = 60_000L, isPlayed = true),
        )
        verify(exactly = 1) { playbackProgressHandler.recordWatchedTick(any(), 6_000L, 60_000L) }
    }

    @Test
    fun `position of a foreign source is ignored`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.PlaybackPositionChanged(5_000L, 60_000L, episodeUrl = "https://other"))

        assertEquals(0L, vm.currentState.playbackPositionMs)
    }

    @Test
    fun `progress snapshot is saved in the background`() {
        val request: PlayerProgressSaveRequest = mockk()
        every { playbackProgressHandler.progressSaveRequest(any(), any()) } returns request
        val snapshot = PlayerProgressSnapshot("1", "url", 1, "Kodik", "Dub", "", 1_000L, 60_000L)
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.SaveProgress(snapshot))

        coVerify(exactly = 1) { playbackProgressHandler.saveProgress(request) }
    }

    @Test
    fun `failed progress save does not break the screen`() {
        coEvery { playbackProgressHandler.saveProgress(any()) } throws IllegalStateException("room")
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.SaveProgress(PlayerProgressSnapshot("1", "url", 1, "Kodik", "Dub", "", 1L, 2L)))

        assertEquals(STREAM_URL, vm.currentState.streamUrl)
        verify(exactly = 0) { errorHandler.parse(any(), any(), any(), any()) }
    }

    @Test
    fun `skip segment is tracked`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.SkipSegmentSelected(PlayerSkipType.Opening, 0L, 90_000L))

        verify(exactly = 1) { analytics.eventSkipSegmentSelected(any(), PlayerSkipType.Opening, 0L, 90_000L) }
    }

    @Test
    fun `navigation events go through the delegate`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.Back)
        vm.setEvent(PlayerState.Event.OpenDetails)
        vm.setEvent(PlayerState.Event.RateTitle)
        vm.setEvent(PlayerState.Event.ManageSubscriptions)
        vm.setEvent(PlayerState.Event.TvAppBackgrounded)

        verify(exactly = 1) { navigation.back(any()) }
        verify(exactly = 1) { navigation.openDetails(any()) }
        verify(exactly = 1) { navigation.openRating(any()) }
        verify(exactly = 1) { navigation.openSubscriptions(any()) }
        verify(exactly = 1) { navigation.returnToDetailsAfterTvBackground(any()) }
    }

    @Test
    fun `tutorials are dismissed through the preferences`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.MobileGestureTutorialDismissed)
        vm.setEvent(PlayerState.Event.TvControlsTutorialDismissed)

        verify(exactly = 1) { preferences.dismissMobileGestureTutorial(any()) }
        verify(exactly = 1) { preferences.dismissTvControlsTutorial(any()) }
    }

    @Test
    fun `destination with the same content is not reloaded`() {
        val vm = createViewModel()

        vm.setEvent(PlayerState.Event.NavigateToDestination(dest()))

        coVerify(exactly = 1) {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        }
    }

    @Test
    fun `new destination loads the new episode`() {
        val vm = createViewModel()

        vm.setEvent(
            PlayerState.Event.NavigateToDestination(
                dest().copy(episode = "2", iframeUrl = "https://kodik.example/seria/2"),
            ),
        )

        assertEquals("Anime", vm.currentState.animeTitle)
        coVerify(exactly = 2) {
            sourceStreamHandler.resolveStream(
                any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(),
            )
        }
    }

    @Test
    fun `next episode button without the episode asks with a dialog and stays on the episode`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.Controls))

        val info = (effects.single() as PlayerState.Effect.ShowNextEpisodeUnavailable).info
        assertEquals(2, info.episodeNumber)
        assertTrue(info.options.isEmpty())
        assertFalse(info.canSubscribe)
        assertEquals(STREAM_URL, vm.currentState.streamUrl)
        verify(exactly = 0) { analytics.eventNextEpisode(any(), any()) }
    }

    @Test
    fun `decoder struggle warning is shown only once per player screen`() = runTest {
        every { strings.getString(Res.string.player_toast_decoder_may_struggle) } returns "weak decoder"
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(PlayerState.Event.DecoderMayStruggle)
        vm.setEvent(PlayerState.Event.DecoderMayStruggle)

        assertEquals("weak decoder", (effects.single() as PlayerState.Effect.ShowToast).message)
    }

    @Test
    fun `episode end without the episode here asks with the same dialog`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.EpisodeEnd))

        assertTrue(effects.single() is PlayerState.Effect.ShowNextEpisodeUnavailable)
        assertEquals(STREAM_URL, vm.currentState.streamUrl)
    }

    @Test
    fun `end prompt without the episode does not show the dialog`() = runTest {
        val vm = createViewModel()
        val effects = collectEmissions(vm.effect)

        vm.setEvent(PlayerState.Event.NextEpisode(PlayerNextEpisodeSource.EndPrompt))

        assertTrue(effects.isEmpty())
        verify(exactly = 1) { analytics.eventNextEpisode(any(), PlayerNextEpisodeSource.EndPrompt) }
    }

    @Test
    fun `source picked in the dialog becomes the selection`() {
        val vm = createViewModel()
        val selection = PlayerSourceSelection(balancerIndex = 0, dubbingIndex = 0, episodeIndex = 0)

        vm.setEvent(PlayerState.Event.NextEpisodeSourceSelected(selection))

        assertEquals(selection, vm.currentState.sourceSelection)
        verify(exactly = 1) { analytics.eventNextEpisode(any(), PlayerNextEpisodeSource.UnavailableDialog) }
    }

    private companion object {
        const val ANIME_ID = 42
        const val STREAM_URL = "https://cdn.example/master.m3u8"
    }
}
