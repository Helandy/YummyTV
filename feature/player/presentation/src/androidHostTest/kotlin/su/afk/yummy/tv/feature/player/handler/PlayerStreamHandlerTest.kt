package su.afk.yummy.tv.feature.player.handler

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
import su.afk.yummy.tv.core.error.api.StringProvider
import su.afk.yummy.tv.core.model.anime.AnimeWatchProgress
import su.afk.yummy.tv.core.model.settings.PreferredVideoQuality
import su.afk.yummy.tv.core.network.connectivity.NetworkConnectivityMonitor
import su.afk.yummy.tv.core.preferences.settings.PlayerSettingsStore
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.player.model.PlayerStreamResolveResult
import su.afk.yummy.tv.domain.player.model.alloha.AllohaAudioTrack
import su.afk.yummy.tv.domain.player.usecase.ForgetExtraSourceSelectionUseCase
import su.afk.yummy.tv.domain.player.usecase.GetWatchProgressUseCase
import su.afk.yummy.tv.domain.player.usecase.InvalidatePlayerStreamCacheUseCase
import su.afk.yummy.tv.domain.player.usecase.ResolvePlayerStreamUseCase
import su.afk.yummy.tv.feature.player.PlayerSourceBalancer
import su.afk.yummy.tv.feature.player.PlayerSourceDubbing
import su.afk.yummy.tv.feature.player.PlayerSourceEpisode
import su.afk.yummy.tv.feature.player.PlayerSourceGraph
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.presentation.R
import su.afk.yummy.tv.feature.player.resources.Res
import su.afk.yummy.tv.feature.player.resources.player_no_connection
import su.afk.yummy.tv.feature.player.resources.player_stream_error

class PlayerStreamHandlerTest : BaseUnitTest() {

    private val getWatchProgress: GetWatchProgressUseCase = mockk()
    private val settingsStore: PlayerSettingsStore = mockk()
    private val resolvePlayerStream: ResolvePlayerStreamUseCase = mockk()
    private val invalidateCache: InvalidatePlayerStreamCacheUseCase = mockk(relaxed = true)
    private val forgetSelection: ForgetExtraSourceSelectionUseCase = mockk(relaxed = true)
    private val strings: StringProvider = mockk()
    private val offline = MutableStateFlow(false)
    private val connectivity: NetworkConnectivityMonitor = mockk { every { isOffline } returns offline }

    private val preferredQuality = MutableStateFlow(PreferredVideoQuality.P720)
    private val adaptiveQuality = MutableStateFlow(false)

    @Before
    fun setUp() {
        every { strings.getString(any<StringResource>()) } answers { "res:${firstArg<StringResource>().key}" }
        every { strings.getString(any<StringResource>(), *anyVararg()) } answers
            { "res:${firstArg<StringResource>().key}" }
        every { settingsStore.preferredVideoQuality } returns preferredQuality
        every { settingsStore.adaptiveVideoQualityEnabled } returns adaptiveQuality
        coEvery { getWatchProgress(ANIME_ID, "3") } returns null
    }

    @Test
    fun `DreamersCast caps the original master and keeps download variants intact`() = runTest {
        val master = "https://play.dreamerscast.com/hls/id/master.m3u8?token=test"
        val source = stream("480p", "720p", "1080p").copy(url = master)
        coEvery { resolvePlayerStream(any()) } returns source

        val result = createHandler().resolve(
            state("source://dreamerscast/612-test/3"),
            null,
        ) as PlayerStreamResult.Stream

        assertEquals(master, result.url)
        assertEquals("720p", result.selectedQuality)
        assertEquals(
            listOf(480, 720, 1080).map { "$master#yummy-max-height=$it" },
            result.qualities?.values?.toList(),
        )
        assertEquals("https://cdn/720p.m3u8", source.qualities?.get("720p"))
    }

    @Test
    fun `preferred quality is picked exactly when available`() = runTest {
        coEvery { resolvePlayerStream(any()) } returns stream("360p", "720p", "1080p")

        val result = createHandler().resolve(state(KODIK_URL), pendingResumeMs = null) as PlayerStreamResult.Stream

        assertEquals("720p", result.selectedQuality)
        assertEquals("https://cdn/master.m3u8", result.url)
    }

    @Test
    fun `missing preferred quality falls back to the closest lower, then to the best`() = runTest {
        val handler = createHandler()
        coEvery { resolvePlayerStream(any()) } returns stream("360p", "720p")

        preferredQuality.value = PreferredVideoQuality.P1080
        assertEquals("720p", (handler.resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream).selectedQuality)

        coEvery { resolvePlayerStream(any()) } returns stream("480p", "720p")
        preferredQuality.value = PreferredVideoQuality.P360
        assertEquals("720p", (handler.resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream).selectedQuality)
    }

    @Test
    fun `best quality leaves the choice to the player`() = runTest {
        preferredQuality.value = PreferredVideoQuality.BEST
        coEvery { resolvePlayerStream(any()) } returns stream("720p", "1080p")

        val result = createHandler().resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream

        assertNull(result.selectedQuality)
    }

    @Test
    fun `adaptive quality starts at the best level up to the policy ceiling when preferred is best`() = runTest {
        adaptiveQuality.value = true
        preferredQuality.value = PreferredVideoQuality.BEST
        coEvery { resolvePlayerStream(any()) } returns stream("360p", "720p", "1080p", "2160p")

        val result = createHandler().resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream

        assertEquals("2160p", result.selectedQuality)
    }

    @Test
    fun `adaptive quality starts no higher than the preferred quality`() = runTest {
        adaptiveQuality.value = true
        preferredQuality.value = PreferredVideoQuality.P720
        coEvery { resolvePlayerStream(any()) } returns stream("360p", "720p", "1080p", "2160p")

        val result = createHandler().resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream

        assertEquals("720p", result.selectedQuality)
    }

    @Test
    fun `quality override wins only when the stream has it`() = runTest {
        coEvery { resolvePlayerStream(any()) } returns stream("360p", "720p", "1080p")
        val handler = createHandler()

        val kept = handler.resolve(
            state(KODIK_URL),
            null,
            selectedQualityOverride = "1080p",
        ) as PlayerStreamResult.Stream
        val ignored = handler.resolve(
            state(KODIK_URL),
            null,
            selectedQualityOverride = "2160p",
        ) as PlayerStreamResult.Stream

        assertEquals("1080p", kept.selectedQuality)
        assertEquals("720p", ignored.selectedQuality)
    }

    @Test
    fun `pending resume is consumed without reading local progress`() = runTest {
        coEvery { resolvePlayerStream(any()) } returns stream("720p")

        val result = createHandler().resolve(state(KODIK_URL), pendingResumeMs = 45_000L) as PlayerStreamResult.Stream

        assertEquals(45_000L, result.resumeFromMs)
        assertTrue(result.consumedPendingResume)
        coVerify(exactly = 0) { getWatchProgress(any(), any()) }
    }

    @Test
    fun `local progress resumes an unfinished episode but not a watched one`() = runTest {
        coEvery { resolvePlayerStream(any()) } returns stream("720p")
        val handler = createHandler()

        coEvery { getWatchProgress(ANIME_ID, "3") } returns progress(positionMs = 120_000L)
        val unfinished = handler.resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream
        coEvery { getWatchProgress(ANIME_ID, "3") } returns progress(positionMs = DURATION_MS)
        val watched = handler.resolve(state(KODIK_URL), null) as PlayerStreamResult.Stream

        assertEquals(120_000L, unfinished.resumeFromMs)
        assertFalse(unfinished.consumedPendingResume)
        assertEquals(0L, watched.resumeFromMs)
    }

    @Test
    fun `alloha is resolved like any other source and carries its dubbing ladders`() = runTest {
        val tracks = listOf(
            AllohaAudioTrack("a", "A", true, linkedMapOf("720p" to "https://cdn/a720")),
            AllohaAudioTrack("b", "B", false, linkedMapOf("720p" to "https://cdn/b720")),
        )
        coEvery { resolvePlayerStream(any()) } returns stream("720p", "1080p").copy(
            allohaAudioTracks = tracks,
            selectedAllohaAudioId = "a",
        )

        val result = createHandler().resolve(state(ALLOHA_URL), null) as PlayerStreamResult.Stream

        assertEquals("720p", result.selectedQuality)
        assertEquals(tracks, result.allohaAudioTracks)
        assertEquals("a", result.selectedAllohaAudioId)
        coVerify(exactly = 1) { resolvePlayerStream(any()) }
    }

    @Test
    fun `failed source gives the generic stream error with the technical reason`() = runTest {
        coEvery { resolvePlayerStream(any()) } returns PlayerStreamResolveResult.Failed(reason = "http 500")

        val result = createHandler().resolve(state(KODIK_URL), null)

        assertEquals(
            PlayerStreamResult.PlayerError(
                "res:${Res.string.player_stream_error.key}",
                PlayerStreamResult.REASON_FAILED,
                "http 500",
            ),
            result,
        )
    }

    @Test
    fun `failed source without network says there is no connection`() = runTest {
        offline.value = true
        coEvery { resolvePlayerStream(any()) } returns PlayerStreamResolveResult.Failed(reason = "timeout")

        val result = createHandler().resolve(state(KODIK_URL), null)

        assertEquals(
            PlayerStreamResult.PlayerError(
                "res:${Res.string.player_no_connection.key}",
                PlayerStreamResult.REASON_FAILED,
                "timeout",
            ),
            result,
        )
    }

    @Test
    fun `cache invalidation goes to the repository`() {
        createHandler().invalidateCache(KODIK_URL)

        verify { invalidateCache(KODIK_URL) }
    }

    @Test
    fun `restore confirmed server if still available and otherwise use default`() = runTest {
        val preferred = MutableStateFlow<String?>("HD-2")
        every { settingsStore.lastMovyServer } returns preferred
        val default = linkedMapOf("720p" to "a")
        val alternate = linkedMapOf("720p" to "b")
        coEvery { resolvePlayerStream(any()) } returns PlayerStreamResolveResult.Stream(
            url = "a",
            qualities = default,
            serverQualities = linkedMapOf("Vidstream-2" to default, "HD-2" to alternate),
        )
        val handler = createHandler()
        val state = state("source://movy/test/3/sub")
        val saved = handler.resolve(state, null) as PlayerStreamResult.Stream
        assertEquals("HD-2", saved.servers?.selected)
        assertEquals("b", saved.url)
        assertEquals(alternate, saved.qualities)
        preferred.value = "missing"
        val fallback = handler.resolve(state, null) as PlayerStreamResult.Stream
        assertEquals("Vidstream-2", fallback.servers?.selected)
        assertEquals("a", fallback.url)
    }

    private fun stream(vararg qualities: String) = PlayerStreamResolveResult.Stream(
        url = "https://cdn/master.m3u8",
        qualities = linkedMapOf(*qualities.map { it to "https://cdn/$it.m3u8" }.toTypedArray()),
    )

    private fun progress(positionMs: Long) = AnimeWatchProgress(
        animeId = ANIME_ID,
        episode = "3",
        episodeUrl = KODIK_URL,
        positionMs = positionMs,
        durationMs = DURATION_MS,
        updatedAt = 1L,
    )

    private fun state(iframeUrl: String) = PlayerState.State(
        animeId = ANIME_ID,
        sourceGraph = PlayerSourceGraph(
            balancers = listOf(
                PlayerSourceBalancer(
                    name = "Player",
                    dubbings = listOf(
                        PlayerSourceDubbing(
                            name = "AniLibria",
                            episodes = listOf(PlayerSourceEpisode(id = 1, number = "3", iframeUrl = iframeUrl)),
                        ),
                    ),
                ),
            ),
        ),
    )

    @Test
    fun `playback error without network shows the no connection message only`() {
        offline.value = true

        val message = createHandler().playbackErrorMessage("Source error", "4003")

        assertEquals(strings.getString(Res.string.player_no_connection), message)
    }

    private fun createHandler() = PlayerStreamHandler(
        getWatchProgress = getWatchProgress,
        settingsStore = settingsStore,
        resolvePlayerStream = resolvePlayerStream,
        invalidatePlayerStreamCache = invalidateCache,
        releasePlayerStreamSessions = mockk(relaxed = true),
        forgetExtraSourceSelection = forgetSelection,
        strings = strings,
        connectivity = connectivity,
    )

    private companion object {
        const val ANIME_ID = 42
        const val DURATION_MS = 1_440_000L
        const val KODIK_URL = "https://kodik.info/seria/1"
        const val ALLOHA_URL = "https://alloha.tv/player/1"
    }
}
