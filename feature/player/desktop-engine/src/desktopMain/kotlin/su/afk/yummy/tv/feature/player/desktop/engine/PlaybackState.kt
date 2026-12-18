package su.afk.yummy.tv.feature.player.desktop.engine

data class PlaybackUiState(
    val url: String = "",
    val episode: String = "1",
    val isDreamerscastRelease: Boolean = false,
    val volume: Float = 80f,
    val speed: Float = 1f,
    val loading: Boolean = false,
    val invalidUrl: Boolean = false,
    val streamFailed: Boolean = false,
    val playback: PlaybackState = PlaybackState(),
)

sealed interface PlaybackEvent {
    data class UrlChanged(val value: String) : PlaybackEvent
    data class EpisodeChanged(val value: String) : PlaybackEvent
    data object OpenClicked : PlaybackEvent
    data object TogglePauseClicked : PlaybackEvent
    data object ToggleFullscreenClicked : PlaybackEvent
    data class SeekChanged(val fraction: Float) : PlaybackEvent
    data class SpeedChanged(val value: Float) : PlaybackEvent
    data class VolumeChanged(val value: Float) : PlaybackEvent
    data object PickLocalFileClicked : PlaybackEvent
    data object PickSubtitleClicked : PlaybackEvent
    data class LocalFilePicked(val uri: String) : PlaybackEvent
    data class SubtitlePicked(val uri: String) : PlaybackEvent
}

sealed interface PlaybackEffect {
    data object PickLocalFile : PlaybackEffect
    data object PickSubtitle : PlaybackEffect
}
