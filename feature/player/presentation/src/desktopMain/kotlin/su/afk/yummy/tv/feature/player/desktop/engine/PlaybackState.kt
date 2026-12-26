package su.afk.yummy.tv.feature.player.desktop.engine

/**
 * Состояние и события Desktop-плеера.
 */
data class PlaybackUiState(
    val url: String = "",
    val episode: String = "1",
    val title: String = "",
    val currentEpisode: String = "",
    val currentDubbing: String = "",
    val currentQuality: String = "",
    val isDreamerscastRelease: Boolean = false,
    val volume: Float = 80f,
    val speed: Float = 1f,
    val autoNextEpisode: Boolean = true,
    val hasPreviousEpisode: Boolean = false,
    val hasNextEpisode: Boolean = false,
    val loading: Boolean = false,
    val invalidUrl: Boolean = false,
    val streamFailed: Boolean = false,
    val qualities: List<String> = emptyList(),
    val subtitles: List<String> = emptyList(),
    val openSubtitlesAvailable: Boolean = false,
    val openSubtitlesLoading: Boolean = false,
    val openSubtitlesError: Boolean = false,
    val openSubtitles: List<String> = emptyList(),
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
    data object PreviousEpisodeClicked : PlaybackEvent
    data object NextEpisodeClicked : PlaybackEvent
    data object ToggleAutoNextClicked : PlaybackEvent
    data object SearchOpenSubtitlesClicked : PlaybackEvent
    data class OpenSubtitleSelected(val index: Int) : PlaybackEvent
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
