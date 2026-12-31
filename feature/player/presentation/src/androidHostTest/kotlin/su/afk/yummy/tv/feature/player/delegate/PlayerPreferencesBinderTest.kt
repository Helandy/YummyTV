package su.afk.yummy.tv.feature.player.delegate

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.preferences.settings.SourceStarsSettingsStore
import su.afk.yummy.tv.core.utils.logging.AppLogRecordingSettings
import su.afk.yummy.tv.feature.player.PlayerState
import su.afk.yummy.tv.feature.player.handler.PlayerSettingsHandler
import su.afk.yummy.tv.feature.player.host.PlayerStateHost

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerPreferencesBinderTest {

    @Test
    fun `showVideoDiagnostics is enabled only when both log recording and overlay toggle are on`() =
        runTest(UnconfinedTestDispatcher()) {
            val logRecordingEnabled = MutableStateFlow(false)
            val overlayEnabled = MutableStateFlow(false)
            val settings = mockk<PlayerSettingsHandler> {
                every { autoSkipOpeningsEndings } returns emptyFlow()
                every { autoSkipDelaySeconds } returns emptyFlow()
                every { showOpeningOnTimeline } returns emptyFlow()
                every { autoPlayNextEpisode } returns emptyFlow()
                every { nextEpisodeSwitchDelaySeconds } returns emptyFlow()
                every { playerControlsAutoHideSeconds } returns emptyFlow()
                every { pictureInPictureEnabled } returns emptyFlow()
                every { holdToConfirmEnabled } returns emptyFlow()
                every { playerOrientationMode } returns emptyFlow()
                every { mobilePlayerGestureTutorialDismissed } returns emptyFlow()
                every { tvPlayerControlsTutorialDismissed } returns emptyFlow()
                every { tvPlayerVolumeKeysEnabled } returns emptyFlow()
                every { advancedPlayerVolumeEnabled } returns emptyFlow()
                every { volumeStabilizationEnabled } returns emptyFlow()
                every { videoEnhancementMode } returns emptyFlow()
                every { disableVideoEnhancementOn1080p } returns emptyFlow()
                every { keepVideoEnhancementOnFrameDrops } returns emptyFlow()
                every { adaptiveVideoQualityEnabled } returns emptyFlow()
                every { preferredVideoQuality } returns emptyFlow()
                every { playerSubtitleStyle } returns emptyFlow()
                every { openSubtitlesLanguage } returns emptyFlow()
                every { playerPlaybackSpeed } returns emptyFlow()
                every { playerDiagnosticsOverlayEnabled } returns overlayEnabled
            }
            val sourceStars = mockk<SourceStarsSettingsStore> {
                every { starredDubbings } returns emptyFlow()
                every { starredBalancers } returns emptyFlow()
            }
            val logRecording = mockk<AppLogRecordingSettings> {
                every { enabled } returns logRecordingEnabled
            }
            val host = FakePlayerStateHost(backgroundScope)

            PlayerPreferencesBinder(settings, sourceStars, logRecording).bind(host)

            assertFalse(host.state.showResolveLog)
            assertFalse(host.state.showVideoDiagnostics)

            overlayEnabled.value = true
            assertFalse(host.state.showResolveLog)
            assertFalse(host.state.showVideoDiagnostics)

            logRecordingEnabled.value = true
            assertTrue(host.state.showResolveLog)
            assertTrue(host.state.showVideoDiagnostics)

            overlayEnabled.value = false
            assertTrue(host.state.showResolveLog)
            assertFalse(host.state.showVideoDiagnostics)

            overlayEnabled.value = true
            logRecordingEnabled.value = false
            assertFalse(host.state.showResolveLog)
            assertFalse(host.state.showVideoDiagnostics)
        }

    private class FakePlayerStateHost(
        override val scope: CoroutineScope,
    ) : PlayerStateHost {
        override var state: PlayerState.State = PlayerState.State()
            private set

        override fun update(reducer: PlayerState.State.() -> PlayerState.State) {
            state = state.reducer()
        }
    }
}
