package su.afk.yummy.tv.feature.player.desktop.engine

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val EmptyVideoFrameFlow: StateFlow<VideoFrame?> = MutableStateFlow(null)

interface PlaybackEngine : AutoCloseable {
    val state: StateFlow<PlaybackState>
    val videoFrame: StateFlow<VideoFrame?> get() = EmptyVideoFrameFlow
    fun open(
        url: String,
        headers: Map<String, String> = emptyMap(),
        startSeconds: Double = 0.0,
        sessionId: Long = 0,
    )
    fun togglePause()
    fun seek(seconds: Double)
    fun setSpeed(speed: Double)
    fun setVolume(volume: Int)
    fun toggleFullscreen()
    fun addSubtitle(url: String)
}
