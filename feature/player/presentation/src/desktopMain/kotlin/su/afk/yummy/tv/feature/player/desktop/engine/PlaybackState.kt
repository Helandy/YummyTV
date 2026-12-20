package su.afk.yummy.tv.feature.player.desktop.engine

/**
 * Набросок состояния Desktop-плеера (пока отдельно от Android/TV `PlayerState`).
 * Унификация с общей презентацией плеера вынесена в отдельный этап.
 */
data class PlaybackUiState(
    val url: String = "",
    val episode: String = "1",
    val isDreamerscastRelease: Boolean = false,
    val volume: Float = 80f,
    val speed: Float = 1f,
    val loading: Boolean = false,
    val invalidUrl: Boolean = false,
    val streamFailed: Boolean = false,
    val qualities: List<String> = emptyList(),
    val subtitles: List<String> = emptyList(),
    val episodes: List<String> = emptyList(),
    val audioTracks: List<String> = emptyList(),
    val dubbings: List<String> = emptyList(),
    val skipToMs: Long? = null,
    val playback: PlaybackState = PlaybackState(),
)

sealed interface PlaybackEvent {
    data class QualitySelected(val index: Int) : PlaybackEvent
    data class SubtitleSelected(val index: Int) : PlaybackEvent
    data class EpisodeSelected(val index: Int) : PlaybackEvent
    data class AudioSelected(val index: Int) : PlaybackEvent
    data class DubbingSelected(val index: Int) : PlaybackEvent
    data object Skip : PlaybackEvent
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
