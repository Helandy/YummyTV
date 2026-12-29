package su.afk.yummy.tv.feature.player

import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.analytics.api.AnalyticsTracker
import java.io.IOException

class PlayerAnalyticsTest {
    private val tracker = mockk<AnalyticsTracker>(relaxed = true)
    private val analytics = PlayerAnalytics(tracker)

    @Test
    fun `local file SecurityException is not reported as non-fatal error`() {
        val state = PlayerState.State(
            isLocalFile = true,
            isOfflinePlayback = true,
            streamUrl = "content://com.mi.android.globalFileexplorer.myprovider/video.mkv",
        )

        analytics.eventPlaybackError(
            state = state,
            message = "Source error",
            errorCode = "ERROR_CODE_IO_UNSPECIFIED",
            errorType = PlayerAnalytics.SECURITY_EXCEPTION_TYPE,
            positionMs = 0L,
        )

        verify(exactly = 0) { tracker.reportError(any(), any(), any()) }
    }

    @Test
    fun `reportable throwable is forwarded to reportError instead of synthetic exception`() {
        val cause = IllegalStateException("media3 internal error", NoSuchElementException())
        val throwableSlot = slot<Throwable>()

        analytics.eventPlaybackError(
            state = PlayerState.State(animeId = 4644, animeTitle = "Anime"),
            message = "Unexpected runtime error",
            errorCode = "ERROR_CODE_UNSPECIFIED",
            errorType = "NoSuchElementException",
            positionMs = 36_435L,
            throwable = cause,
        )

        verify(exactly = 1) {
            tracker.reportError(
                message = any(),
                throwable = capture(throwableSlot),
                groupIdentifier = PlayerAnalytics.EVENT_PLAYER_ERROR,
            )
        }
        assertSame(cause, throwableSlot.captured)
    }

    @Test
    fun `non-reportable IOException falls back to synthetic player error`() {
        val throwableSlot = slot<Throwable>()

        analytics.eventPlaybackError(
            state = PlayerState.State(animeId = 10818, animeTitle = "Avatar"),
            message = "Source error",
            errorCode = "ERROR_CODE_IO_UNSPECIFIED",
            errorType = "ArrayIndexOutOfBoundsException",
            positionMs = 0L,
            throwable = IOException("wrapped"),
        )

        verify(exactly = 1) {
            tracker.reportError(
                message = any(),
                throwable = capture(throwableSlot),
                groupIdentifier = PlayerAnalytics.EVENT_PLAYER_ERROR,
            )
        }
        assertTrue(throwableSlot.captured is IllegalStateException)
    }

    @Test
    fun `duplicate alloha recovery exhausted for same source downgrades to plain event until stream starts`() {
        val state = PlayerState.State(animeId = 19627, animeTitle = "Re:Zero")

        analytics.eventAllohaRecoveryExhausted(
            state = state,
            message = "Alloha playback recovery giving up after 3 attempts",
            errorType = "alloha_recovery_exhausted",
            positionMs = 343_834L,
            retryAttempts = 3,
            errorCause = "http=403 xVd=session_blocked",
        )
        analytics.eventAllohaRecoveryExhausted(
            state = state,
            message = "Alloha playback recovery giving up after 3 attempts",
            errorType = "alloha_recovery_exhausted",
            positionMs = 343_834L,
            retryAttempts = 3,
            errorCause = "http=403 xVd=session_blocked",
        )

        verify(exactly = 1) { tracker.reportError(any(), any(), PlayerAnalytics.EVENT_PLAYER_ERROR) }
        verify(exactly = 1) { tracker.track(PlayerAnalytics.EVENT_RECOVERY_GAVE_UP, any()) }

        analytics.eventStreamStarted(state)
        analytics.eventAllohaRecoveryExhausted(
            state = state,
            message = "Alloha playback recovery giving up after 3 attempts",
            errorType = "alloha_recovery_exhausted",
            positionMs = 500_000L,
            retryAttempts = 3,
            errorCause = "http=403 xVd=session_blocked",
        )

        verify(exactly = 2) { tracker.reportError(any(), any(), PlayerAnalytics.EVENT_PLAYER_ERROR) }
    }

    @Test
    fun `stream resolve failure groups non-fatal reports by balancer`() {
        val state = PlayerState.State(
            animeId = 31495,
            animeTitle = "Полувампиры",
            sourceGraph = PlayerSourceGraph(
                balancers = listOf(
                    PlayerSourceBalancer(
                        name = "AniBoom",
                        dubbings = listOf(
                            PlayerSourceDubbing(
                                name = "Озвучка AniLibria",
                                episodes = listOf(
                                    PlayerSourceEpisode(
                                        id = -1,
                                        number = "1",
                                        iframeUrl = "source://aniboom/yWmMZGYXO8a/1/41",
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        analytics.eventStreamResolveFailed(
            state = state,
            reason = "failed",
            positionMs = 0L,
            message = "Aniboom embed: нет ссылки (no hls/dash/sourceEndpoint)",
        )

        verify(exactly = 1) {
            tracker.reportError(
                message = any(),
                throwable = any(),
                groupIdentifier = "${PlayerAnalytics.EVENT_STREAM_RESOLVE_FAILED}:AniBoom",
            )
        }
    }
}
