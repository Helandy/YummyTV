package su.afk.yummy.tv.feature.player.behavior

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest
import su.afk.yummy.tv.domain.player.model.alloha.AllohaAudioTrack
import su.afk.yummy.tv.domain.player.repository.AllohaTrackPreferenceRepository
import su.afk.yummy.tv.domain.player.usecase.GetAllohaTrackPreferenceUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveAllohaAudioSelectionUseCase
import su.afk.yummy.tv.domain.player.usecase.SaveAllohaSubtitleSelectionUseCase
import su.afk.yummy.tv.feature.player.PlayerAnalytics
import su.afk.yummy.tv.feature.player.handler.PlayerAllohaRecoveryHandler
import su.afk.yummy.tv.feature.player.handler.PlayerAllohaTrackPreferenceHandler
import su.afk.yummy.tv.feature.player.handler.PlayerStreamLoadResult

class AllohaSourceBehaviorTest : BaseUnitTest() {

    private val trackPreferences: AllohaTrackPreferenceRepository = mockk(relaxed = true)

    @Before
    fun setUp() {
        with(trackPreferences) {
            coEvery { get(any(), any(), any()) } returns null
        }
    }

    private fun TestScope.createBehavior(
        online: MutableStateFlow<Boolean> = MutableStateFlow(true),
    ): Pair<AllohaSourceBehavior, PlayerSourceHostMock> {
        val harness = PlayerSourceHostMock(backgroundScope, onlineState("Alloha").copy(selectedQuality = "720p"))
        val behavior = AllohaSourceBehavior(
            recovery = PlayerAllohaRecoveryHandler(),
            trackPreference = PlayerAllohaTrackPreferenceHandler(
                getPreference = GetAllohaTrackPreferenceUseCase(trackPreferences),
                saveAudio = SaveAllohaAudioSelectionUseCase(trackPreferences),
                saveSubtitle = SaveAllohaSubtitleSelectionUseCase(trackPreferences),
            ),
            analytics = PlayerAnalytics(mockk(relaxed = true)),
            connectivity = mockk {
                every { isOnline } returns online
                coEvery { isInternetReachable() } returns false
            },
        )
        behavior.attach(harness.host)
        return behavior to harness
    }

    @Test
    fun `handles only online Alloha sources`() = runTest {
        val (behavior, harness) = createBehavior()
        assertTrue(behavior.handles(harness.state))
        assertFalse(behavior.handles(harness.state.copy(isOfflinePlayback = true)))
        assertFalse(behavior.handles(onlineState("Kodik")))
    }

    @Test
    fun `playback error opens a fresh session after a delay`() = runTest {
        val (behavior, harness) = createBehavior()

        assertTrue(behavior.onPlaybackError(playbackError(positionMs = 65_000L)))
        assertTrue(behavior.isRecovering)
        assertTrue(harness.state.isPlaybackRecovering)
        assertEquals(65_000L, harness.state.resumeFromMs)
        verify(exactly = 1) { harness.host.cancelStreamLoad() }
        assertTrue(behavior.keepsStreamWhileResolving())

        runCurrent()
        assertTrue(harness.loadRequests.isEmpty())

        advanceTimeBy(1_001L)
        val request = harness.loadRequests.single()
        assertTrue(request.forceRefresh)
        assertFalse(request.refreshSourcesOnFailure)
        assertEquals("720p", request.selectedQualityOverride)
    }

    @Test
    fun `recovery waits for network before opening a fresh session`() = runTest {
        val online = MutableStateFlow(false)
        val (behavior, harness) = createBehavior(online)

        assertTrue(behavior.onPlaybackError(playbackError(positionMs = 65_000L)))
        advanceTimeBy(5_000L)
        assertTrue(harness.loadRequests.isEmpty())

        online.value = true
        runCurrent()
        assertTrue(harness.loadRequests.single().forceRefresh)
    }

    @Test
    fun `duplicate errors during recovery are ignored`() = runTest {
        val (behavior, harness) = createBehavior()
        behavior.onPlaybackError(playbackError())

        assertTrue(behavior.onPlaybackError(playbackError()))
        advanceTimeBy(1_001L)

        verify(exactly = 1) { harness.host.cancelStreamLoad() }
        assertEquals(1, harness.loadRequests.size)
    }

    @Test
    fun `recovery gives up with a real error after the attempt cap`() = runTest {
        val (behavior, harness) = createBehavior()
        behavior.onRetryRequested()
        runCurrent()

        repeat(PlayerAllohaRecoveryHandler.MAX_ATTEMPTS - 1) {
            assertTrue(behavior.retriesFailedResolve())
            advanceTimeBy(4_001L)
        }
        assertEquals(PlayerAllohaRecoveryHandler.MAX_ATTEMPTS, harness.loadRequests.size)

        assertTrue(behavior.retriesFailedResolve())

        assertFalse(behavior.isRecovering)
        assertFalse(harness.state.isPlaybackRecovering)
        assertTrue(harness.state.showChangePlayerHint)
        assertEquals(PlayerSourceHostMock.STREAM_ERROR, harness.state.playerError)
    }

    @Test
    fun `resolved stream completes the recovery`() = runTest {
        val (behavior, harness) = createBehavior()
        behavior.onPlaybackError(playbackError(positionMs = 10_000L))
        behavior.onPlaybackPositionChanged(12_000L)
        assertEquals(12_000L, behavior.recoveryResumePositionMs())

        val completed = behavior.onStreamResolved(PlayerStreamLoadResult.State(harness.state, false), failed = false)

        assertTrue(completed)
        assertFalse(behavior.isRecovering)
        assertNull(behavior.recoveryResumePositionMs())
        advanceTimeBy(1_001L)
        assertTrue(harness.loadRequests.isEmpty())
    }

    @Test
    fun `failed resolve is not retried outside of recovery`() = runTest {
        val (behavior, _) = createBehavior()
        assertFalse(behavior.retriesFailedResolve())
    }

    @Test
    fun `audio switch swaps the ladder from state and keeps the position`() = runTest {
        val (behavior, harness) = createBehavior()
        harness.update {
            copy(
                allohaAudioTracks = listOf(
                    AllohaAudioTrack("a", "A", true, linkedMapOf("720p" to "https://cdn/a720")),
                    AllohaAudioTrack(
                        "b",
                        "B",
                        false,
                        linkedMapOf(
                            "720p" to "https://cdn/b720",
                            "1080p" to "https://cdn/b1080",
                        ),
                    ),
                ),
                selectedAllohaAudioId = "a",
            )
        }

        behavior.onAudioTrackSelected("b", positionMs = 90_000L)

        assertEquals("b", harness.state.selectedAllohaAudioId)
        assertEquals("https://cdn/b720", harness.state.streamUrl)
        assertEquals(90_000L, harness.state.resumeFromMs)
        assertEquals(90_000L, harness.state.playbackPositionMs)
    }

    @Test
    fun `audio switch to an unknown dubbing is ignored`() = runTest {
        val (behavior, harness) = createBehavior()
        val before = harness.state

        behavior.onAudioTrackSelected("zzz", positionMs = 5_000L)

        assertEquals(before, harness.state)
    }

    @Test
    fun `client_blocked gives up immediately without retrying and shows blocked message`() = runTest {
        val (behavior, harness) = createBehavior()

        val handled = behavior.onPlaybackError(
            playbackError(positionMs = 45_000L).copy(
                errorCode = "ERROR_CODE_IO_BAD_HTTP_STATUS",
                httpStatusCode = 403,
                xVd = "client_blocked",
            ),
        )

        assertTrue(handled)
        assertFalse(behavior.isRecovering)
        assertFalse(harness.state.isPlaybackRecovering)
        assertTrue(harness.state.showChangePlayerHint)
        assertEquals(PlayerSourceHostMock.ALLOHA_BLOCKED_ERROR, harness.state.playerError)
        advanceTimeBy(10_000L)
        assertTrue(harness.loadRequests.isEmpty())
    }

    @Test
    fun `audio output error is not retried by Alloha recovery`() = runTest {
        val (behavior, harness) = createBehavior()

        val handled = behavior.onPlaybackError(
            playbackError().copy(errorCode = "ERROR_CODE_AUDIO_TRACK_INIT_FAILED"),
        )

        assertFalse(handled)
        assertFalse(behavior.isRecovering)
        assertFalse(harness.state.isPlaybackRecovering)
    }
}
