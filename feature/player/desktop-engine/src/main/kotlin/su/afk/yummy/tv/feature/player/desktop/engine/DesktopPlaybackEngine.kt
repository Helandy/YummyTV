package su.afk.yummy.tv.feature.player.desktop.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit

class DesktopPlaybackEngine internal constructor(
    private val load: () -> Vlc,
    private val headless: Boolean = false,
    private val worker: ScheduledThreadPoolExecutor = ScheduledThreadPoolExecutor(1),
) : PlaybackEngine {
    constructor() : this(load = VlcLibraryLocator::load)

    private val current = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = current.asStateFlow()

    private val frameBuffer: VlcVideoFrameBuffer? = if (headless) null else VlcVideoFrameBuffer()
    private val emptyFrames = MutableStateFlow<VideoFrame?>(null)
    override val videoFrame: StateFlow<VideoFrame?> = frameBuffer?.frames ?: emptyFrames.asStateFlow()

    private var polling: ScheduledFuture<*>? = null
    private var vlc: VlcSession? = null

    init {
        worker.removeOnCancelPolicy = true
    }

    @Synchronized
    private fun startPolling() {
        if (worker.isShutdown) return
        polling = worker.scheduleWithFixedDelay({ guarded { poll() } }, 0, 200, TimeUnit.MILLISECONDS)
    }

    // Отдельная сессия libVLC на каждый поток исключает утечку заголовков и опций между сериями.
    override fun open(
        url: String,
        headers: Map<String, String>,
        startSeconds: Double,
        sessionId: Long,
    ) = enqueue {
        val keepFullscreen = current.value.fullscreen
        release(keepFullscreen = keepFullscreen)
        current.value = PlaybackState(sessionId = sessionId, fullscreen = keepFullscreen)
        val media = mediaUri(url)
        require(startSeconds.isFinite() && startSeconds >= 0)
        val session = VlcSession(headless = headless, frameBuffer = frameBuffer, load = load)
        vlc = session
        session.open(media, headers, startSeconds)
        startPolling()
    }

    override fun togglePause() = enqueue { vlc?.pause() }

    override fun seek(seconds: Double) = enqueue {
        if (seconds.isFinite()) vlc?.seek(seconds.coerceAtLeast(0.0))
    }

    override fun setSpeed(speed: Double) = enqueue {
        if (speed.isFinite()) vlc?.speed(speed.coerceIn(0.25, 4.0))
    }

    override fun setVolume(volume: Int) = enqueue {
        vlc?.volume(volume.coerceIn(0, 100))
    }

    override fun toggleFullscreen() = enqueue {
        current.value = current.value.copy(fullscreen = !current.value.fullscreen)
    }

    override fun addSubtitle(url: String) = enqueue {
        vlc?.subtitle(mediaUri(url))
    }

    @Synchronized
    override fun close() {
        if (worker.isShutdown) return
        worker.execute {
            release()
            frameBuffer?.close()
        }
        worker.shutdown()
    }

    @Synchronized
    private fun enqueue(block: () -> Unit) {
        if (!worker.isShutdown) worker.execute { guarded(block) }
    }

    private fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (_: LinkageError) {
            fail("libvlc")
        } catch (_: IllegalArgumentException) {
            fail("invalid_media")
        } catch (_: VlcStreamException) {
            fail("stream")
        } catch (_: Exception) {
            fail("playback")
        }
    }

    private fun fail(code: String) {
        release()
        current.value = PlaybackState(error = code, sessionId = current.value.sessionId)
    }

    private fun release(
        finalState: PlaybackState? = null,
        keepFullscreen: Boolean = false,
    ) {
        polling?.cancel(false)
        polling = null
        vlc?.close()
        vlc = null
        frameBuffer?.clearFrame()
        current.value = finalState ?: PlaybackState(
            sessionId = current.value.sessionId,
            fullscreen = keepFullscreen,
        )
    }

    private fun poll() {
        val session = vlc ?: return
        val polled = session.poll()?.copy(
            sessionId = current.value.sessionId,
            fullscreen = current.value.fullscreen,
        ) ?: return release()
        if (polled.completed) {
            val duration = polled.durationSeconds.takeIf { it.isFinite() && it > 0 }
                ?: current.value.durationSeconds
            val position = polled.positionSeconds.takeIf { it.isFinite() && it > 0 }
                ?: current.value.positionSeconds
            return release(polled.copy(durationSeconds = duration, positionSeconds = position).asCompleted())
        }
        current.value = polled
    }
}
