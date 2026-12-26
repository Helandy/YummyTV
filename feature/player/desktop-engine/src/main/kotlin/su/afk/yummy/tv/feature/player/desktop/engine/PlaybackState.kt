package su.afk.yummy.tv.feature.player.desktop.engine

data class PlaybackState(
    val playing: Boolean = false,
    val positionSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val error: String? = null,
    val ready: Boolean = false,
    val fullscreen: Boolean = false,
    val sessionId: Long = 0,
    /** Natural end-of-media only; stop, error, and replacement never set this flag. */
    val completed: Boolean = false,
)
